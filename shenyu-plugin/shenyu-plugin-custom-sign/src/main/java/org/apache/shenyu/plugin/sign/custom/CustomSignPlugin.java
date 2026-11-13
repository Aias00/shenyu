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

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.commons.lang3.StringUtils;
import org.apache.shenyu.common.dto.RuleData;
import org.apache.shenyu.common.dto.SelectorData;
import org.apache.shenyu.common.utils.GsonUtils;
import org.apache.shenyu.common.utils.Singleton;
import org.apache.shenyu.plugin.api.ShenyuPluginChain;
import org.apache.shenyu.plugin.api.result.ShenyuResultEnum;
import org.apache.shenyu.plugin.api.result.ShenyuResultWrap;
import org.apache.shenyu.plugin.api.utils.WebFluxResultUtils;
import org.apache.shenyu.plugin.base.AbstractShenyuPlugin;
import org.apache.shenyu.plugin.base.support.BodyInserterContext;
import org.apache.shenyu.plugin.base.support.CachedBodyOutputMessage;
import org.apache.shenyu.plugin.sign.custom.config.CustomSignPluginConfig;
import org.apache.shenyu.plugin.sign.custom.factory.HandlerFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ReactiveHttpOutputMessage;
import org.springframework.http.codec.HttpMessageReader;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpRequestDecorator;
import org.springframework.web.reactive.function.BodyInserter;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.server.HandlerStrategies;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import static org.apache.shenyu.plugin.base.utils.ResponseUtils.release;

public class CustomSignPlugin extends AbstractShenyuPlugin {
    
    private static final Logger LOG = LoggerFactory.getLogger(CustomSignPlugin.class);
    
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private static final TypeReference<List<Map<String, Object>>> APP_LIST_TYPE = new TypeReference<>() { };

    private static final List<HttpMessageReader<?>> MESSAGE_READERS = HandlerStrategies.builder().build().messageReaders();
    
    @Override
    protected Mono<Void> doExecute(final ServerWebExchange exchange, final ShenyuPluginChain chain, final SelectorData selector, final RuleData rule) {
        CustomSignPluginConfig pluginConfig = Singleton.INST.get(CustomSignPluginConfig.class);
        Object error = ShenyuResultWrap.error(exchange, ShenyuResultEnum.SIGN_IS_NOT_PASS, null);
        //        LOG.info("error obj:{}", JsonUtils.toJson(error));
        String clientId = getHeaderIgnoreCase(exchange.getRequest().getHeaders(), "clientId");
        String timestamp = getHeaderIgnoreCase(exchange.getRequest().getHeaders(), "timestamp");
        String sign = getHeaderIgnoreCase(exchange.getRequest().getHeaders(), "sign");
        if (StringUtils.isBlank(clientId)) {
            LOG.error("clientId is blank");
            return WebFluxResultUtils.result(exchange, error);
        }
        if (StringUtils.isBlank(sign)) {
            LOG.error("sign is blank");
            return WebFluxResultUtils.result(exchange, error);
        }
        if (StringUtils.isBlank(timestamp)) {
            LOG.error("timestamp is blank");
            error = ShenyuResultWrap.error(exchange, ShenyuResultEnum.SIGN_TIME_IS_TIMEOUT.getCode(), "请求时间不存在", null);
            return WebFluxResultUtils.result(exchange, error);
        }
        try {
            long parseLong = Long.parseLong(timestamp);
            if (System.currentTimeMillis() - parseLong > pluginConfig.getDelayMills()) {
                LOG.error("System.currentTimeMillis() - parseLong > pluginConfig.getDelayMills()");
                error = ShenyuResultWrap.error(exchange, ShenyuResultEnum.SIGN_TIME_IS_TIMEOUT.getCode(), "请求时间无效", null);
                return WebFluxResultUtils.result(exchange, error);
            }
        } catch (Exception e) {
            LOG.error("parsing timestamp error", e);
            error = ShenyuResultWrap.error(exchange, ShenyuResultEnum.SIGN_TIME_IS_TIMEOUT.getCode(), "请求时间无效", null);
            return WebFluxResultUtils.result(exchange, error);
        }
        
        final Object finalError = error;
        return this.getAppInfo(pluginConfig).flatMap(appInfoString -> {
            if (!appInfoString.isPresent()) {
                LOG.error("appInfo not present");
                return WebFluxResultUtils.result(exchange, finalError);
            }
            // 在这里处理异步结果 appInfo
            try {
                String appInfo = GsonUtils.getInstance().toJson(appInfoString.get());
                LOG.debug("appInfo : {}", appInfo);
                // Convert Redis value to List<Map>
                List<Map<String, Object>> appList;
                try {
                    appList = OBJECT_MAPPER.readValue(appInfo, APP_LIST_TYPE);
                } catch (JsonProcessingException e) {
                    LOG.error("Failed to parse Redis value to List<Map>", e);
                    return chain.execute(exchange);
                }
                
                // Check if any map contains matching method and URI
                Map<String, Object> appConfig = appList.stream().filter(map -> clientId.equalsIgnoreCase(String.valueOf(map.get("appKey")))).findFirst().orElse(null);
                
                if (appConfig == null) {
                    LOG.info("clientId {} not configured, skipping", clientId);
                    return WebFluxResultUtils.result(exchange, finalError);
                }
                
                ServerRequest serverRequest = ServerRequest.create(exchange, MESSAGE_READERS);
                // 缓存 request body
                BodyInserter<Mono<String>, ReactiveHttpOutputMessage> bodyInserter = BodyInserters.fromPublisher(serverRequest.bodyToMono(String.class), String.class);
                HttpHeaders headers = new HttpHeaders();
                headers.putAll(exchange.getRequest().getHeaders());
                headers.remove(HttpHeaders.CONTENT_LENGTH);
                CachedBodyOutputMessage outputMessage = new CachedBodyOutputMessage(exchange, headers);
                return bodyInserter.insert(outputMessage, new BodyInserterContext()).then(Mono.defer(() -> {
                    ServerHttpRequestDecorator decorator = new ModifyServerHttpRequestDecorator(headers, exchange.getRequest(), outputMessage);
                    boolean verified = HandlerFactory.handle(decorator, appConfig);
                    if (!verified) {
                        return WebFluxResultUtils.result(exchange, ShenyuResultWrap.error(exchange, ShenyuResultEnum.SIGN_IS_NOT_PASS, null));
                    }
                    return chain.execute(exchange.mutate().request(decorator).build());
                })).onErrorResume((Function<Throwable, Mono<Void>>) throwable -> release(outputMessage, throwable));
            } catch (Exception e) {
                LOG.error("验证sign失败", e);
                return WebFluxResultUtils.result(exchange, finalError);
            }
        });
        
    }
    
    
    @SuppressWarnings("unchecked")
    private Mono<Optional<Object>> getAppInfo(final CustomSignPluginConfig pluginConfig) {
        //a、以reactive的方式查询redis，获取token对应value值
        return Singleton.INST.get(ReactiveRedisTemplate.class, "CustomSignPluginReactiveRedisTemplate").opsForValue().get(pluginConfig.getCacheKey())
                //b、对redis返回结果进行Optional封装，这里v为String类型的用户id
                .map(Optional::ofNullable)
                //                //c、如果token无效，b不会执行，在这里返回1个值为null的Optional对象
                .switchIfEmpty(Mono.just(Optional.empty()));
    }
    
