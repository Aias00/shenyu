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

import io.lettuce.core.api.StatefulConnection;
import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.base.Splitter;
import com.google.common.collect.Lists;
import org.apache.commons.pool2.impl.GenericObjectPoolConfig;
import org.apache.shenyu.common.dto.PluginData;
import org.apache.shenyu.common.dto.RuleData;
import org.apache.shenyu.common.enums.PluginEnum;
import org.apache.shenyu.common.enums.RedisModeEnum;
import org.apache.shenyu.common.utils.GsonUtils;
import org.apache.shenyu.common.utils.Singleton;
import org.apache.shenyu.plugin.base.cache.CommonHandleCache;
import org.apache.shenyu.plugin.base.handler.PluginDataHandler;
import org.apache.shenyu.plugin.base.utils.BeanHolder;
import org.apache.shenyu.plugin.base.utils.CacheKeyUtils;
import org.apache.shenyu.plugin.frequency.limiter.algorithm.CustomSlidingWindowRateLimiterAlgorithm;
import org.apache.shenyu.plugin.frequency.limiter.config.CustomFrequencyLimiterConfig;
import org.apache.shenyu.plugin.frequency.limiter.handle.CustomRateLimiterHandle;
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
import java.util.Optional;
import java.util.function.Supplier;

/**
 * limit plugin handler.
 * @since 2022/11/21 17:34
 */
public class CustomRateLimiterPluginDataHandler implements PluginDataHandler {

    public static final Supplier<CommonHandleCache<String, CustomRateLimiterHandle>> CACHED_HANDLE =
            new BeanHolder<>(CommonHandleCache::new);

    private static final Logger LOG = LoggerFactory.getLogger(CustomRateLimiterPluginDataHandler.class);

