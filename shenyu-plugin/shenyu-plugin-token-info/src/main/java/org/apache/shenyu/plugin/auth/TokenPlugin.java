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

package org.apache.shenyu.plugin.auth;

import org.apache.commons.lang3.StringUtils;
import org.apache.shenyu.common.dto.RuleData;
import org.apache.shenyu.common.dto.SelectorData;
import org.apache.shenyu.common.utils.JsonUtils;
import org.apache.shenyu.common.utils.Singleton;
import org.apache.shenyu.plugin.api.ShenyuPluginChain;
import org.apache.shenyu.plugin.api.result.ShenyuResultEnum;
import org.apache.shenyu.plugin.api.result.ShenyuResultWrap;
import org.apache.shenyu.plugin.auth.config.TokenPluginConfig;
import org.apache.shenyu.plugin.base.AbstractShenyuPlugin;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.http.HttpCookie;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public class TokenPlugin extends AbstractShenyuPlugin {

    private static final Logger LOG = LoggerFactory.getLogger(TokenPlugin.class);

    @Override
    public int getOrder() {
        return 96;
    }

    @Override
    public String named() {
        return "token_info";
    }


    @Override
    protected Mono<Void> doExecute(final ServerWebExchange exchange, final ShenyuPluginChain chain, final SelectorData selector, final RuleData rule) {

        TokenPluginConfig pluginConfig = Singleton.INST.get(TokenPluginConfig.class);
        if (LOG.isDebugEnabled()) {
            LOG.debug("get config:{}", JsonUtils.toJson(pluginConfig));
        }
        String tokenName = pluginConfig.getTokenName().toLowerCase(Locale.ROOT);
        // 尝试从cookie获取token
        HttpCookie cookie = exchange.getRequest().getCookies().getFirst(tokenName);
        String token = null;
        if (null != cookie) {
            token = cookie.getValue();
        }
        // cookie中获取失败的话，从header获取
        if (StringUtils.isBlank(token)) {
            token = exchange.getRequest().getHeaders().getFirst(tokenName);
        }
        // 都获取失败的话，不报错，直接转发。
        if (StringUtils.isBlank(token)) {
            LOG.debug("get tokenName:{}, token is blank", tokenName);
            return chain.execute(exchange);
        }
        LOG.debug("get tokenName:{}, tokenValue:{}, prefix:{}", tokenName, token, pluginConfig.getTokenCacheKeyPrefix());
        Object error = ShenyuResultWrap.error(exchange, ShenyuResultEnum.ERROR_TOKEN, null);
        Mono<Void> mono = this.getUserTokenInfo(pluginConfig.getTokenCacheKeyPrefix(), token)
                .flatMap(tokenValue -> {
                    if (!tokenValue.isPresent()) {
                        LOG.debug("get tokenName:{}, tokenInfo not present", tokenName);
                        return chain.execute(exchange);
                    }
                    // 在这里处理异步结果tokenValue
                    String userInfo = tokenValue.get();
                    LOG.debug("get userInfo:{}", userInfo);
                    // 将userInfo转换成map
                    Map<String, Object> userInfoMap = JsonUtils.jsonToMap(userInfo, Object.class);
//                    Map<String, String> userInfoMap = GsonUtils.getInstance().fromJson(userInfo, Map.class);
                    String encoded = URLEncoder.encode(userInfo, StandardCharsets.UTF_8);
                    exchange.getAttributes().put("userInfo", userInfoMap);
                    if (LOG.isDebugEnabled()) {
                        LOG.debug("get userInfoMap:{}", JsonUtils.toJson(userInfoMap));
                    }
                    ServerHttpRequest modifiedRequest = exchange.getRequest()
                            .mutate()
                            .headers(httpHeaders -> {
                                if (userInfoMap.get("id") != null) {
                                    httpHeaders.set("userId", userInfoMap.get("id").toString());
                                }
                                httpHeaders.set("userName", (String) userInfoMap.getOrDefault("username", ""));
                                httpHeaders.set("account", (String) userInfoMap.getOrDefault("account", ""));
                                if (userInfoMap.get("deptId") != null) {
                                    httpHeaders.set("deptId", userInfoMap.get("deptId").toString());
                                }
                                if (userInfoMap.get("tenantId") != null) {
                                    httpHeaders.set("tenantId", userInfoMap.get("tenantId").toString());
                                }
                                httpHeaders.set(pluginConfig.getInfoKeyName(), encoded);
                            })
                            .build();
                    ServerWebExchange modifiedExchange =
                            exchange.mutate().request(modifiedRequest).build();
                    return chain.execute(modifiedExchange);
                });
        return mono;
    }

    @SuppressWarnings("unchecked")
    private Mono<Optional<String>> getUserTokenInfo(final String tokenCacheKeyPrefix, final String token) {
        LOG.debug("get userInfo, tokenKey:{}", tokenCacheKeyPrefix + token);
        //a、以reactive的方式查询redis，获取token对应value值
        return Singleton.INST.get(ReactiveRedisTemplate.class, "TokenPluginReactiveRedisTemplate").opsForValue().get(tokenCacheKeyPrefix + token)
                //b、对redis返回结果进行Optional封装，这里v为String类型的用户id
                .map(Optional::ofNullable)
//                //c、如果token无效，b不会执行，在这里返回1个值为null的Optional对象
                .switchIfEmpty(Mono.just(Optional.empty()));
    }

}
