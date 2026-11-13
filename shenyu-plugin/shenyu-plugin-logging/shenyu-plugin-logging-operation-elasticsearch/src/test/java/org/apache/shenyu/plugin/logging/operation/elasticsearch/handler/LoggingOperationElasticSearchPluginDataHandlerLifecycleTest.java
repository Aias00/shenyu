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

package org.apache.shenyu.plugin.logging.operation.elasticsearch.handler;

import org.apache.shenyu.common.dto.PluginData;
import org.apache.shenyu.common.utils.Singleton;
import org.apache.shenyu.plugin.logging.operation.elasticsearch.config.OperationElasticSearchLogCollectConfig.OperationElasticSearchLogConfig;
import org.apache.shenyu.plugin.logging.operation.elasticsearch.redis.RedisConfigProperties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Operation logging Redis factory lifecycle regression tests.
 */
class LoggingOperationElasticSearchPluginDataHandlerLifecycleTest {

    private Map<String, Object> singletons;

    private final Map<String, Object> saved = new HashMap<>();

    private final String[] keys = {"OperationEsRedis", "OperationEsRedisConfig", RedisConfigProperties.class.getName(), OperationElasticSearchLogConfig.class.getName()};

    private final LoggingOperationElasticSearchPluginDataHandler handler = new LoggingOperationElasticSearchPluginDataHandler();

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        singletons = (Map<String, Object>) ReflectionTestUtils.getField(Singleton.INST, "SINGLES");
        for (String key : keys) {
            saved.put(key, singletons.remove(key));
        }
    }

    @AfterEach
    void tearDown() {
        ReactiveRedisTemplate<?, ?> current = template();
        if (current != null) {
            ((LettuceConnectionFactory) current.getConnectionFactory()).destroy();
        }
        for (String key : keys) {
            singletons.remove(key);
            if (saved.get(key) != null) {
                singletons.put(key, saved.get(key));
            }
        }
    }

    @Test
    void repeatedRefreshesReuseFactoryAndChangesDestroyPrevious() {
        handler.refreshRedisTemplate(config("localhost:6379"));
        ReactiveRedisTemplate<?, ?> first = template();
        LettuceConnectionFactory firstFactory = (LettuceConnectionFactory) first.getConnectionFactory();
        for (int index = 0; index < 100; index++) {
            handler.refreshRedisTemplate(config("localhost:6379"));
            assertSame(first, template());
        }
        assertTrue(firstFactory.isRunning());
        Singleton.INST.single(RedisConfigProperties.class, config("localhost:6380"));
        handler.refreshRedisTemplate(config("localhost:6380"));
        assertFalse(firstFactory.isRunning());
        assertTrue(((LettuceConnectionFactory) template().getConnectionFactory()).isRunning());
    }

    @Test
    void failedRefreshKeepsPreviousConfiguration() {
        handler.refreshRedisTemplate(config("localhost:6379"));
        ReactiveRedisTemplate<?, ?> first = template();
        Object cached = singletons.get("OperationEsRedisConfig");
        assertThrows(IllegalArgumentException.class, () -> handler.refreshRedisTemplate(config("localhost:invalid")));
        assertSame(first, template());
        assertSame(cached, singletons.get("OperationEsRedisConfig"));
        assertTrue(((LettuceConnectionFactory) first.getConnectionFactory()).isRunning());
    }

    @Test
    void disablingAndRemovingReleaseFactoryAndInvalidateConfiguration() {
        PluginData disabled = new PluginData();
        disabled.setId("redis-lifecycle-test");
        disabled.setEnabled(false);
        for (int index = 0; index < 2; index++) {
            handler.refreshRedisTemplate(config("localhost:6379"));
            ReactiveRedisTemplate<?, ?> first = template();
            LettuceConnectionFactory factory = (LettuceConnectionFactory) first.getConnectionFactory();
            Singleton.INST.single(OperationElasticSearchLogConfig.class, new OperationElasticSearchLogConfig());
            if (index == 0) {
                handler.handlerPlugin(disabled);
            } else {
                handler.removePlugin(disabled);
            }
            assertFalse(factory.isRunning());
            assertNull(template());
            assertNull(singletons.get("OperationEsRedisConfig"));
            assertNull(singletons.get(OperationElasticSearchLogConfig.class.getName()));
        }
        handler.refreshRedisTemplate(config("localhost:6379"));
        assertNotNull(template());
        assertTrue(((LettuceConnectionFactory) template().getConnectionFactory()).isRunning());
        handler.handlerPlugin(null);
        assertNotNull(template());
    }

    private ReactiveRedisTemplate<?, ?> template() {
        return Singleton.INST.get(ReactiveRedisTemplate.class, "OperationEsRedis");
    }

    private RedisConfigProperties config(final String url) {
        RedisConfigProperties config = new RedisConfigProperties();
        config.setUrl(url);
        return config;
    }
}
