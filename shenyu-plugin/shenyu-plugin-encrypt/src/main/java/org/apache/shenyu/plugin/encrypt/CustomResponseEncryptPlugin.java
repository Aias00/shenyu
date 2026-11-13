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

package org.apache.shenyu.plugin.encrypt;

import cn.hutool.core.util.ObjectUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import org.apache.commons.lang3.StringUtils;
import org.apache.shenyu.common.constant.Constants;
import org.apache.shenyu.common.dto.RuleData;
import org.apache.shenyu.common.dto.SelectorData;
import org.apache.shenyu.common.enums.PluginEnum;
import org.apache.shenyu.common.utils.GsonUtils;
import org.apache.shenyu.common.utils.Singleton;
import org.apache.shenyu.plugin.api.ShenyuPluginChain;
import org.apache.shenyu.plugin.api.context.ShenyuContext;
import org.apache.shenyu.plugin.api.result.ShenyuResultWrap;
import org.apache.shenyu.plugin.api.utils.WebFluxResultUtils;
import org.apache.shenyu.plugin.base.AbstractShenyuPlugin;
import org.apache.shenyu.plugin.base.utils.ResponseUtils;
import org.apache.shenyu.plugin.encrypt.constant.EncryptConstant;
import org.apache.shenyu.plugin.encrypt.dto.ApplierEncryptConfig;
import org.apache.shenyu.plugin.encrypt.dto.ApplierServerEncryptConfig;
import org.apache.shenyu.plugin.encrypt.enums.EncryptAndDecryptEnum;
import org.apache.shenyu.plugin.encrypt.enums.EncryptEnum;
import org.apache.shenyu.plugin.encrypt.utils.EncryptUtils;
import org.apache.shenyu.plugin.encrypt.utils.TypeTransferUtil;
import org.apache.shenyu.plugin.encrypt.vo.ApplierEncryptConfigResponseBodyVo;
import org.reactivestreams.Publisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.http.server.reactive.ServerHttpResponseDecorator;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.util.annotation.NonNull;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * 应用方请求结果响应加密解密插件.
 * 1、整体思路是只要加密失败,直接抛出异常,不再进行处理.
 * 2、此处加密只是针对响应体body进行加密,不对响应体header进行加密.
 * @since : 2023/1/3 11:02
 */
public class CustomResponseEncryptPlugin extends AbstractShenyuPlugin {

    // 应用方加密配置缓存key前缀 后面拼接appKey
    public static final String APPLIER_ENCRYPT_CONFIG = "applierEncryptConfig:";

    // 应用方对服务加密配置缓存key前缀 后面拼接appKey:path
    public static final String APPLIER_SERVER_ENCRYPT_CONFIG = "applierServerEncryptConfig:";

    private static final Logger LOG = LoggerFactory.getLogger(CustomResponseEncryptPlugin.class);

