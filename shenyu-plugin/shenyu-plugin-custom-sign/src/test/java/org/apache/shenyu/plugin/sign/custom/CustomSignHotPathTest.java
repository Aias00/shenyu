/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.apache.shenyu.plugin.sign.custom;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.shenyu.common.utils.Singleton;
import org.apache.shenyu.plugin.api.ShenyuPluginChain;
import org.apache.shenyu.plugin.api.result.DefaultShenyuResult;
import org.apache.shenyu.plugin.api.result.ShenyuResult;
import org.apache.shenyu.plugin.api.utils.SpringBeanUtils;
import org.springframework.context.ConfigurableApplicationContext;
import org.apache.shenyu.plugin.sign.custom.config.CustomSignPluginConfig;
import org.apache.shenyu.plugin.sign.custom.factory.CommonSignHandler;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;
import org.slf4j.ILoggerFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.core.ReactiveValueOperations;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.util.DigestUtils;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@SuppressWarnings({"unchecked", "rawtypes"})
public final class CustomSignHotPathTest {
    private static final java.util.List<String> PLUGIN_EVENTS = new java.util.concurrent.CopyOnWriteArrayList<>();

    private static final java.util.List<String> HANDLER_EVENTS = new java.util.concurrent.CopyOnWriteArrayList<>();

    private static volatile boolean recording;

    private static Logger pluginLog;

    private static Logger handlerLog;

    private static MockedStatic<LoggerFactory> logging;

    private CustomSignPlugin plugin;

    private ReactiveValueOperations operations;

    private Map<String, Object> singletons;

    private Object previousConfig;

    private Object previousRedis;

    private Object previousContext;

    @BeforeAll
    static void capturePluginDiagnostics() {
        ILoggerFactory delegate = LoggerFactory.getILoggerFactory();
        recording = true;
        pluginLog = recordingLogger(delegate.getLogger(CustomSignPlugin.class.getName()), PLUGIN_EVENTS);
        handlerLog = recordingLogger(delegate.getLogger(CommonSignHandler.class.getName()), HANDLER_EVENTS);
        logging = mockStatic(LoggerFactory.class);
        logging.when(() -> LoggerFactory.getLogger(any(Class.class))).thenAnswer(call -> {
            Class<?> type = call.getArgument(0);
            if (type == CustomSignPlugin.class) {
                return pluginLog;
            }
            return type == CommonSignHandler.class ? handlerLog : delegate.getLogger(type.getName());
        });
        logging.when(() -> LoggerFactory.getLogger(anyString())).thenAnswer(call -> delegate.getLogger(call.getArgument(0)));
    }

    @AfterAll
    static void releaseDiagnostics() {
        recording = false;
        PLUGIN_EVENTS.clear();
        HANDLER_EVENTS.clear();
        pluginLog.debug("completed test capture");
        assertTrue(PLUGIN_EVENTS.isEmpty());
        handlerLog.debug("completed test capture");
        assertTrue(HANDLER_EVENTS.isEmpty());
        logging.close();
    }

    @BeforeEach
    void setUp() {
        PLUGIN_EVENTS.clear();
        HANDLER_EVENTS.clear();
        previousContext = ReflectionTestUtils.getField(SpringBeanUtils.getInstance(), "applicationContext");
        ConfigurableApplicationContext context = mock(ConfigurableApplicationContext.class);
        DefaultShenyuResult result = new DefaultShenyuResult();
        when(context.getBean(ShenyuResult.class)).thenReturn(result);
        SpringBeanUtils.getInstance().setApplicationContext(context);
        singletons = (Map<String, Object>) ReflectionTestUtils.getField(Singleton.class, "SINGLES");
        previousConfig = singletons.get(CustomSignPluginConfig.class.getName());
        previousRedis = singletons.get("CustomSignPluginReactiveRedisTemplate");
        CustomSignPluginConfig config = new CustomSignPluginConfig();
        config.setCacheKey("apps");
        Singleton.INST.single(CustomSignPluginConfig.class, config);
        ReactiveRedisTemplate redis = mock(ReactiveRedisTemplate.class);
        operations = mock(ReactiveValueOperations.class);
        when(redis.opsForValue()).thenReturn(operations);
        Mono<?> appInfo = Mono.just(List.of(Map.of("appKey", "client", "appSecret", "secret")));
        when(operations.get("apps")).thenReturn(appInfo);
        Singleton.INST.single("CustomSignPluginReactiveRedisTemplate", redis);
        plugin = new CustomSignPlugin();
        // Initialize Spring shared codecs before measuring request-local allocations.
        new org.apache.shenyu.plugin.base.support.BodyInserterContext().messageWriters();
    }

