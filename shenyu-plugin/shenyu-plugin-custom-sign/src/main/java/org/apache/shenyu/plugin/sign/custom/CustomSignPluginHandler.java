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

import io.lettuce.core.api.StatefulConnection;
import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.base.Splitter;
import com.google.common.collect.Lists;
import org.apache.commons.pool2.impl.GenericObjectPoolConfig;
import org.apache.shenyu.common.dto.PluginData;
import org.apache.shenyu.common.enums.RedisModeEnum;
import org.apache.shenyu.common.utils.GsonUtils;
import org.apache.shenyu.common.utils.Singleton;
import org.apache.shenyu.plugin.base.handler.PluginDataHandler;
import org.apache.shenyu.plugin.sign.custom.config.CustomSignPluginConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.connection.RedisClusterConfiguration;
import org.springframework.data.redis.connection.RedisNode;
import org.springframework.data.redis.connection.RedisPassword;
import org.springframework.data.redis.connection.RedisSentinelConfiguration;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceClientConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.connection.lettuce.LettucePoolingClientConfiguration;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import org.springframework.util.Assert;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class CustomSignPluginHandler implements PluginDataHandler {

    private static final Logger LOG = LoggerFactory.getLogger(CustomSignPluginHandler.class);

    @Override
    public synchronized void handlerPlugin(final PluginData pluginData) {
        if (Objects.nonNull(pluginData) && Boolean.TRUE.equals(pluginData.getEnabled())) {
            //init redis
            CustomSignPluginConfig pluginConfig = GsonUtils.getInstance().fromJson(pluginData.getConfig(), CustomSignPluginConfig.class);
            //spring data redisTemplate.
            ReactiveRedisTemplate<?, ?> previous = Singleton.INST.get(ReactiveRedisTemplate.class, "CustomSignPluginReactiveRedisTemplate");
            if (previous == null || !pluginConfig.equals(Singleton.INST.get(CustomSignPluginConfig.class))) {
                LettuceConnectionFactory lettuceConnectionFactory = createLettuceConnectionFactory(pluginConfig);
                try {
                    lettuceConnectionFactory.afterPropertiesSet();
                    RedisSerializer<String> stringRedisSerializer = new StringRedisSerializer();

                    // 配置 ObjectMapper
                    ObjectMapper om = new ObjectMapper();
                    om.setVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.ANY);

                    // 配置更宽松的反序列化设置，避免类型信息不匹配问题
                    om.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
                    om.configure(DeserializationFeature.FAIL_ON_INVALID_SUBTYPE, false);
                    om.enable(DeserializationFeature.ACCEPT_EMPTY_STRING_AS_NULL_OBJECT);
                    om.enable(DeserializationFeature.ACCEPT_SINGLE_VALUE_AS_ARRAY);

                    // 不启用类型信息，因为存储的是简单的 JSON 数据（List<Map>），不需要多态支持
                    // 这样可以避免类型信息格式不匹配导致的反序列化错误
                    // 默认情况下 ObjectMapper 不包含类型信息，这样可以兼容 Redis 中已有的纯 JSON 数据

                    // 通过构造函数注入
                    Jackson2JsonRedisSerializer<Object> jacksonSerializer = new Jackson2JsonRedisSerializer<>(om, Object.class);

                    RedisSerializationContext.SerializationPair<String> keySerializationPair =
                            RedisSerializationContext.SerializationPair.fromSerializer(stringRedisSerializer);
                    RedisSerializationContext.SerializationPair<Object> valueSerializationPair =
                            RedisSerializationContext.SerializationPair.fromSerializer(jacksonSerializer);
                    RedisSerializationContext.SerializationPair<Object> hashValueSerializationPair =
                            RedisSerializationContext.SerializationPair.fromSerializer(jacksonSerializer);
                    RedisSerializationContext<String, Object> context = new RedisSerializationContext<String, Object>() {
                        @Override
                        public SerializationPair<String> getKeySerializationPair() {
                            return keySerializationPair;
                        }

                        @Override
                        public SerializationPair<Object> getValueSerializationPair() {
                            return valueSerializationPair;
                        }

                        @Override
                        public SerializationPair getHashKeySerializationPair() {
                            return keySerializationPair;
                        }

                        @Override
                        public SerializationPair getHashValueSerializationPair() {
                            return hashValueSerializationPair;
                        }

                        @Override
                        public SerializationPair<String> getStringSerializationPair() {
                            return keySerializationPair;
                        }
                    };
                    ReactiveRedisTemplate<String, Object> reactiveRedisTemplate =
                            new ReactiveRedisTemplate<>(lettuceConnectionFactory, context);
                    Singleton.INST.single("CustomSignPluginReactiveRedisTemplate", reactiveRedisTemplate);
                    Singleton.INST.single(CustomSignPluginConfig.class, pluginConfig);
                } catch (RuntimeException ex) {
                    destroyQuietly(lettuceConnectionFactory);
                    throw ex;
                }
                if (previous != null && previous.getConnectionFactory() instanceof LettuceConnectionFactory) {
                    destroyQuietly((LettuceConnectionFactory) previous.getConnectionFactory());
                }
            }
        } else if (pluginData != null) {
            removePlugin(pluginData);
        }
    }

    @Override
    public synchronized void removePlugin(final PluginData pluginData) {
        ReactiveRedisTemplate<?, ?> previous = Singleton.INST.get(ReactiveRedisTemplate.class, "CustomSignPluginReactiveRedisTemplate");
        Singleton.INST.remove("CustomSignPluginReactiveRedisTemplate");
        Singleton.INST.remove(CustomSignPluginConfig.class.getName());
        if (previous != null && previous.getConnectionFactory() instanceof LettuceConnectionFactory) {
            destroyQuietly((LettuceConnectionFactory) previous.getConnectionFactory());
        }
    }

    private void destroyQuietly(final LettuceConnectionFactory factory) {
        try {
            factory.destroy();
        } catch (Exception ex) {
            LOG.warn("Failed to destroy custom-sign Redis connection factory", ex);
        }
    }


    private LettuceConnectionFactory createLettuceConnectionFactory(final CustomSignPluginConfig pluginConfig) {
        LettuceClientConfiguration lettuceClientConfiguration = getLettuceClientConfiguration(pluginConfig);
        if (RedisModeEnum.SENTINEL.getName().equals(pluginConfig.getMode())) {
            return new LettuceConnectionFactory(redisSentinelConfiguration(pluginConfig), lettuceClientConfiguration);
        }
        if (RedisModeEnum.CLUSTER.getName().equals(pluginConfig.getMode())) {
            return new LettuceConnectionFactory(redisClusterConfiguration(pluginConfig), lettuceClientConfiguration);
        }
        return new LettuceConnectionFactory(redisStandaloneConfiguration(pluginConfig), lettuceClientConfiguration);
    }

    private LettuceClientConfiguration getLettuceClientConfiguration(final CustomSignPluginConfig pluginConfig) {
        return LettucePoolingClientConfiguration.builder().poolConfig(getPoolConfig(pluginConfig)).build();
    }

    private GenericObjectPoolConfig<StatefulConnection<?, ?>> getPoolConfig(final CustomSignPluginConfig pluginConfig) {
        GenericObjectPoolConfig<StatefulConnection<?, ?>> config = new GenericObjectPoolConfig<>();
        config.setMaxTotal(pluginConfig.getMaxActive());
        config.setMaxIdle(pluginConfig.getMaxIdle());
        config.setMinIdle(pluginConfig.getMinIdle());
        //      if (pluginConfig.getMaxWait() != null) {
        config.setMaxWaitMillis(5000L);
        //      }
        return config;
    }

    /**
     * Redis standalone configuration redis standalone configuration.
     *
     * @param pluginConfig the authx config
     * @return the redis standalone configuration
     */
    protected final RedisStandaloneConfiguration redisStandaloneConfiguration(final CustomSignPluginConfig pluginConfig) {
        RedisStandaloneConfiguration config = new RedisStandaloneConfiguration();
        String[] parts = org.springframework.util.StringUtils.split(pluginConfig.getUrl(), ":");
        assert parts != null;
        config.setHostName(parts[0]);
        config.setPort(Integer.parseInt(parts[1]));
        if (pluginConfig.getPassword() != null) {
            config.setPassword(RedisPassword.of(pluginConfig.getPassword()));
        }
        config.setDatabase(pluginConfig.getDatabase());
        return config;
    }

    private RedisClusterConfiguration redisClusterConfiguration(final CustomSignPluginConfig pluginConfig) {
        RedisClusterConfiguration config = new RedisClusterConfiguration();
        config.setClusterNodes(createRedisNode(pluginConfig.getUrl()));
        if (pluginConfig.getPassword() != null) {
            config.setPassword(RedisPassword.of(pluginConfig.getPassword()));
        }
        return config;
    }

    private RedisSentinelConfiguration redisSentinelConfiguration(final CustomSignPluginConfig pluginConfig) {
        RedisSentinelConfiguration config = new RedisSentinelConfiguration();
        config.master(pluginConfig.getMaster());
        config.setSentinels(createRedisNode(pluginConfig.getUrl()));
        if (pluginConfig.getPassword() != null) {
            config.setPassword(RedisPassword.of(pluginConfig.getPassword()));
        }
        config.setDatabase(pluginConfig.getDatabase());
        return config;
    }

    private List<RedisNode> createRedisNode(final String url) {
        List<RedisNode> redisNodes = new ArrayList<>();
        List<String> nodes = Lists.newArrayList(Splitter.on(";").split(url));
        for (String node : nodes) {
            String[] parts = org.springframework.util.StringUtils.split(node, ":");
            Assert.state(Objects.requireNonNull(parts).length == 2, "Must be defined as 'host:port'");
            redisNodes.add(new RedisNode(parts[0], Integer.parseInt(parts[1])));
        }
        return redisNodes;
    }

    @Override
    public String pluginNamed() {
        return "custom_sign";
    }
}