    /**
     * 构建加密结果 (重写对配置的字段进行加密).
     *
     * @param applierResponseBodyVo 应用方响应体配置的需要加密的字段
     * @param paramBodyOriginBody   原始请求响应的结果
     * @param responseDecryptType   出参加密类型：des,sm4,rsa,sm2
     * @param secretKey             密钥
     * @return 返回信息
     * @since : 2023/6/12 2:14
     */
    private static JSONObject buildEncryptResult(final ApplierEncryptConfigResponseBodyVo applierResponseBodyVo,
                                                 final JSONObject paramBodyOriginBody, final String responseDecryptType,
                                                 final String secretKey) {
        // 如果进来是root层, 直接获取孩子,跳过root层
        List<ApplierEncryptConfigResponseBodyVo> childList = applierResponseBodyVo.getChildList();
        if (ObjectUtil.isEmpty(childList)) {
            /**
             * 如果当前节点的孩子是空的，值节点也是空的，那么返回一个新的JSONObject对象。
             * 如果当前节点的孩子是空的，但是值节点不为空，那么返回当前节点的值。
             * 整体意思是data节点选择了加密，但是下面没有选择一个要进行加密的字段，那么是不需要加密的，把当前节点的值返回回去，而不再是返回一个新的JSONObject对象。
             */
            if (ObjectUtil.isEmpty(paramBodyOriginBody)) {
                return new JSONObject();
            } else {
                return paramBodyOriginBody;
            }
        }

        // 遍历响应体配置的需要加密的字段
        for (ApplierEncryptConfigResponseBodyVo firstResponseInfo : childList) {
            String name = firstResponseInfo.getName();
            String firstParamValueType = firstResponseInfo.getParamValueType();
            // firstParamValueType 的值是 string、integer、long、boolean、object、array
            if (EncryptConstant.OBJECT_TYPE.equals(firstParamValueType)) {
                JSONObject firstJsonObject = (JSONObject) paramBodyOriginBody.get(name);
                JSONObject newResult = buildEncryptResult(firstResponseInfo, firstJsonObject, responseDecryptType,
                        secretKey);
                // 加密结束将这个值重新放到原来的 JSONObject 结构中进行覆盖
                paramBodyOriginBody.put(name, newResult);
            } else if (EncryptConstant.ARRAY_TYPE.equals(firstParamValueType)) {
                // 如果是array,array的下一层级就是 array-items。array-items的类型就是object类型。并且出现array-items的时候,只有一层,
                // 在递归的时候直接获取孩子信息，所以出现 firstResponseInfo.getChildList().get(0)
                // String jsonString = JSON.toJSONString(dataObj.toString());
                JSONArray dataJsonArray = JSON.parseArray(paramBodyOriginBody.getString(name));
                if (ObjectUtil.isNotEmpty(dataJsonArray)) {
                    JSONArray resultDataArray = new JSONArray();
                    dataJsonArray.forEach(item -> {
                        JSONObject changeObject = (JSONObject) item;
                        // 2023-08-22新加判断空逻辑
                        if (ObjectUtil.isEmpty(firstResponseInfo.getChildList())) {
                            resultDataArray.add(item);
                        } else {
                            ApplierEncryptConfigResponseBodyVo applierEncryptConfig =
                                    firstResponseInfo.getChildList().get(0);
                            // 如果array-items层没有找到孩子节点信息，说明这个地方不需要加密，需要把原来的值存进来
                            if (ObjectUtil.isEmpty(applierEncryptConfig.getChildList())) {
                                resultDataArray.add(item);
                            } else {
                                // 递归孩子信息，继续对字段进行加密处理
                                JSONObject newResult = buildEncryptResult(applierEncryptConfig, changeObject,
                                        responseDecryptType, secretKey);
                                resultDataArray.add(newResult);
                            }
                        }
                    });
                    paramBodyOriginBody.put(name, resultDataArray);
                }
            } else {
                // 普通参数类型直接加密
                Object value = paramBodyOriginBody.get(name);
                Object changeParamValue = TypeTransferUtil.checkParamTypeAndTransfer(firstParamValueType, value, name);
                // 结果不为空才进行加密,结果为空不进行操作(依旧是原值)
                if (ObjectUtil.isNotEmpty(changeParamValue)) {
                    String ecryptValue = EncryptUtils.encryptContentByEncryptType(responseDecryptType,
                            changeParamValue + "", secretKey);
                    if (StringUtils.isBlank(ecryptValue)) {
                        throw new RuntimeException(EncryptConstant.ENCRYPT_ERROR_MESSAGE);
                    }
                    // 加密结束将这个值重新放到原来的 JSONObject 结构中进行覆盖
                    paramBodyOriginBody.put(name, ecryptValue);
                }
            }
        }
        return paramBodyOriginBody;
    }

    /**
     * 应用方响应体参数加密.
     * 只加密body体,不加密header体.
     * @param exchange 上下文信息
     * @param chain chain
     * @param selector selector
     * @param rule rule
     * @since : 2023/1/3 11:03
     */
    @Override
    protected Mono<Void> doExecute(final ServerWebExchange exchange, final ShenyuPluginChain chain,
                                   final SelectorData selector,
                                   final RuleData rule) {
        LOG.debug("开始处理响应报文加密逻辑");
        final ShenyuContext shenyuContext = exchange.getAttribute(Constants.CONTEXT);
        assert shenyuContext != null;
        String appKey = shenyuContext.getAppKey();
        String urlPath = exchange.getRequest().getURI().getPath();
        if (StringUtils.isEmpty(appKey)) {
            LOG.debug("处理响应报文加密逻辑, appKey is null");
            return chain.execute(exchange);
        }
        ReactiveRedisTemplate redisTemplate = Singleton.INST.get(ReactiveRedisTemplate.class,
                "CustomEncryptPluginReactiveRedisTemplate");
        if (Objects.isNull(redisTemplate)) {
            LOG.debug("处理响应报文加密逻辑, redisTemplate is null");
            return chain.execute(exchange);
        }
        return handleApplierEncryptConfig(exchange, chain, appKey, urlPath, redisTemplate);
    }