    @AfterEach
    void cleanUp() {
        ReflectionTestUtils.setField(SpringBeanUtils.getInstance(), "applicationContext", previousContext);
        restore(CustomSignPluginConfig.class.getName(), previousConfig);
        restore("CustomSignPluginReactiveRedisTemplate", previousRedis);
    }

    @Test
    void compatibleSignaturesStillForwardTheExactBodyWithoutNormalErrorLogs() {
        invokeValid(false);
        invokeValid(true);
        assertEquals(0, PLUGIN_EVENTS.stream().filter("error"::equals).count());
        assertEquals(0, HANDLER_EVENTS.stream().filter("error"::equals).count());
    }

    @Test
    void noObjectMapperIsConstructedDuringRepeatedRequests() {
        ObjectMapper real = new ObjectMapper();
        MockServerWebExchange first = validExchange(false);
        MockServerWebExchange second = validExchange(false);
        try (MockedConstruction<ObjectMapper> construction = mockConstruction(ObjectMapper.class, (mapper, context) -> {
            when(mapper.readValue(anyString(), any(TypeReference.class)))
                    .thenAnswer(call -> real.readValue((String) call.getArgument(0), (TypeReference<?>) call.getArgument(1)));
        })) {
            invokeValid(first);
            invokeValid(second);
            assertEquals(0, construction.constructed().size());
        }
    }

    @Test
    void invalidSignatureStillRejectsTheRequest() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.post("/api/test")
                .header("clientId", "client").header("timestamp", String.valueOf(System.currentTimeMillis()))
                .header("sign", "invalid").body("{}"));
        ShenyuPluginChain chain = mock(ShenyuPluginChain.class);
        plugin.doExecute(exchange, chain, null, null).block(Duration.ofSeconds(2));
        verifyNoInteractions(chain);
        assertTrue(exchange.getResponse().getBodyAsString().block().contains("code"));
        assertTrue(HANDLER_EVENTS.contains("error"));
    }

    private MockServerWebExchange validExchange(final boolean legacy) {
        String timestamp = String.valueOf(System.currentTimeMillis());
        String text = "clientId=client&timestamp=" + timestamp + (legacy ? "&z=1" : "") + "&clientSecret=secret";
        String sign = DigestUtils.md5DigestAsHex(text.getBytes(StandardCharsets.UTF_8)).toUpperCase(java.util.Locale.ROOT);
        return MockServerWebExchange.from(MockServerHttpRequest.post("/api/test?z=1")
                .header("clientId", "client").header("timestamp", timestamp).header("sign", sign).body("{\"name\":\"alpha\"}"));
    }

    private void invokeValid(final boolean legacy) {
        invokeValid(validExchange(legacy));
    }

    private void invokeValid(final MockServerWebExchange exchange) {
        AtomicReference<String> body = new AtomicReference<>();
        ShenyuPluginChain chain = forwarded -> DataBufferUtils.join(forwarded.getRequest().getBody()).doOnNext(buffer -> {
            body.set(StandardCharsets.UTF_8.decode(buffer.asByteBuffer()).toString());
            DataBufferUtils.release(buffer);
        }).then();
        plugin.doExecute(exchange, chain, null, null).block(Duration.ofSeconds(2));
        assertEquals("{\"name\":\"alpha\"}", body.get());
    }

    private void restore(final String key, final Object value) {
        if (value == null) {
            singletons.remove(key);
        } else {
            singletons.put(key, value);
        }
    }

    private static Logger recordingLogger(final Logger delegate, final java.util.List<String> events) {
        return (Logger) java.lang.reflect.Proxy.newProxyInstance(Logger.class.getClassLoader(), new Class<?>[]{Logger.class}, (proxy, method, arguments) -> {
            if (recording) {
                events.add(method.getName());
            }
            try {
                return method.invoke(delegate, arguments);
            } catch (java.lang.reflect.InvocationTargetException exception) {
                throw exception.getCause();
            }
        });
    }

}
