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

package org.apache.shenyu.plugin.frequency.limiter;

import com.google.common.collect.Lists;
import org.apache.shenyu.common.dto.RuleData;
import org.apache.shenyu.common.dto.SelectorData;
import org.apache.shenyu.common.enums.PluginEnum;
import org.apache.shenyu.common.utils.JsonUtils;
import org.apache.shenyu.common.utils.Singleton;
import org.apache.shenyu.plugin.api.ShenyuPluginChain;
import org.apache.shenyu.plugin.base.AbstractShenyuPlugin;
import org.apache.shenyu.plugin.base.utils.CacheKeyUtils;
import org.apache.shenyu.plugin.frequency.limiter.algorithm.CustomSlidingWindowRateLimiterAlgorithm;
import org.apache.shenyu.plugin.frequency.limiter.handle.CustomRateLimiterHandle;
import org.apache.shenyu.plugin.frequency.limiter.handler.CustomRateLimiterPluginDataHandler;
import org.apache.shenyu.plugin.ratelimiter.response.RateLimiterResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;


/**
 * servicelimit-invoke frequecy limit.
 * @since 2022/11/18 17:09
 */
@Component
public class CustomFrequencyLimiterPlugin extends AbstractShenyuPlugin {

    private static final Logger LOG = LoggerFactory.getLogger(CustomFrequencyLimiterPlugin.class);

    private static final String USER_AGENT = "User-Agent";

    private static final String HOST = "Host";

    @Override
    public String named() {
        return PluginEnum.CUSTOM_FREQUENCY_LIMITER.getName();
    }

    @Override
    public int getOrder() {
        return PluginEnum.CUSTOM_FREQUENCY_LIMITER.getCode();
    }

    @Override
    protected Mono<Void> doExecute(final ServerWebExchange exchange, final ShenyuPluginChain chain,
                                   final SelectorData selector,
                                   final RuleData rule) {
        if (LOG.isDebugEnabled()) {
            LOG.debug("判断是否触发限流规则-调用频率限制: {}", JsonUtils.toJson(rule));
        }
        CustomRateLimiterHandle limiterHandle = CustomRateLimiterPluginDataHandler.CACHED_HANDLE.get()
                .obtainHandle(CacheKeyUtils.INST.getKey(rule));

        final String path = exchange.getRequest().getPath().toString();
        return isAllowed(path, limiterHandle)
                .flatMap(response -> {
                    if (!response.isAllowed()) {
                        if (LOG.isDebugEnabled()) {
                            LOG.debug("触发了限流规则-调用频率限制: {}", JsonUtils.toJson(rule));
                        }
                        ServerHttpRequest modifiedRequest = exchange.getRequest()
                                .mutate()
                                .headers(httpHeaders -> httpHeaders.set("frequencyLimiterNotPass", "true"))
                                .build();
                        ServerWebExchange modifiedExchange =
                                exchange.mutate().request(modifiedRequest).build();
                        return chain.execute(modifiedExchange);
                    }
                    return chain.execute(exchange);
                });
    }

    public Mono<RateLimiterResponse> isAllowed(final String serverPath, final CustomRateLimiterHandle limiterHandle) {
        double burstCapacity = limiterHandle.getBurstCapacity();
        final Integer windowSize = limiterHandle.getWindowSize();

        CustomSlidingWindowRateLimiterAlgorithm rateLimiterAlgorithm =
                Singleton.INST.get(CustomSlidingWindowRateLimiterAlgorithm.class);
        final List<String> keys = rateLimiterAlgorithm.getKeys(serverPath);
        RedisScript redisScript = rateLimiterAlgorithm.getScript();
        List<Object> args = Lists.newArrayList();
        args.add(burstCapacity);
        args.add(Instant.now().getEpochSecond());
        args.add(windowSize);
        Flux<List<Long>> flux = Singleton.INST.get(ReactiveRedisTemplate.class,
                        "CustomRateLimiterPluginReactiveRedisTemplate")
                .execute(redisScript, keys, args)
//                .map(Optional::ofNullable)
                .switchIfEmpty(Flux.just(Lists.newArrayList()));
        return flux
                .reduce(new ArrayList<Long>(), (longs, l) -> {
                    longs.addAll(l);
                    return longs;
                })
                .map(results -> {
                    boolean allowed = results.get(0) == 1L;
                    Long tokensLeft = results.get(1);
                    return new RateLimiterResponse(allowed, tokensLeft, null);
                })
                .doOnError(throwable -> LOG.error("Error occurred while judging if user is allowed by RedisRateLimiter:{}", throwable.getMessage()));
    }

}
