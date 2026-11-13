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

package org.apache.shenyu.plugin.license.handle;

import io.lettuce.core.api.StatefulConnection;
import com.google.common.base.Splitter;
import com.google.common.collect.Lists;
import org.apache.commons.pool2.impl.GenericObjectPoolConfig;
import org.apache.shenyu.common.dto.PluginData;
import org.apache.shenyu.common.enums.RedisModeEnum;
import org.apache.shenyu.common.utils.GsonUtils;
import org.apache.shenyu.common.utils.Singleton;
import org.apache.shenyu.plugin.base.handler.PluginDataHandler;
import org.apache.shenyu.plugin.license.config.LicensePluginConfig;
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
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import org.springframework.util.Assert;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class LicensePluginHandler implements PluginDataHandler {

    private static final Logger LOG = LoggerFactory.getLogger(LicensePluginHandler.class);

    @Override
    public synchronized void handlerPlugin(final PluginData pluginData) {
        if (Objects.nonNull(pluginData) && Boolean.TRUE.equals(pluginData.getEnabled())) {
            // init redis
            LicensePluginConfig pluginConfig = GsonUtils.getInstance().fromJson(pluginData.getConfig(),
                    LicensePluginConfig.class);
            // spring data redisTemplate.
            ReactiveRedisTemplate<?, ?> previous = Singleton.INST.get(ReactiveRedisTemplate.class, "LicensePluginReactiveRedisTemplate");
            if (previous == null || !pluginConfig.equals(Singleton.INST.get(LicensePluginConfig.class))) {
                LettuceConnectionFactory lettuceConnectionFactory = createLettuceConnectionFactory(pluginConfig);
                try {
                    lettuceConnectionFactory.afterPropertiesSet();
                    RedisSerializer<String> stringRedisSerializer = new StringRedisSerializer();

                    RedisSerializationContext.SerializationPair<String> serializationPair = RedisSerializationContext.SerializationPair
                            .fromSerializer(stringRedisSerializer);
                    RedisSerializationContext<String, String> context = new RedisSerializationContext<>() {
                        @Override
                        public SerializationPair<String> getKeySerializationPair() {
                            return serializationPair;
                        }

                        @Override
                        public SerializationPair<String> getValueSerializationPair() {
                            return serializationPair;
                        }

                        @Override
                        public SerializationPair<String> getHashKeySerializationPair() {
                            return serializationPair;
                        }

                        @Override
                        public SerializationPair<String> getHashValueSerializationPair() {
                            return serializationPair;
                        }

                        @Override
                        public SerializationPair<String> getStringSerializationPair() {
                            return serializationPair;
                        }
                    };
                    ReactiveRedisTemplate<String, String> reactiveRedisTemplate = new ReactiveRedisTemplate<>(
                            lettuceConnectionFactory, context);
                    Singleton.INST.single("LicensePluginReactiveRedisTemplate", reactiveRedisTemplate);
                    Singleton.INST.single(LicensePluginConfig.class, pluginConfig);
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
        ReactiveRedisTemplate<?, ?> previous = Singleton.INST.get(ReactiveRedisTemplate.class, "LicensePluginReactiveRedisTemplate");
        Singleton.INST.remove("LicensePluginReactiveRedisTemplate");
        Singleton.INST.remove(LicensePluginConfig.class.getName());
        if (previous != null && previous.getConnectionFactory() instanceof LettuceConnectionFactory) {
            destroyQuietly((LettuceConnectionFactory) previous.getConnectionFactory());
        }
    }

    private void destroyQuietly(final LettuceConnectionFactory factory) {
        try {
            factory.destroy();
        } catch (Exception ex) {
            LOG.warn("Failed to destroy license Redis connection factory", ex);
        }
    }


    @Override
    public String pluginNamed() {
        return "license";
    }

    private LettuceConnectionFactory createLettuceConnectionFactory(final LicensePluginConfig pluginConfig) {
        LettuceClientConfiguration lettuceClientConfiguration = getLettuceClientConfiguration(pluginConfig);
        if (RedisModeEnum.SENTINEL.getName().equals(pluginConfig.getMode())) {
            return new LettuceConnectionFactory(redisSentinelConfiguration(pluginConfig), lettuceClientConfiguration);
        }
        if (RedisModeEnum.CLUSTER.getName().equals(pluginConfig.getMode())) {
            return new LettuceConnectionFactory(redisClusterConfiguration(pluginConfig), lettuceClientConfiguration);
        }
        return new LettuceConnectionFactory(redisStandaloneConfiguration(pluginConfig), lettuceClientConfiguration);
    }

    private LettuceClientConfiguration getLettuceClientConfiguration(final LicensePluginConfig pluginConfig) {
        return LettucePoolingClientConfiguration.builder().poolConfig(getPoolConfig(pluginConfig)).build();
    }

    private GenericObjectPoolConfig<StatefulConnection<?, ?>> getPoolConfig(final LicensePluginConfig pluginConfig) {
        GenericObjectPoolConfig<StatefulConnection<?, ?>> config = new GenericObjectPoolConfig<>();
        config.setMaxTotal(pluginConfig.getMaxActive());
        config.setMaxIdle(pluginConfig.getMaxIdle());
        config.setMinIdle(pluginConfig.getMinIdle());
        // if (pluginConfig.getMaxWait() != null) {
        config.setMaxWaitMillis(5000L);
        // }
        return config;
    }

    /**
     * Redis standalone configuration redis standalone configuration.
     *
     * @param pluginConfig the authx config
     * @return the redis standalone configuration
     */
    protected final RedisStandaloneConfiguration redisStandaloneConfiguration(final LicensePluginConfig pluginConfig) {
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

    private RedisClusterConfiguration redisClusterConfiguration(final LicensePluginConfig pluginConfig) {
        RedisClusterConfiguration config = new RedisClusterConfiguration();
        config.setClusterNodes(createRedisNode(pluginConfig.getUrl()));
        if (pluginConfig.getPassword() != null) {
            config.setPassword(RedisPassword.of(pluginConfig.getPassword()));
        }
        return config;
    }

    private RedisSentinelConfiguration redisSentinelConfiguration(final LicensePluginConfig pluginConfig) {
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