    private Mono<Void> handleApplierEncryptConfig(final ServerWebExchange exchange, final ShenyuPluginChain chain,
                                                  final String appKey, final String urlPath,
                                                  final ReactiveRedisTemplate redisTemplate) {
        String applierEncryptKey = APPLIER_ENCRYPT_CONFIG + appKey;
        Mono<Optional<List<Object>>> mono = redisTemplate.opsForValue().get(applierEncryptKey)
                .map(Optional::ofNullable)
                .switchIfEmpty(Mono.just(Optional.empty()));
        return mono.flatMap(config -> {
            if (!config.isPresent()) {
                LOG.debug("应用方: {} 未配置有效的密钥信息,不进行请求解密处理", appKey);
                return chain.execute(exchange);
            }
            return handleApplierServerEncryptConfig(exchange, chain, appKey, urlPath, redisTemplate, config);
        });
    }

    private Mono<Void> handleApplierServerEncryptConfig(final ServerWebExchange exchange, final ShenyuPluginChain chain,
                                                        final String appKey, final String urlPath,
                                                        final ReactiveRedisTemplate redisTemplate,
                                                        final Optional<List<Object>> config) {
        String applierServerEncryptKey = APPLIER_SERVER_ENCRYPT_CONFIG + appKey + ":" + urlPath;
        Mono<Optional<Object>> applierServerEncryptMono = redisTemplate.opsForValue().get(applierServerEncryptKey)
                .map(Optional::ofNullable)
                .switchIfEmpty(Mono.just(Optional.empty()));
        return applierServerEncryptMono.flatMap(serverConfig -> {
            if (!serverConfig.isPresent()) {
                LOG.debug("应用方: {} 对服务: {}未配置有效的密钥信息,不进行返回加密处理", appKey, urlPath);
                return chain.execute(exchange);
            }
            return processEncryptConfig(exchange, chain, appKey, urlPath, config, serverConfig);
        });
    }

    private Mono<Void> processEncryptConfig(final ServerWebExchange exchange, final ShenyuPluginChain chain,
                                            final String appKey, final String urlPath,
                                            final Optional<List<Object>> config,
                                            final Optional<Object> serverConfig) {
        String serverConfigInfo = GsonUtils.getInstance().toJson(serverConfig.get());
        LOG.debug("应用方: {} 对服务: {}配置的加密信息: {}", appKey, urlPath, serverConfigInfo);
        ApplierServerEncryptConfig applierServerEncryptConfig =
                GsonUtils.getInstance().fromJson(serverConfigInfo, ApplierServerEncryptConfig.class);
        if (applierServerEncryptConfig == null) {
            LOG.debug("应用方: {} 对服务: {}未配置有效的密钥信息,不进行返回加密处理", appKey, urlPath);
            return chain.execute(exchange);
        }
        if (applierServerEncryptConfig.getIsEncrypt() == null || applierServerEncryptConfig.getIsEncrypt() != null && applierServerEncryptConfig.getIsEncrypt() == 0) {
            LOG.debug("应用方: {} 对服务: {}未开启加解密配置,不进行返回加密处理", appKey, urlPath);
            return chain.execute(exchange);
        }
        if (applierServerEncryptConfig.getResponseIsEncrypt() == null || applierServerEncryptConfig.getResponseIsEncrypt() != null && applierServerEncryptConfig.getResponseIsEncrypt() == 0) {
            LOG.debug("应用方: {} 对服务: {}没有开启响应加密,不进行返回加密处理", appKey, urlPath);
            return chain.execute(exchange);
        }
        return handleEncryptLogic(exchange, chain, config, applierServerEncryptConfig);
    }

