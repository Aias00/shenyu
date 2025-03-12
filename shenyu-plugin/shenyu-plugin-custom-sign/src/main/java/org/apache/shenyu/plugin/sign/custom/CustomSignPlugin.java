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
import org.springframework.http.HttpHeaders;
import org.springframework.http.ReactiveHttpOutputMessage;
import org.springframework.http.codec.HttpMessageReader;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpRequestDecorator;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.reactive.function.BodyInserter;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.server.HandlerStrategies;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.function.Function;

import static org.apache.shenyu.plugin.base.utils.ResponseUtils.release;

public class CustomSignPlugin extends AbstractShenyuPlugin {

    private static final Logger LOG = LoggerFactory.getLogger(CustomSignPlugin.class);

    private static final List<HttpMessageReader<?>> MESSAGE_READERS = HandlerStrategies.builder().build().messageReaders();

    @Override
    protected Mono<Void> doExecute(final ServerWebExchange exchange, final ShenyuPluginChain chain, final SelectorData selector, final RuleData rule) {

        CustomSignPluginConfig pluginConfig = Singleton.INST.get(CustomSignPluginConfig.class);
        Object error = ShenyuResultWrap.error(exchange, ShenyuResultEnum.SIGN_IS_NOT_PASS, null);
//        LOG.info("error obj:{}", JsonUtils.toJson(error));
        String appKey = exchange.getRequest().getHeaders().getFirst("appKey");
        String timestamp = exchange.getRequest().getHeaders().getFirst("timestamp");
        String sign = exchange.getRequest().getHeaders().getFirst("sign");
        if (StringUtils.isBlank(appKey)) {
            return WebFluxResultUtils.result(exchange, error);
        }
        if (StringUtils.isBlank(sign)) {
            return WebFluxResultUtils.result(exchange, error);
        }
        if (StringUtils.isBlank(timestamp)) {
            error = ShenyuResultWrap.error(exchange, ShenyuResultEnum.SIGN_TIME_IS_TIMEOUT.getCode(), "请求时间不存在", null);
            return WebFluxResultUtils.result(exchange, error);
        }
        try {
            long parseLong = Long.parseLong(timestamp);
            if (System.currentTimeMillis() - parseLong > pluginConfig.getDelayMills()) {
                error = ShenyuResultWrap.error(exchange, ShenyuResultEnum.SIGN_TIME_IS_TIMEOUT.getCode(), "请求时间无效", null);
                return WebFluxResultUtils.result(exchange, error);
            }
        } catch (Exception e) {
            LOG.error("parsing timestamp error", e);
            error = ShenyuResultWrap.error(exchange, ShenyuResultEnum.SIGN_TIME_IS_TIMEOUT.getCode(), "请求时间无效", null);
            return WebFluxResultUtils.result(exchange, error);
        }
        AppInfoDTO infoDTO = null;
        try {
            // TODO http调用改为从redis拿 通过redis交互
            RestTemplate restTemplate = new RestTemplate();
            String json = restTemplate.getForEntity(pluginConfig.getAppUrl() + "?appKey=" + appKey, String.class).getBody();
            LOG.info("got app info :{}", json);
            if (StringUtils.isNoneBlank(json)) {
                infoDTO = GsonUtils.getInstance().fromJson(json, AppInfoDTO.class);
            }
            if (null == infoDTO) {
                LOG.info("无法获取签名验证信息 appKey: {}", appKey);
                // 没有颁发过这个appKey
                return WebFluxResultUtils.result(exchange, error);
            }
            if (infoDTO.getEnabled() == 0) {
                LOG.info("应用未启用 appKey: {}", appKey);
                // 没有颁发过这个appKey
                error = ShenyuResultWrap.error(exchange, ShenyuResultEnum.SIGN_IS_NOT_PASS.getCode(), "应用未启用", null);
                return WebFluxResultUtils.result(exchange, error);
            }
        } catch (Exception e) {
            LOG.info("getting sign info error", e);
            return WebFluxResultUtils.result(exchange, error);
        }
        ServerRequest serverRequest = ServerRequest.create(exchange, MESSAGE_READERS);
//        Mono<String> mono = serverRequest.bodyToMono(String.class).switchIfEmpty(Mono.defer(() -> Mono.just(""))).flatMap(originalBody -> {
//            LOG.info("get body data success, data:{}", originalBody);
//            //process entity
////            String modify = operation(originalBody, paramMappingRuleHandle);
//            return Mono.just(originalBody);
//        });
        // 缓存 request body
        BodyInserter<Mono<String>, ReactiveHttpOutputMessage> bodyInserter = BodyInserters.fromPublisher(serverRequest.bodyToMono(String.class), String.class);
        HttpHeaders headers = new HttpHeaders();
        headers.putAll(exchange.getRequest().getHeaders());
        headers.remove(HttpHeaders.CONTENT_LENGTH);
        CachedBodyOutputMessage outputMessage = new CachedBodyOutputMessage(exchange, headers);
        AppInfoDTO appInfoDTO = infoDTO;
        return bodyInserter.insert(outputMessage, new BodyInserterContext())
                .then(Mono.defer(() -> {
                    ServerHttpRequestDecorator decorator = new ModifyServerHttpRequestDecorator(headers, exchange.getRequest(), outputMessage);
                    boolean verified = HandlerFactory.handle(decorator, appInfoDTO);
                    if (!verified) {
                        return WebFluxResultUtils.result(exchange, ShenyuResultWrap.error(exchange, ShenyuResultEnum.SIGN_IS_NOT_PASS, null));
                    }
                    return chain.execute(exchange.mutate().request(decorator).build());
                })).onErrorResume((Function<Throwable, Mono<Void>>) throwable -> release(outputMessage, throwable));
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

        ModifyServerHttpRequestDecorator(final HttpHeaders headers,
                                         final ServerHttpRequest delegate,
                                         final CachedBodyOutputMessage cachedBodyOutputMessage) {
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
