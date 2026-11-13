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

package org.apache.shenyu.plugin.auth.handle;

import io.lettuce.core.api.StatefulConnection;
import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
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
import org.apache.shenyu.plugin.auth.config.TokenPluginConfig;
import org.apache.shenyu.plugin.base.handler.PluginDataHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.connection.RedisClusterConfiguration;
import org.springframework.data.redis.connection.RedisPassword;
import org.springframework.data.redis.connection.RedisSentinelConfiguration;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.RedisNode;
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

public class TokenPluginHandler implements PluginDataHandler {

    private static final Logger LOG = LoggerFactory.getLogger(TokenPluginHandler.class);

    @Override
    public synchronized void handlerPlugin(final PluginData pluginData) {
        if (Objects.nonNull(pluginData) && Boolean.TRUE.equals(pluginData.getEnabled())) {
            //init redis
            TokenPluginConfig pluginConfig = GsonUtils.getInstance().fromJson(pluginData.getConfig(), TokenPluginConfig.class);
            //spring data redisTemplate
            ReactiveRedisTemplate<?, ?> previous = Singleton.INST.get(ReactiveRedisTemplate.class, "TokenPluginReactiveRedisTemplate");
            if (previous == null || !pluginConfig.equals(Singleton.INST.get(TokenPluginConfig.class))) {
                LettuceConnectionFactory lettuceConnectionFactory = createLettuceConnectionFactory(pluginConfig);
                try {
                    lettuceConnectionFactory.afterPropertiesSet();
                    RedisSerializer<String> stringRedisSerializer = new StringRedisSerializer();

                    // 配置 ObjectMapper
                    ObjectMapper om = new ObjectMapper();
                    om.setVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.ANY);

                    // *** 关键修改：指定使用 PROPERTY 方式而不是默认的 WRAPPER_ARRAY ***
                    om.activateDefaultTyping(
                            om.getPolymorphicTypeValidator(),
                            ObjectMapper.DefaultTyping.NON_FINAL,
                            JsonTypeInfo.As.PROPERTY
                    );

                    // 添加容错配置
                    om.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
                    om.configure(DeserializationFeature.FAIL_ON_INVALID_SUBTYPE, false);

                    // 通过构造函数注入
                    Jackson2JsonRedisSerializer<Object> jacksonSerializer = new Jackson2JsonRedisSerializer<>(om, Object.class);

                    RedisSerializationContext.SerializationPair<String> keySerializationPair =
                            RedisSerializationContext.SerializationPair.fromSerializer(stringRedisSerializer);
                    RedisSerializationContext.SerializationPair<String> valueSerializationPair =
                            RedisSerializationContext.SerializationPair.fromSerializer(stringRedisSerializer);
                    RedisSerializationContext.SerializationPair<Object> hashValueSerializationPair =
                            RedisSerializationContext.SerializationPair.fromSerializer(jacksonSerializer);
                    RedisSerializationContext<String, String> context = new RedisSerializationContext<>() {
                        @Override
                        public SerializationPair<String> getKeySerializationPair() {
                            return keySerializationPair;
                        }

                        @Override
                        public SerializationPair<String> getValueSerializationPair() {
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
                    ReactiveRedisTemplate<String, String> reactiveRedisTemplate =
                            new ReactiveRedisTemplate<>(lettuceConnectionFactory, context);
                    Singleton.INST.single("TokenPluginReactiveRedisTemplate", reactiveRedisTemplate);
                    Singleton.INST.single(TokenPluginConfig.class, pluginConfig);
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
        ReactiveRedisTemplate<?, ?> previous = Singleton.INST.get(ReactiveRedisTemplate.class, "TokenPluginReactiveRedisTemplate");
        Singleton.INST.remove("TokenPluginReactiveRedisTemplate");
        Singleton.INST.remove(TokenPluginConfig.class.getName());
        if (previous != null && previous.getConnectionFactory() instanceof LettuceConnectionFactory) {
            destroyQuietly((LettuceConnectionFactory) previous.getConnectionFactory());
        }
    }

    private void destroyQuietly(final LettuceConnectionFactory factory) {
        try {
            factory.destroy();
        } catch (Exception ex) {
            LOG.warn("Failed to destroy token-info Redis connection factory", ex);
        }
    }


    @Override
    public String pluginNamed() {
        return "token_info";
    }

    private LettuceConnectionFactory createLettuceConnectionFactory(final TokenPluginConfig pluginConfig) {
        LettuceClientConfiguration lettuceClientConfiguration = getLettuceClientConfiguration(pluginConfig);
        if (RedisModeEnum.SENTINEL.getName().equals(pluginConfig.getMode())) {
            return new LettuceConnectionFactory(redisSentinelConfiguration(pluginConfig), lettuceClientConfiguration);
        }
        if (RedisModeEnum.CLUSTER.getName().equals(pluginConfig.getMode())) {
            return new LettuceConnectionFactory(redisClusterConfiguration(pluginConfig), lettuceClientConfiguration);
        }
        return new LettuceConnectionFactory(redisStandaloneConfiguration(pluginConfig), lettuceClientConfiguration);
    }

    private LettuceClientConfiguration getLettuceClientConfiguration(final TokenPluginConfig pluginConfig) {
        return LettucePoolingClientConfiguration.builder().poolConfig(getPoolConfig(pluginConfig)).build();
    }

    private GenericObjectPoolConfig<StatefulConnection<?, ?>> getPoolConfig(final TokenPluginConfig pluginConfig) {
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
    protected final RedisStandaloneConfiguration redisStandaloneConfiguration(final TokenPluginConfig pluginConfig) {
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

    private RedisClusterConfiguration redisClusterConfiguration(final TokenPluginConfig pluginConfig) {
        RedisClusterConfiguration config = new RedisClusterConfiguration();
        config.setClusterNodes(createRedisNode(pluginConfig.getUrl()));
        if (pluginConfig.getPassword() != null) {
            config.setPassword(RedisPassword.of(pluginConfig.getPassword()));
        }
        return config;
    }

    private RedisSentinelConfiguration redisSentinelConfiguration(final TokenPluginConfig pluginConfig) {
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
}