    private Mono<Void> handleEncryptLogic(final ServerWebExchange exchange, final ShenyuPluginChain chain,
                                          final Optional<List<Object>> config,
                                          final ApplierServerEncryptConfig applierServerEncryptConfig) {
        String configInfo = GsonUtils.getInstance().toJson(config.get());
        ApplierEncryptConfig applierEncryptConfig = GsonUtils.getInstance().fromJson(configInfo,
                ApplierEncryptConfig.class);

        String secretKey = getSecretKey(applierEncryptConfig);
        if (StringUtils.isBlank(secretKey)) {
            Object error = ShenyuResultWrap.error(exchange, 1116, "应用方响应参数加密,加密密钥不能为空！", null);
            return WebFluxResultUtils.result(exchange, error);
        }

        String responseBodyConfig = applierServerEncryptConfig.getResponseBodyConfig();
        Integer allResponseEncrypt = 0;
        if (ObjectUtil.isNotEmpty(applierEncryptConfig)) {
            allResponseEncrypt = applierServerEncryptConfig.getAllResponseEncrypt();
        }
        if ((allResponseEncrypt == null || allResponseEncrypt == 0) && StringUtils.isBlank(responseBodyConfig)) {
            LOG.debug("未开启整体返回报文加密 且字段加密设置为空，直接返回原始报文内容");
            return chain.execute(exchange);
        }
        return chain.execute(exchange.mutate().response(new EncryptResponseDecorator(exchange,
                applierEncryptConfig, applierServerEncryptConfig)).build());
    }

    private String getSecretKey(final ApplierEncryptConfig applierEncryptConfig) {
        String secretKey = null;
        String responseDecryptType = applierEncryptConfig.getResponseDecryptType();
        if (responseDecryptType.equals(EncryptEnum.DES.getCode()) || responseDecryptType.equals(EncryptEnum.SM4.getCode())) {
            secretKey = applierEncryptConfig.getEncryptSymmetricalKey();
        } else if (responseDecryptType.equals(EncryptEnum.RSA.getCode()) || responseDecryptType.equals(EncryptEnum.SM2.getCode())) {
            secretKey = applierEncryptConfig.getEncryptPublicKey();
        }
        return secretKey;
    }

    @Override
    public int getOrder() {
        // 排在 responsePlug 插件之前
        return PluginEnum.CUSTOM_RESPONSE_ENCRYPT.getCode();
    }

    @Override
    public String named() {
        return PluginEnum.CUSTOM_RESPONSE_ENCRYPT.getName();
    }


    static class EncryptResponseDecorator extends ServerHttpResponseDecorator {

        private final ServerWebExchange exchange;

        private final ApplierEncryptConfig applierEncryptConfig;

        private final ApplierServerEncryptConfig applierServerEncryptConfig;

        EncryptResponseDecorator(final ServerWebExchange exchange,
                                 final ApplierEncryptConfig applierEncryptConfig,
                                 final ApplierServerEncryptConfig applierServerEncryptConfig) {
            super(exchange.getResponse());
            this.exchange = exchange;
            this.applierEncryptConfig = applierEncryptConfig;
            this.applierServerEncryptConfig = applierServerEncryptConfig;
        }

        @Override
        @NonNull
        @SuppressWarnings("unchecked")
        public Mono<Void> writeWith(@NonNull final Publisher<? extends DataBuffer> body) {
            ClientResponse clientResponse = ResponseUtils.buildClientResponse(this.getDelegate(), body);
            Mono<JSONObject> mono =
                    clientResponse.bodyToMono(String.class).flatMap(originalBody -> strategyMatch(originalBody,
                            this.applierEncryptConfig, this.applierServerEncryptConfig, this.exchange));
            return ResponseUtils.writeWith(clientResponse, this.exchange, mono, JSONObject.class);
        }