    @Override
    public synchronized void handlerPlugin(final PluginData pluginData) {
        if (Objects.nonNull(pluginData) && Boolean.TRUE.equals(pluginData.getEnabled())) {
            //init redis
            CustomFrequencyLimiterConfig pluginConfig = GsonUtils.getInstance().fromJson(pluginData.getConfig(),
                    CustomFrequencyLimiterConfig.class);
            //spring data redisTemplate
            if (Objects.isNull(Singleton.INST.get(ReactiveRedisTemplate.class,
                    "CustomRateLimiterPluginReactiveRedisTemplate")) || Objects.isNull(
                    Singleton.INST.get(CustomFrequencyLimiterConfig.class)) || !pluginConfig.equals(Singleton.INST.get(CustomFrequencyLimiterConfig.class))) {
                LettuceConnectionFactory lettuceConnectionFactory = createLettuceConnectionFactory(pluginConfig);
                ReactiveRedisTemplate<?, ?> previous = Singleton.INST.get(ReactiveRedisTemplate.class,
                        "CustomRateLimiterPluginReactiveRedisTemplate");
                try {
                    lettuceConnectionFactory.afterPropertiesSet();
                    RedisSerializer<String> stringRedisSerializer = new StringRedisSerializer();
                    ObjectMapper om = new ObjectMapper();
                    Jackson2JsonRedisSerializer<Object> jacksonSerializer =
                            new Jackson2JsonRedisSerializer<>(om, Object.class);
                    // 指定要序列化的域，field,get和set,以及修饰符范围，ANY是都有包括private和public
                    om.setVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.ANY);
                    // 指定序列化输入的类型，类必须是非final修饰的，final修饰的类，比如String,Integer等会跑出异常
                    om.enableDefaultTyping(ObjectMapper.DefaultTyping.NON_FINAL);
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
                    Singleton.INST.single("CustomRateLimiterPluginReactiveRedisTemplate", reactiveRedisTemplate);
                    Singleton.INST.single(CustomFrequencyLimiterConfig.class, pluginConfig);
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
        ReactiveRedisTemplate<?, ?> previous = Singleton.INST.get(ReactiveRedisTemplate.class, "CustomRateLimiterPluginReactiveRedisTemplate");
        Singleton.INST.remove("CustomRateLimiterPluginReactiveRedisTemplate");
        Singleton.INST.remove(CustomFrequencyLimiterConfig.class.getName());
        if (previous != null && previous.getConnectionFactory() instanceof LettuceConnectionFactory) {
            destroyQuietly((LettuceConnectionFactory) previous.getConnectionFactory());
        }
    }

    private void destroyQuietly(final LettuceConnectionFactory factory) {
        try {
            factory.destroy();
        } catch (Exception ex) {
            LOG.warn("Failed to destroy frequency limiter Redis connection factory", ex);
        }
    }

    @Override
    public void handlerRule(final RuleData ruleData) {
        Optional.ofNullable(ruleData.getHandle()).ifPresent(s -> {
            final CustomRateLimiterHandle rateLimiterHandle = GsonUtils.getInstance().fromJson(s,
                    CustomRateLimiterHandle.class);
            CACHED_HANDLE.get().cachedHandle(CacheKeyUtils.INST.getKey(ruleData), rateLimiterHandle);
        });

        if (Singleton.INST.get(CustomSlidingWindowRateLimiterAlgorithm.class) == null) {
            Singleton.INST.single(CustomSlidingWindowRateLimiterAlgorithm.class,
                    new CustomSlidingWindowRateLimiterAlgorithm());
        }
    }

    @Override
    public void removeRule(final RuleData ruleData) {
        Optional.ofNullable(ruleData.getHandle()).ifPresent(s -> CACHED_HANDLE.get().removeHandle(CacheKeyUtils.INST.getKey(ruleData)));
    }

    @Override
    public String pluginNamed() {
        return PluginEnum.CUSTOM_FREQUENCY_LIMITER.getName();
    }


    private LettuceConnectionFactory createLettuceConnectionFactory(final CustomFrequencyLimiterConfig pluginConfig) {
        LettuceClientConfiguration lettuceClientConfiguration = getLettuceClientConfiguration(pluginConfig);
        if (RedisModeEnum.SENTINEL.getName().equals(pluginConfig.getMode())) {
            return new LettuceConnectionFactory(redisSentinelConfiguration(pluginConfig), lettuceClientConfiguration);
        }
        if (RedisModeEnum.CLUSTER.getName().equals(pluginConfig.getMode())) {
            return new LettuceConnectionFactory(redisClusterConfiguration(pluginConfig), lettuceClientConfiguration);
        }
        return new LettuceConnectionFactory(redisStandaloneConfiguration(pluginConfig), lettuceClientConfiguration);
    }

    private LettuceClientConfiguration getLettuceClientConfiguration(final CustomFrequencyLimiterConfig pluginConfig) {
        return LettucePoolingClientConfiguration.builder().poolConfig(getPoolConfig(pluginConfig)).build();
    }

    private GenericObjectPoolConfig<StatefulConnection<?, ?>> getPoolConfig(final CustomFrequencyLimiterConfig pluginConfig) {
        GenericObjectPoolConfig<StatefulConnection<?, ?>> config = new GenericObjectPoolConfig<>();
        config.setMaxTotal(pluginConfig.getMaxActive());
        config.setMaxIdle(pluginConfig.getMaxIdle());
        config.setMinIdle(pluginConfig.getMinIdle());
//        if (pluginConfig.getMaxWait() != null) {
        config.setMaxWaitMillis(5000L);
//        }
        return config;
    }

    /**
     * Redis standalone configuration redis standalone configuration.
     *
     * @param pluginConfig the authx config
     * @return the redis standalone configuration
     */
    protected final RedisStandaloneConfiguration redisStandaloneConfiguration(final CustomFrequencyLimiterConfig pluginConfig) {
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

    private RedisClusterConfiguration redisClusterConfiguration(final CustomFrequencyLimiterConfig pluginConfig) {
        RedisClusterConfiguration config = new RedisClusterConfiguration();
        config.setClusterNodes(createRedisNode(pluginConfig.getUrl()));
        if (pluginConfig.getPassword() != null) {
            config.setPassword(RedisPassword.of(pluginConfig.getPassword()));
        }
        return config;
    }

    private RedisSentinelConfiguration redisSentinelConfiguration(final CustomFrequencyLimiterConfig pluginConfig) {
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
