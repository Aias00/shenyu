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

package org.apache.shenyu.plugin.frequency.limiter.handler;

import org.apache.shenyu.common.dto.PluginData;
import org.apache.shenyu.common.utils.Singleton;
import org.apache.shenyu.plugin.frequency.limiter.config.CustomFrequencyLimiterConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Redis factory lifecycle regression tests.
 */
class CustomRateLimiterPluginDataHandlerLifecycleTest {

    private Map<String, Object> singletons;

    private Object previousTemplate;

    private Object previousConfig;

    private final String templateKey = "CustomRateLimiterPluginReactiveRedisTemplate";

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        singletons = (Map<String, Object>) ReflectionTestUtils.getField(Singleton.INST, "SINGLES");
        previousTemplate = singletons.remove(templateKey);
        previousConfig = singletons.remove(CustomFrequencyLimiterConfig.class.getName());
    }

    @AfterEach
    void tearDown() {
        ReactiveRedisTemplate<?, ?> current = (ReactiveRedisTemplate<?, ?>) singletons.remove(templateKey);
        if (current != null) {
            ((LettuceConnectionFactory) current.getConnectionFactory()).destroy();
        }
        singletons.remove(CustomFrequencyLimiterConfig.class.getName());
        if (previousTemplate != null) {
            singletons.put(templateKey, previousTemplate);
        }
        if (previousConfig != null) {
            singletons.put(CustomFrequencyLimiterConfig.class.getName(), previousConfig);
        }
    }

    @Test
    void identicalSyncsReuseFactoryAndChangedConfigDestroysPrevious() {
        CustomRateLimiterPluginDataHandler handler = new CustomRateLimiterPluginDataHandler();
        handler.handlerPlugin(plugin("localhost:6379"));
        ReactiveRedisTemplate<?, ?> original = (ReactiveRedisTemplate<?, ?>) singletons.get(templateKey);
        LettuceConnectionFactory originalFactory = (LettuceConnectionFactory) original.getConnectionFactory();
        for (int index = 0; index < 100; index++) {
            handler.handlerPlugin(plugin("localhost:6379"));
            assertSame(original, singletons.get(templateKey));
        }
        assertTrue(originalFactory.isRunning());
        handler.handlerPlugin(plugin("localhost:6380"));
        assertFalse(originalFactory.isRunning());
        ReactiveRedisTemplate<?, ?> current = (ReactiveRedisTemplate<?, ?>) singletons.get(templateKey);
        assertTrue(((LettuceConnectionFactory) current.getConnectionFactory()).isRunning());
    }

    @Test
    void failedReplacementKeepsPrevious() {
        CustomRateLimiterPluginDataHandler handler = new CustomRateLimiterPluginDataHandler();
        handler.handlerPlugin(plugin("localhost:6379"));
        Object template = singletons.get(templateKey);
        Object config = singletons.get(CustomFrequencyLimiterConfig.class.getName());
        assertThrows(IllegalArgumentException.class, () -> handler.handlerPlugin(plugin("localhost:invalid")));
        assertSame(template, singletons.get(templateKey));
        assertSame(config, singletons.get(CustomFrequencyLimiterConfig.class.getName()));
        ReactiveRedisTemplate<?, ?> current = (ReactiveRedisTemplate<?, ?>) template;
        assertTrue(((LettuceConnectionFactory) current.getConnectionFactory()).isRunning());
    }

    @Test
    void disablingAndRemovingReleaseResourcesAndAllowReenable() {
        CustomRateLimiterPluginDataHandler handler = new CustomRateLimiterPluginDataHandler();
        PluginData enabled = plugin("localhost:6379");
        for (int index = 0; index < 3; index++) {
            handler.handlerPlugin(enabled);
            ReactiveRedisTemplate<?, ?> current = (ReactiveRedisTemplate<?, ?>) singletons.get(templateKey);
            LettuceConnectionFactory factory = (LettuceConnectionFactory) current.getConnectionFactory();
            assertTrue(factory.isRunning());
            PluginData disabled = plugin("localhost:6379");
            disabled.setEnabled(false);
            handler.handlerPlugin(disabled);
            assertFalse(factory.isRunning());
            assertNull(singletons.get(templateKey));
        }
        handler.handlerPlugin(enabled);
        ReactiveRedisTemplate<?, ?> current = (ReactiveRedisTemplate<?, ?>) singletons.get(templateKey);
        LettuceConnectionFactory factory = (LettuceConnectionFactory) current.getConnectionFactory();
        handler.removePlugin(enabled);
        handler.removePlugin(enabled);
        assertFalse(factory.isRunning());
        assertNull(singletons.get(templateKey));
        handler.handlerPlugin(enabled);
        current = (ReactiveRedisTemplate<?, ?>) singletons.get(templateKey);
        assertTrue(((LettuceConnectionFactory) current.getConnectionFactory()).isRunning());
    }

    @Test
    void concurrentIdenticalSyncsUseOneFactory() throws Exception {
        CustomRateLimiterPluginDataHandler handler = new CustomRateLimiterPluginDataHandler();
        ExecutorService executor = Executors.newFixedThreadPool(4);
        try {
            List<Callable<Object>> tasks = new ArrayList<>();
            for (int index = 0; index < 20; index++) {
                tasks.add(() -> {
                    handler.handlerPlugin(plugin("localhost:6379"));
                    return singletons.get(templateKey);
                });
            }
            List<Future<Object>> results = executor.invokeAll(tasks, 10, TimeUnit.SECONDS);
            Object expected = results.get(0).get();
            for (Future<Object> result : results) {
                assertSame(expected, result.get());
            }
        } finally {
            executor.shutdownNow();
        }
    }

    private PluginData plugin(final String url) {
        PluginData data = new PluginData();
        data.setEnabled(true);
        data.setConfig("{\"url\":\"" + url + "\"}");
        return data;
    }
}