        @SuppressWarnings("rawtypes")
        private Mono strategyMatch(final String originalBody, final ApplierEncryptConfig applierEncryptConfig,
                                   final ApplierServerEncryptConfig applierServerEncryptConfig,
                                   final ServerWebExchange exchange) {
            // 原始请求结果(类型是JSONObject类型,处理完放进去还是需要JSONObject类型)
            JSONObject paramBodyOriginBody = JSONObject.parseObject(originalBody);
            String secretKey = null;
            // 出参加密类型：des,sm4,rsa,sm2
            String responseDecryptType = applierEncryptConfig.getResponseDecryptType();
            if (responseDecryptType.equals(EncryptEnum.DES.getCode()) || responseDecryptType.equals(EncryptEnum.SM4.getCode())) {
                secretKey = applierEncryptConfig.getEncryptSymmetricalKey();
            } else if (responseDecryptType.equals(EncryptEnum.RSA.getCode()) || responseDecryptType.equals(EncryptEnum.SM2.getCode())) {
                secretKey = applierEncryptConfig.getEncryptPublicKey();
            }
            if (StringUtils.isBlank(secretKey)) {
                Object error = ShenyuResultWrap.error(exchange, 1116, "应用方响应参数加密,加密密钥不能为空！", null);
                return WebFluxResultUtils.result(exchange, error);
            }
            // 1、首先获取加密字段,对单个字段进行加密
            String responseBodyConfig = applierServerEncryptConfig.getResponseBodyConfig();
            // 获取整体返回加密设置
            Integer allResponseEncrypt = 0;
            if (ObjectUtil.isNotEmpty(applierEncryptConfig)) {
                allResponseEncrypt = applierServerEncryptConfig.getAllResponseEncrypt();
            }
            // 2028-08-28新增,当没有配置加密字段,但是打开了整体加密,那么直接对整个原生结果进行加密
            if (allResponseEncrypt != null && allResponseEncrypt == 1 && StringUtils.isBlank(responseBodyConfig)) {
                String result = paramBodyOriginBody.toJSONString();
                String allEncryptResult = EncryptUtils.encryptContentByEncryptType(responseDecryptType, result,
                        secretKey);
                if (StringUtils.isBlank(allEncryptResult)) {
                    Object error = ShenyuResultWrap.error(exchange,
                            EncryptAndDecryptEnum.APPLIER_RESPONSE_POST_ALL_PARAM_DECRYPT_ERROR.getCode(),
                            EncryptAndDecryptEnum.APPLIER_RESPONSE_POST_ALL_PARAM_DECRYPT_ERROR.getMsg(), null);
                    return WebFluxResultUtils.result(exchange, error);
                }
                JSONObject resultJsonObject = new JSONObject();
                resultJsonObject.put(EncryptConstant.ENC_RESULT, allEncryptResult);
                return Mono.just(resultJsonObject);
            }
            ApplierEncryptConfigResponseBodyVo applierResponseBodyVo =
                    GsonUtils.getInstance().fromJson(responseBodyConfig, ApplierEncryptConfigResponseBodyVo.class);
            // 部分字段加密结果
            Object dataObj = paramBodyOriginBody.get("data");
            if (Objects.nonNull(dataObj)) {
                JSONObject dataJsonObj = JSON.parseObject(dataObj.toString());
                String result = buildEncryptResult(applierResponseBodyVo, dataJsonObj, responseDecryptType,
                        secretKey).toJSONString();
                if (StringUtils.isBlank(result)) {
                    Object error = ShenyuResultWrap.error(exchange,
                            EncryptAndDecryptEnum.APPLIER_RESPONSE_POST_PART_PARAM_DECRYPT_ERROR.getCode(),
                            EncryptAndDecryptEnum.APPLIER_RESPONSE_POST_PART_PARAM_DECRYPT_ERROR.getMsg(), null);
                    return WebFluxResultUtils.result(exchange, error);
                }
                paramBodyOriginBody.put("data", JSON.parseObject(result));
            }
            // 出参整体加密，0：不加密，1：加密。 如果需要整体参数加密，将加密的信息整体进行整体加密
            LOG.debug("出参整体是否加密: {}", allResponseEncrypt);
            if (allResponseEncrypt != null && allResponseEncrypt == 1) {
                LOG.debug("开始进行出参整体加密");
                String allEncryptResult = EncryptUtils.encryptContentByEncryptType(responseDecryptType,
                        paramBodyOriginBody.toJSONString(), secretKey);
                if (StringUtils.isBlank(allEncryptResult)) {
                    Object error = ShenyuResultWrap.error(exchange,
                            EncryptAndDecryptEnum.APPLIER_RESPONSE_POST_ALL_PARAM_DECRYPT_ERROR.getCode(),
                            EncryptAndDecryptEnum.APPLIER_RESPONSE_POST_ALL_PARAM_DECRYPT_ERROR.getMsg(), null);
                    return WebFluxResultUtils.result(exchange, error);
                }
                // 3、将加密后的信息重新放入响应结果body中并直接返回
                JSONObject resultJsonObject = new JSONObject();
                resultJsonObject.put(EncryptConstant.ENC_RESULT, allEncryptResult);
                return Mono.just(resultJsonObject);
            }
            return Mono.just(paramBodyOriginBody);
        }
    }
}