    /**
     * 忽略大小写获取请求头值
     *
     * @param headers HttpHeaders对象
     * @param headerName 请求头名称
     * @return 请求头值，如果不存在则返回null
     */
    private String getHeaderIgnoreCase(final HttpHeaders headers, final String headerName) {
        return headers.entrySet().stream()
                .filter(entry -> entry.getKey().equalsIgnoreCase(headerName))
                .findFirst()
                .map(entry -> entry.getValue().isEmpty() ? null : entry.getValue().get(0))
                .orElse(null);
    }
    
    @Override
    public int getOrder() {
        return 97;
    }
    
    @Override
    public String named() {
        return "custom_sign";
    }
    
    static class ModifyServerHttpRequestDecorator extends ServerHttpRequestDecorator {
        
        private final HttpHeaders headers;
        
        private final CachedBodyOutputMessage cachedBodyOutputMessage;
        
        ModifyServerHttpRequestDecorator(final HttpHeaders headers, final ServerHttpRequest delegate, final CachedBodyOutputMessage cachedBodyOutputMessage) {
            super(delegate);
            this.headers = headers;
            this.cachedBodyOutputMessage = cachedBodyOutputMessage;
        }
        
        //        @SuppressWarnings("NullableProblems")
        //        @Override
        //        public HttpHeaders getHeaders() {
        //            long contentLength = headers.getContentLength();
        //            HttpHeaders httpHeaders = new HttpHeaders();
        //            httpHeaders.putAll(headers);
        //            if (contentLength > 0) {
        //                httpHeaders.setContentLength(contentLength);
        //            } else {
        //                httpHeaders.set(HttpHeaders.TRANSFER_ENCODING, "chunked");
        //            }
        //            return httpHeaders;
        //        }
        
        @SuppressWarnings("NullableProblems")
        @Override
        public Flux<DataBuffer> getBody() {
            return cachedBodyOutputMessage.getBody();
        }
    }
}
