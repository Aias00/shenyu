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
import org.apache.shenyu.plugin.logging.common.config.GenericApiConfig;
import org.apache.shenyu.plugin.logging.common.handler.AbstractLogPluginDataHandler;
import org.apache.shenyu.plugin.logging.operation.elasticsearch.client.ElasticSearchLogCollectClient;
import org.apache.shenyu.plugin.logging.operation.elasticsearch.collector.OperationElasticSearchLogCollector;
import org.apache.shenyu.plugin.logging.operation.elasticsearch.config.OperationElasticSearchLogCollectConfig;
import org.apache.shenyu.plugin.logging.operation.elasticsearch.config.OperationElasticSearchLogCollectConfig.OperationElasticSearchLogConfig;
import org.apache.shenyu.plugin.logging.operation.elasticsearch.redis.RedisConfigProperties;
import org.apache.shenyu.plugin.logging.operation.elasticsearch.redis.RedisConnectionFactory;
import org.apache.shenyu.plugin.logging.operation.elasticsearch.redis.serializer.ShenyuRedisSerializationContext;
import org.springframework.data.redis.core.ReactiveRedisTemplate;


/**
 * The type logging operation elasticsearch plugin data handler.
 */
public class LoggingOperationElasticSearchPluginDataHandler extends AbstractLogPluginDataHandler<OperationElasticSearchLogConfig, GenericApiConfig> {

    private static final ElasticSearchLogCollectClient ELASTICSEARCH_LOG_COLLECT_CLIENT = new ElasticSearchLogCollectClient();
    
    @Override
    public synchronized void handlerPlugin(final PluginData pluginData) {
        if (pluginData == null) {
            return;
        }
        try {
            super.handlerPlugin(pluginData);
        } finally {
            if (!Boolean.TRUE.equals(pluginData.getEnabled())) {
                final ReactiveRedisTemplate<?, ?> previous = Singleton.INST.get(ReactiveRedisTemplate.class, "OperationEsRedis");
                Singleton.INST.remove("OperationEsRedis");
                Singleton.INST.remove("OperationEsRedisConfig");
                Singleton.INST.remove(OperationElasticSearchLogConfig.class.getName());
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
        return OperationElasticSearchLogCollector.getInstance();
    }

    /**
     * doRefreshConfig.
     *
     * @param globalLogConfig globalLogConfig
     */
    @Override
    protected synchronized void doRefreshConfig(final OperationElasticSearchLogConfig globalLogConfig) {
        OperationElasticSearchLogCollectConfig.INSTANCE.setOperationElasticSearchLogConfig(globalLogConfig);
        ELASTICSEARCH_LOG_COLLECT_CLIENT.initClient(globalLogConfig);
        
        RedisConfigProperties redisConfigProperties = new RedisConfigProperties();
        redisConfigProperties.setUrl(globalLogConfig.getUrl());
        redisConfigProperties.setPassword(globalLogConfig.getRedisPassword());
        redisConfigProperties.setDatabase(globalLogConfig.getDatabase());
        redisConfigProperties.setMode(globalLogConfig.getMode());
        redisConfigProperties.setMaxIdle(globalLogConfig.getMaxIdle());
        redisConfigProperties.setMaxActive(globalLogConfig.getMaxActive());
        redisConfigProperties.setMaxWait(globalLogConfig.getMaxWait());
        redisConfigProperties.setMinIdle(globalLogConfig.getMinIdle());
        redisConfigProperties.setMaster(globalLogConfig.getMaster());
        
        refreshRedisTemplate(redisConfigProperties);
    }

    synchronized void refreshRedisTemplate(final RedisConfigProperties redisConfigProperties) {
        final ReactiveRedisTemplate<?, ?> previous = Singleton.INST.get(ReactiveRedisTemplate.class, "OperationEsRedis");
        if (previous == null || !redisConfigProperties.equals(Singleton.INST.get(RedisConfigProperties.class, "OperationEsRedisConfig"))) {
            final RedisConnectionFactory redisConnectionFactory = new RedisConnectionFactory(redisConfigProperties);
            try {
                ReactiveRedisTemplate<String, String> reactiveRedisTemplate = new ReactiveRedisTemplate<>(
                        redisConnectionFactory.getLettuceConnectionFactory(),
                        ShenyuRedisSerializationContext.stringSerializationContext());
                Singleton.INST.single("OperationEsRedis", reactiveRedisTemplate);
                Singleton.INST.single("OperationEsRedisConfig", redisConfigProperties);
            } catch (RuntimeException ex) {
                RedisConnectionFactory.destroyQuietly(redisConnectionFactory.getLettuceConnectionFactory());
                throw ex;
            }
            if (previous != null) {
                RedisConnectionFactory.destroyQuietly(previous.getConnectionFactory());
            }
        }
    }

    /**
     * plugin named.
     * @return plugin named.
     */
    @Override
    public String pluginNamed() {
        return PluginEnum.LOGGING_OPERATION_ELASTIC_SEARCH.getName();
    }

    /**
     * get elasticsearch log collect client.
     * @return elasticsearch log collect client.
     */
    public static ElasticSearchLogCollectClient getElasticSearchLogCollectClient() {
        return ELASTICSEARCH_LOG_COLLECT_CLIENT;
    }
}
