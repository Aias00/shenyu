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
import org.apache.shenyu.common.enums.PluginEnum;
import org.apache.shenyu.common.utils.Singleton;
import org.apache.shenyu.plugin.logging.common.collector.LogCollector;
import org.apache.shenyu.plugin.logging.common.handler.AbstractLogPluginDataHandler;
import org.apache.shenyu.plugin.logging.operation.elasticsearch.client.KafkaLogCollectClient;
import org.apache.shenyu.plugin.logging.operation.elasticsearch.collector.OperationKafkaLogCollector;
import org.apache.shenyu.plugin.logging.operation.elasticsearch.config.OperationKafkaLogCollectConfig;
import org.apache.shenyu.plugin.logging.operation.elasticsearch.config.OperationKafkaLogCollectConfig.KafkaLogConfig;
import org.apache.shenyu.plugin.logging.operation.elasticsearch.config.OperationKafkaLogCollectConfig.LogApiConfig;
import org.apache.shenyu.plugin.logging.operation.elasticsearch.redis.RedisConfigProperties;
import org.apache.shenyu.plugin.logging.operation.elasticsearch.redis.RedisConnectionFactory;
import org.apache.shenyu.plugin.logging.operation.elasticsearch.redis.serializer.ShenyuRedisSerializationContext;
import org.springframework.data.redis.core.ReactiveRedisTemplate;



/**
 * The type logging kafka plugin data handler.
 */
public class LoggingKafkaPluginDataHandler extends AbstractLogPluginDataHandler<KafkaLogConfig, LogApiConfig> {

    private static final KafkaLogCollectClient KAFKA_LOG_COLLECT_CLIENT = new KafkaLogCollectClient();

    @Override
    public synchronized void handlerPlugin(final PluginData pluginData) {
        if (pluginData == null) {
            return;
        }
        try {
            super.handlerPlugin(pluginData);
        } finally {
            if (!Boolean.TRUE.equals(pluginData.getEnabled())) {
                final ReactiveRedisTemplate<?, ?> previous = Singleton.INST.get(ReactiveRedisTemplate.class, "OperationKafkaRedis");
                Singleton.INST.remove("OperationKafkaRedis");
                Singleton.INST.remove("OperationKafkaRedisConfig");
                Singleton.INST.remove(KafkaLogConfig.class.getName());
                if (previous != null) {
                    RedisConnectionFactory.destroyQuietly(previous.getConnectionFactory());
                }
            }
        }
    }

    @Override
    public synchronized void removePlugin(final PluginData pluginData) {
        if (pluginData != null) {
            PluginData disabled = new PluginData();
            disabled.setId(pluginData.getId());
            disabled.setEnabled(false);
            handlerPlugin(disabled);
        }
    }

    /**
     * logCollector.
     */
    @Override
    protected LogCollector logCollector() {
        return OperationKafkaLogCollector.getInstance();
    }

    /**
     * doRefreshConfig.
     *
     * @param globalLogConfig globalLogConfig
     */
    @Override
    protected synchronized void doRefreshConfig(final OperationKafkaLogCollectConfig.KafkaLogConfig globalLogConfig) {
        OperationKafkaLogCollectConfig.INSTANCE.setKafkaLogConfig(globalLogConfig);
        KAFKA_LOG_COLLECT_CLIENT.initClient(globalLogConfig);
        
        RedisConfigProperties redisConfigProperties = new RedisConfigProperties();
        redisConfigProperties.setUrl(globalLogConfig.getUrl());
        redisConfigProperties.setPassword(globalLogConfig.getRedisPassword());
        redisConfigProperties.setDatabase(globalLogConfig.getDatabase());
        redisConfigProperties.setMode(globalLogConfig.getMode());
        redisConfigProperties.setMaster(globalLogConfig.getMaster());
        redisConfigProperties.setMaxIdle(globalLogConfig.getMaxIdle());
        redisConfigProperties.setMaxActive(globalLogConfig.getMaxActive());
        redisConfigProperties.setMaxWait(globalLogConfig.getMaxWait());
        redisConfigProperties.setMinIdle(globalLogConfig.getMinIdle());
        
        refreshRedisTemplate(redisConfigProperties);
    }

    synchronized void refreshRedisTemplate(final RedisConfigProperties redisConfigProperties) {
        final ReactiveRedisTemplate<?, ?> previous = Singleton.INST.get(ReactiveRedisTemplate.class, "OperationKafkaRedis");
        if (previous == null || !redisConfigProperties.equals(Singleton.INST.get(RedisConfigProperties.class, "OperationKafkaRedisConfig"))) {
            final RedisConnectionFactory redisConnectionFactory = new RedisConnectionFactory(redisConfigProperties);
            try {
                ReactiveRedisTemplate<String, String> reactiveRedisTemplate = new ReactiveRedisTemplate<>(
                        redisConnectionFactory.getLettuceConnectionFactory(),
                        ShenyuRedisSerializationContext.stringSerializationContext());
                Singleton.INST.single("OperationKafkaRedis", reactiveRedisTemplate);
                Singleton.INST.single("OperationKafkaRedisConfig", redisConfigProperties);
            } catch (RuntimeException ex) {
                RedisConnectionFactory.destroyQuietly(redisConnectionFactory.getLettuceConnectionFactory());
                throw ex;
            }
            if (previous != null) {
                RedisConnectionFactory.destroyQuietly(previous.getConnectionFactory());
            }
        }
    }

    @Override
    public String pluginNamed() {
        return PluginEnum.LOGGING_KAFKA_OPERATION.getName();
    }

    /**
     * get kafka log collect client.
     *
     * @return kafka log collect client.
     */
    public static KafkaLogCollectClient getKafkaLogCollectClient() {
        return KAFKA_LOG_COLLECT_CLIENT;
    }
}
