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
import org.apache.shenyu.plugin.base.support.BodyInserterContext;
import org.apache.shenyu.plugin.base.support.CachedBodyOutputMessage;
import org.apache.shenyu.plugin.base.utils.HttpParamConverter;
import org.apache.shenyu.plugin.base.utils.ResponseUtils;
import org.apache.shenyu.plugin.encrypt.constant.EncryptConstant;
import org.apache.shenyu.plugin.encrypt.dto.ApplierEncryptConfig;
import org.apache.shenyu.plugin.encrypt.dto.ApplierServerEncryptConfig;
import org.apache.shenyu.plugin.encrypt.enums.EncryptAndDecryptEnum;
import org.apache.shenyu.plugin.encrypt.enums.EncryptEnum;
import org.apache.shenyu.plugin.encrypt.enums.HeaderEnum;
import org.apache.shenyu.plugin.encrypt.utils.EncryptUtils;
import org.apache.shenyu.plugin.encrypt.vo.ApplierEncryptConfigCommonVo;
import org.apache.shenyu.plugin.encrypt.vo.ApplierEncryptConfigPostJsonVo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ReactiveHttpOutputMessage;
import org.springframework.http.codec.HttpMessageReader;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpRequestDecorator;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.ObjectUtils;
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
import java.util.stream.Collectors;

import static org.apache.shenyu.plugin.base.utils.ResponseUtils.release;

/**
 * 应用方请求参数解密插件 整体思路是只要解密失败,直接抛出异常,不再进行处理.
 *
 * @since : 2022-12-27 14:30
 */
@Component
public class CustomEncryptPlugin extends AbstractShenyuPlugin {


    // 应用方加密配置缓存key前缀 后面拼接appKey
    public static final String APPLIER_ENCRYPT_CONFIG = "applierEncryptConfig:";

    // 应用方对服务加密配置缓存key前缀 后面拼接appKey:path
    public static final String APPLIER_SERVER_ENCRYPT_CONFIG = "applierServerEncryptConfig:";

    private static final Logger LOG = LoggerFactory.getLogger(CustomEncryptPlugin.class);

    private static final List<HttpMessageReader<?>> MESSAGE_READERS =
            HandlerStrategies.builder().build().messageReaders();

    /**
     * 请求body内容.
     */
    private static final String PARAM_BODY = "param_body";

    /**
     * 请求query内容.
     */
    private static final String PARAM_QUERY = "param_query";

    /**
     * post-body形式类型解密.
     *
     * @param applierEncryptConfig       应用方基本密钥信息配置
     * @param applierServerEncryptConfig 应用方加密字段配置
     * @param paramBody                  待解密的内容
     * @param secretKey                  密钥
     * @since : 2023/1/4 2:45
     */
    private static String decryptJsonParam(final ApplierEncryptConfig applierEncryptConfig,
                                           final ApplierServerEncryptConfig applierServerEncryptConfig,
                                           final String paramBody,
                                           final String secretKey) {
        // 记录解密错误的字段名称
        String errorName = "";
        // 存放是否解密失败结果,作用是只要有字段解密报错,直接就停止解析
        boolean decryptJsonFlag = false;
        // 入参解密类型：des,sm4,rsa,sm2
        String paramDecryptType = applierEncryptConfig.getParamDecryptType();
        // 查找配置的部分解密字段结构体
        ApplierEncryptConfigPostJsonVo paramBodyConfig =
                GsonUtils.getInstance().fromJson(applierServerEncryptConfig.getParamBodyConfig(),
                        ApplierEncryptConfigPostJsonVo.class);
        // 原始待解密内容
        LOG.debug("paramBody为:{}", paramBody);
        JSONObject paramBodyOrignBody = JSON.parseObject(paramBody);
        List<ApplierEncryptConfigPostJsonVo> childList = paramBodyConfig.getChildList();
        for (ApplierEncryptConfigPostJsonVo info : childList) {
            // 待解密的原始内容
            if (LOG.isDebugEnabled()) {
                LOG.debug("参数配置内容为:{}", GsonUtils.getGson().toJson(info));
            }
            String beforeParam = paramBodyOrignBody.getString(info.getName());
            // 解密后的内容
            String paramQueryContent = EncryptUtils.decryptContentByEncryptType(paramDecryptType, beforeParam,
                    secretKey);
            // 解密失败,直接停止
            if (StringUtils.isBlank(paramQueryContent)) {
                decryptJsonFlag = true;
                errorName = info.getName();
                break;
            }
            // 将解密后的内容重新放进去
            paramBodyOrignBody.put(info.getName(), paramQueryContent);
        }
        // 解密失败直接返回空,等着抛出异常
        if (decryptJsonFlag) {
            return EncryptConstant.ERROR_TYPE + errorName;
        }
        return paramBodyOrignBody.toJSONString();
    }

    /**解密公共参数.
     * @param applierEncryptConfig       应用方密钥基本信息
     * @param applierServerEncryptConfig 应用方密钥基本信息(接口字段配置)
     * @param paramQueryOrigin           原始待解密内容
     * @param queryType                  get类型或者是header类型
     * @param secretKey                  密钥
     * @since : 2022/12/30 5:40
     */
    private static String decryptCommonParam(final ApplierEncryptConfig applierEncryptConfig,
                                             final ApplierServerEncryptConfig applierServerEncryptConfig,
                                             final String paramQueryOrigin, final String queryType, final String secretKey) {
        // 入参解密类型：des,sm4,rsa,sm2
        String paramDecryptType = applierEncryptConfig.getParamDecryptType();
        JSONObject paramQueryOriginBody = JSON.parseObject(paramQueryOrigin);
        String result = null;
        // get query请求参数解密
        if (EncryptConstant.QUERY_TYPE.equals(queryType)) {
            String paramQueryConfig = applierServerEncryptConfig.getParamQueryConfig();
            List<ApplierEncryptConfigCommonVo> queryConfigList = GsonUtils.getInstance().fromList(paramQueryConfig,
                    ApplierEncryptConfigCommonVo.class);
            result = buildDetailResult(queryConfigList, paramQueryOriginBody, paramDecryptType, secretKey);
        } else if (EncryptConstant.HEADER_TYPE.equals(queryType)) {
            // header 请求参数解密
            String paramHeaderConfig = applierServerEncryptConfig.getParamHeaderConfig();
            List<ApplierEncryptConfigCommonVo> headerConfigList = GsonUtils.getInstance().fromList(paramHeaderConfig,
                    ApplierEncryptConfigCommonVo.class);
            result = buildDetailResult(headerConfigList, paramQueryOriginBody, paramDecryptType, secretKey);
        }
        return result;
    }

    /**
     * 解析加密内容,并进行结果覆盖.
     *
     * @param queryConfigList     不同类型加密字段配置
     * @param paramQueryOrignBody 待解密的内容
     * @param paramDecryptType    解密方式 des,sm4,rsa,sm2
     * @param secretKey           密钥
     * @since : 2023/1/4 3:44 下午
     */
    private static String buildDetailResult(final List<ApplierEncryptConfigCommonVo> queryConfigList,
                                            final JSONObject paramQueryOrignBody, final String paramDecryptType,
                                            final String secretKey) {
        // 记录解密错误的字段名称
        String commonErrorName = "";
        // 存放是否解密失败结果,作用是只要有字段解密报错,直接就停止解析
        boolean decryptJsonFlag = false;
        for (ApplierEncryptConfigCommonVo info : queryConfigList) {
            // 如果是系统内置的参数,要跳过,不进行解密
            if (ObjectUtil.isNotEmpty(HeaderEnum.getDataScopeByCode(info.getName()))) {
                continue;
            }
            // 待解密的原始内容
            String beforeParam = paramQueryOrignBody.getString(info.getName());
            // 解密后的内容
            String paramQueryContent = EncryptUtils.decryptContentByEncryptType(paramDecryptType, beforeParam,
                    secretKey);
            // 解密失败,直接停止
            if (StringUtils.isBlank(paramQueryContent)) {
                decryptJsonFlag = true;
                commonErrorName = info.getName();
                break;
            }
            // 将解密后的内容重新放进去
            paramQueryOrignBody.put(info.getName(), paramQueryContent);
        }
        if (decryptJsonFlag) {
            return EncryptConstant.ERROR_TYPE + commonErrorName;
        }
        return paramQueryOrignBody.toJSONString();
    }

    /**
     * 应用方请求参数解密.
     * @param exchange 上下文信息
     * @param chain chain
     * @param selector selector
     * @param rule rule
     * @since : 2022/12/27
     */
    @Override
    protected Mono<Void> doExecute(final ServerWebExchange exchange, final ShenyuPluginChain chain,
                     final SelectorData selector,
                     final RuleData rule) {
        LOG.debug("开始处理请求参数解密插件逻辑");
        final ShenyuContext shenyuContext = exchange.getAttribute(Constants.CONTEXT);
        assert shenyuContext != null;
        String appKey = shenyuContext.getAppKey();
        ServerHttpRequest request = exchange.getRequest();
        String urlPath = request.getURI().getPath();
        if (StringUtils.isEmpty(appKey)) {
            LOG.debug("处理请求参数解密插件逻辑, appKey is null");
            return chain.execute(exchange);
        }
        return handleRedisTemplate(exchange, chain, appKey, urlPath);
    }

    private Mono<Void> handleRedisTemplate(final ServerWebExchange exchange, final ShenyuPluginChain chain,
                                           final String appKey, final String urlPath) {
        ReactiveRedisTemplate redisTemplate = Singleton.INST.get(ReactiveRedisTemplate.class,
                "CustomEncryptPluginReactiveRedisTemplate");
        if (ObjectUtil.isNull(redisTemplate)) {
            LOG.debug("处理请求参数解密插件逻辑, redisTemplate is null");
            return chain.execute(exchange);
        }
        String applierEncryptKey = APPLIER_ENCRYPT_CONFIG + appKey;
        Mono<Optional<List<Object>>> mono = redisTemplate.opsForValue().get(applierEncryptKey)
                .map(Optional::ofNullable)
                .switchIfEmpty(Mono.just(Optional.empty()));
        return mono.flatMap(config -> handleConfig(exchange, chain, appKey, urlPath, config));
    }

    private Mono<Void> handleConfig(final ServerWebExchange exchange, final ShenyuPluginChain chain,
                                    final String appKey, final String urlPath, final Optional<List<Object>> config) {
        if (!config.isPresent()) {
            LOG.debug("应用方: {} 未配置有效的密钥信息,不进行请求解密处理", appKey);
            return chain.execute(exchange);
        }
        String applierServerEncryptKey = APPLIER_SERVER_ENCRYPT_CONFIG + appKey + ":" + urlPath;
        ReactiveRedisTemplate redisTemplate = Singleton.INST.get(ReactiveRedisTemplate.class,
                "CustomEncryptPluginReactiveRedisTemplate");
        Mono<Optional<Object>> applierServerEncryptMono = redisTemplate.opsForValue().get(applierServerEncryptKey)
                .map(Optional::ofNullable)
                .switchIfEmpty(Mono.just(Optional.empty()));
        return applierServerEncryptMono.flatMap(serverConfig -> handleServerConfig(exchange, chain, appKey, urlPath,
                serverConfig, config));
    }

    private Mono<Void> handleServerConfig(final ServerWebExchange exchange, final ShenyuPluginChain chain,
                                          final String appKey, final String urlPath,
                                          final Optional<Object> serverConfig,
                                          final Optional<List<Object>> config) {
        if (!serverConfig.isPresent()) {
            LOG.debug("应用方: {} 对服务: {}未配置有效的密钥信息,不进行请求解密处理", appKey, urlPath);
            return chain.execute(exchange);
        }
        String serverConfigInfo = GsonUtils.getInstance().toJson(serverConfig.get());
        LOG.debug("应用方: {} 对服务: {}配置信息: {}", appKey, urlPath, serverConfigInfo);
        ApplierServerEncryptConfig applierServerEncryptConfig =
                GsonUtils.getInstance().fromJson(serverConfigInfo, ApplierServerEncryptConfig.class);
        if (applierServerEncryptConfig == null) {
            LOG.debug("应用方: {} 对服务: {}未配置有效的密钥信息,不进行请求解密处理", appKey, urlPath);
            return chain.execute(exchange);
        }
        if (applierServerEncryptConfig.getIsEncrypt() == null || applierServerEncryptConfig.getIsEncrypt() != null && applierServerEncryptConfig.getIsEncrypt() == 0) {
            LOG.debug("应用方: {} 对服务: {}未开启加解密配置,不进行请求解密处理", appKey, urlPath);
            return chain.execute(exchange);
        }
        if (applierServerEncryptConfig.getResponseIsEncrypt() == null || applierServerEncryptConfig.getRequestIsEncrypt() != null && applierServerEncryptConfig.getRequestIsEncrypt() == 0) {
            LOG.debug("应用方: {} 对服务: {}没有开启请求参数加密,不进行请求解密处理", appKey, urlPath);
            return chain.execute(exchange);
        }
        return handleEncryptConfig(exchange, chain, appKey, urlPath, config, applierServerEncryptConfig);
    }

    private Mono<Void> handleEncryptConfig(final ServerWebExchange exchange, final ShenyuPluginChain chain,
                                           final String appKey, final String urlPath,
                                           final Optional<List<Object>> config,
                                           final ApplierServerEncryptConfig applierServerEncryptConfig) {
        String configInfo = GsonUtils.getInstance().toJson(config.get());
        if (ObjectUtil.isEmpty(configInfo)) {
            LOG.debug("应用方: {} 对服务: {}没有配置请求参数加密,不进行请求解密处理", appKey, urlPath);
            return chain.execute(exchange);
        }
        ApplierEncryptConfig applierEncryptConfig = GsonUtils.getInstance().fromJson(configInfo,
                ApplierEncryptConfig.class);
        String paramDecryptType = applierEncryptConfig.getParamDecryptType();
        String secretKey = null;
        if (paramDecryptType.equals(EncryptEnum.DES.getCode()) || paramDecryptType.equals(EncryptEnum.SM4.getCode())) {
            secretKey = applierEncryptConfig.getDecryptSymmetricalKey();
        } else if (paramDecryptType.equals(EncryptEnum.RSA.getCode()) || paramDecryptType.equals(EncryptEnum.SM2.getCode())) {
            secretKey = applierEncryptConfig.getDecryptSecretKey();
        }
        if (StringUtils.isBlank(secretKey)) {
            Object error = ShenyuResultWrap.error(exchange,
                    EncryptAndDecryptEnum.APPLIER_REQUEST_SECRETKEY_EMPTY_ERROR.getCode(),
                    EncryptAndDecryptEnum.APPLIER_REQUEST_SECRETKEY_EMPTY_ERROR.getMsg(), null);
            return WebFluxResultUtils.result(exchange, error);
        }
        return handleRequest(exchange, chain, appKey, urlPath, applierEncryptConfig, applierServerEncryptConfig,
                secretKey);
    }

    private Mono<Void> handleRequest(final ServerWebExchange exchange, final ShenyuPluginChain chain,
                                     final String appKey, final String urlPath,
                                     final ApplierEncryptConfig applierEncryptConfig,
                                     final ApplierServerEncryptConfig applierServerEncryptConfig,
                                     final String secretKey) {
        final ServerRequest serverRequest = ServerRequest.create(exchange, MESSAGE_READERS);
        HttpHeaders headers = new HttpHeaders();
        headers.putAll(exchange.getRequest().getHeaders());
        headers.remove(HttpHeaders.CONTENT_LENGTH);

        if (!headers.isEmpty()) {
            String paramHeaderConfig = applierServerEncryptConfig.getParamHeaderConfig();
            if (StringUtils.isNotBlank(paramHeaderConfig)) {
                String headersString = resolveHeaderRequest(headers);
                String headerResult = decryptCommonParam(applierEncryptConfig, applierServerEncryptConfig,
                        headersString, EncryptConstant.HEADER_TYPE, secretKey);
                if (StringUtils.isNotBlank(headerResult)) {
                    String[] headerResultArray = headerResult.split("-");
                    String headerErrorInfo = headerResultArray[0];
                    if (StringUtils.isBlank(headerErrorInfo) || EncryptConstant.ERROR_SIMPLE_TYPE.equals(headerErrorInfo)) {
                        Object error = ShenyuResultWrap.error(exchange,
                                EncryptAndDecryptEnum.APPLIER_REQUEST_HEADER_PART_PARAM_DECRYPT_ERROR.getCode(),
                                headerResultArray[1] + EncryptConstant.ERROR_MESSAGE + EncryptAndDecryptEnum.APPLIER_REQUEST_HEADER_PART_PARAM_DECRYPT_ERROR.getMsg(), null);
                        return WebFluxResultUtils.result(exchange, error);
                    }
                    JSONObject jsonObject = JSONObject.parseObject(headerResult);
                    Map<String, Object> innerMap = jsonObject.getInnerMap();
                    for (Map.Entry<String, Object> entry : innerMap.entrySet()) {
                        String value = String.valueOf(entry.getValue());
                        headers.set(entry.getKey(), value);
                    }
                }
            }
        }
        return handleMediaType(exchange, chain, appKey, urlPath, applierEncryptConfig, applierServerEncryptConfig,
                secretKey, serverRequest, headers);
    }

    private Mono<Void> handleMediaType(final ServerWebExchange exchange, final ShenyuPluginChain chain,
                                       final String appKey, final String urlPath,
                                       final ApplierEncryptConfig applierEncryptConfig,
                                       final ApplierServerEncryptConfig applierServerEncryptConfig,
                                       final String secretKey,
                                       final ServerRequest serverRequest, final HttpHeaders headers) {
        MediaType mediaType = exchange.getRequest().getHeaders().getContentType();
        Mono<String> resultMono = Mono.empty();
        if (MediaType.APPLICATION_JSON.isCompatibleWith(mediaType)) {
            resultMono =
                    serverRequest.bodyToMono(String.class).switchIfEmpty(Mono.defer(() -> Mono.just(""))).flatMap(originalBody ->
                            analysisParamIfNeedDecrypt(originalBody, null, chain, exchange, applierEncryptConfig, applierServerEncryptConfig));
        }

        if (MediaType.APPLICATION_FORM_URLENCODED.isCompatibleWith(mediaType)) {
            resultMono =
                    Mono.just(HttpParamConverter.ofString(() -> exchange.getRequest().getURI().getQuery())).switchIfEmpty(Mono.defer(() -> Mono.just("")))
                            .flatMap(originalParam ->
                                    analysisParamIfNeedDecrypt(null, originalParam, chain, exchange, applierEncryptConfig, applierServerEncryptConfig));
        }
        BodyInserter<Mono<String>, ReactiveHttpOutputMessage> bodyInserter =
                BodyInserters.fromPublisher(resultMono, String.class);
        CachedBodyOutputMessage outputMessage = new CachedBodyOutputMessage(exchange, headers);

        return bodyInserter.insert(outputMessage, new BodyInserterContext()).then(Mono.defer(() -> {
            ServerHttpRequestDecorator decorator = new DecryptRequestDecorator(headers, exchange,
                    outputMessage);
            return chain.execute(exchange.mutate().request(decorator).build());
        })).onErrorResume((Function<Throwable, Mono<Void>>) throwable -> release(outputMessage, throwable));
    }

    /**
     * 解析过滤请求headers中的信息（将业务相关header+客户自定义header过滤出来）.
     *
     * @param headers 请求头
     * @return 过滤出的业务相关header+客户自定义header请求头中的信息
     * @since 2022/11/07
     */
    private String resolveHeaderRequest(final HttpHeaders headers) {
        LinkedMultiValueMap<String, String> headerMap = new LinkedMultiValueMap<>();
        // 遍历请求的header
        headers.forEach((itemKey, itemValue) -> {
            // 如果原生header中不包含该key，则放到新header头中
            if (ObjectUtils.isEmpty(HeaderEnum.getDataScopeByCode(itemKey))) {
                headerMap.put(itemKey, itemValue);
            }

            // 如果是在原生参数中的，但是是特殊标识的也要加到header头中
            if (HeaderEnum.AUTHORIZATION.getName().equals(itemKey)) {
                headerMap.put(itemKey, itemValue);
            }
        });
        Map<String, String> singleValueMap = headerMap.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey,
                        entry -> entry.getValue().iterator().next()));

        return JSON.toJSONString(singleValueMap);
    }

    /**
     * 请求参数需要解密。尽可能的抛出不同的异常,方便进行解密错误定位 如果解密正常,直接进行下一条链的执行.
     * @param exchange                   上下文信息
     * @param applierEncryptConfig       应用方基本密钥信息配置
     * @param applierServerEncryptConfig 应用方待解密字段信息配置
     * @since : 2023/1/28 10:40
     */
    private Mono analysisParamIfNeedDecrypt(final String originalBody, final String originalParam,
                                            final ShenyuPluginChain chain, final ServerWebExchange exchange,
                                            final ApplierEncryptConfig applierEncryptConfig,
                                            final ApplierServerEncryptConfig applierServerEncryptConfig) {
        String secretKey = getSecretKey(applierEncryptConfig);
        String method = exchange.getRequest().getMethod().name();
        Integer allParamEncrypt = applierServerEncryptConfig.getAllParamEncrypt();

        if ("POST".equalsIgnoreCase(method) || "GET".equalsIgnoreCase(method)) {
            return handlePostOrGetRequest(originalBody, originalParam, exchange, applierEncryptConfig,
                    applierServerEncryptConfig, secretKey, method, allParamEncrypt);
        }
        return Mono.just(originalBody);
    }

    private String getSecretKey(final ApplierEncryptConfig applierEncryptConfig) {
        String paramDecryptType = applierEncryptConfig.getParamDecryptType();
        String secretKey = null;
        if (paramDecryptType.equals(EncryptEnum.DES.getCode()) || paramDecryptType.equals(EncryptEnum.SM4.getCode())) {
            secretKey = applierEncryptConfig.getDecryptSymmetricalKey();
        } else if (paramDecryptType.equals(EncryptEnum.RSA.getCode()) || paramDecryptType.equals(EncryptEnum.SM2.getCode())) {
            secretKey = applierEncryptConfig.getDecryptSecretKey();
        }
        return secretKey;
    }

    private Mono handlePostOrGetRequest(final String originalBody, final String originalParam,
                                        final ServerWebExchange exchange,
                                        final ApplierEncryptConfig applierEncryptConfig,
                                        final ApplierServerEncryptConfig applierServerEncryptConfig,
                                        final String secretKey, final String method, final Integer allParamEncrypt) {
        String paramPostOrGetInfo = getParamPostOrGetInfo(originalBody, originalParam, exchange,
                applierEncryptConfig, secretKey, method, allParamEncrypt);

        if (paramPostOrGetInfo == null) {
            return Mono.empty();
        }

        String paramBodyOrQueryConfig = "POST".equalsIgnoreCase(method)
                ? applierServerEncryptConfig.getParamBodyConfig() : applierServerEncryptConfig.getParamQueryConfig();

        if (StringUtils.isBlank(paramBodyOrQueryConfig)) {
            return handleBlankParamConfig(exchange, paramPostOrGetInfo, method);
        } else {
            return handleDecryptResult(exchange, applierEncryptConfig, applierServerEncryptConfig,
                    paramPostOrGetInfo, secretKey, method);
        }
    }

    private String getParamPostOrGetInfo(final String originalBody, final String originalParam,
                                         final ServerWebExchange exchange,
                                         final ApplierEncryptConfig applierEncryptConfig,
                                         final String secretKey, final String method, final Integer allParamEncrypt) {
        String paramPostOrGetInfo = null;
        if (allParamEncrypt == 1) {
            paramPostOrGetInfo = EncryptUtils.decryptContentByEncryptType(applierEncryptConfig.getParamDecryptType(),
                    "POST".equalsIgnoreCase(method)
                            ? JSON.parseObject(originalBody).getString(EncryptConstant.ENC_PARAM_TYPE)
                            : JSON.parseObject(originalParam).getString(EncryptConstant.ENC_PARAM_TYPE), secretKey);
            if (StringUtils.isBlank(paramPostOrGetInfo)) {
                Object error = ShenyuResultWrap.error(exchange,
                        EncryptAndDecryptEnum.APPLIER_REQUEST_POST_ALL_PARAM_DECRYPT_ERROR.getCode(),
                        EncryptAndDecryptEnum.APPLIER_REQUEST_POST_ALL_PARAM_DECRYPT_ERROR.getMsg(), null);
                WebFluxResultUtils.result(exchange, error);
                return null;
            }
        } else {
            paramPostOrGetInfo = "POST".equalsIgnoreCase(method) ? originalBody : originalParam;
        }
        return paramPostOrGetInfo;
    }

    private Mono handleBlankParamConfig(final ServerWebExchange exchange, final String paramPostOrGetInfo,
                                        final String method) {
        if (StringUtils.isEmpty(paramPostOrGetInfo)) {
            Object error = ShenyuResultWrap.error(exchange,
                    EncryptAndDecryptEnum.APPLIER_RESPONSE_POST_PART_PARAM_DECRYPT_ERROR.getCode(),
                    EncryptAndDecryptEnum.APPLIER_RESPONSE_POST_PART_PARAM_DECRYPT_ERROR.getMsg(), null);
            return WebFluxResultUtils.result(exchange, error);
        }
        exchange.getAttributes().put("POST".equalsIgnoreCase(method) ? PARAM_BODY : PARAM_QUERY,
                paramPostOrGetInfo);
        return Mono.just(paramPostOrGetInfo);
    }

    private Mono handleDecryptResult(final ServerWebExchange exchange,
                                     final ApplierEncryptConfig applierEncryptConfig,
                                     final ApplierServerEncryptConfig applierServerEncryptConfig,
                                     final String paramPostOrGetInfo,
                                     final String secretKey, final String method) {
        String postOrGetDecryptResult = null;
        if ("POST".equalsIgnoreCase(method)) {
            postOrGetDecryptResult = decryptJsonParam(applierEncryptConfig, applierServerEncryptConfig,
                    paramPostOrGetInfo, secretKey);
        } else {
            if (ObjectUtil.isEmpty(paramPostOrGetInfo)) {
                Object error = ShenyuResultWrap.error(exchange,
                        EncryptAndDecryptEnum.APPLIER_CHECK_PARAM_EXIST.getCode(),
                        EncryptAndDecryptEnum.APPLIER_CHECK_PARAM_EXIST.getMsg(), null);
                return WebFluxResultUtils.result(exchange, error);
            }
            postOrGetDecryptResult = decryptCommonParam(applierEncryptConfig, applierServerEncryptConfig,
                    paramPostOrGetInfo, EncryptConstant.QUERY_TYPE, secretKey);
        }
        return processDecryptResult(exchange, postOrGetDecryptResult, method);
    }

    private Mono processDecryptResult(final ServerWebExchange exchange, final String postOrGetDecryptResult,
                                      final String method) {
        if (StringUtils.isNotBlank(postOrGetDecryptResult)) {
            String[] postOrGetDecryptResultArray = postOrGetDecryptResult.split("-");
            String errorInfo = postOrGetDecryptResultArray[0];
            if (StringUtils.isBlank(errorInfo) || "errorInfo".equals(errorInfo)) {
                Object error = null;
                if ("POST".equalsIgnoreCase(method)) {
                    error = ShenyuResultWrap.error(exchange,
                            EncryptAndDecryptEnum.APPLIER_REQUEST_POST_PART_PARAM_DECRYPT_ERROR.getCode(),
                            postOrGetDecryptResultArray[1] + EncryptConstant.ERROR_MESSAGE + EncryptAndDecryptEnum.APPLIER_REQUEST_POST_PART_PARAM_DECRYPT_ERROR.getMsg(), null);
                } else {
                    error = ShenyuResultWrap.error(exchange,
                            EncryptAndDecryptEnum.APPLIER_REQUEST_GET_PART_PARAM_DECRYPT_ERROR.getCode(),
                            postOrGetDecryptResultArray[1] + EncryptConstant.ERROR_MESSAGE + EncryptAndDecryptEnum.APPLIER_REQUEST_GET_PART_PARAM_DECRYPT_ERROR.getMsg(), null);
                }
                return WebFluxResultUtils.result(exchange, error);
            }
        }
        return Mono.just(postOrGetDecryptResult);
    }

    @Override
    public int getOrder() {
        return PluginEnum.CUSTOM_ENCRYPT.getCode();
    }

    @Override
    public String named() {
        return PluginEnum.CUSTOM_ENCRYPT.getName();
    }

    static class DecryptRequestDecorator extends ServerHttpRequestDecorator {

        private final HttpHeaders headers;

        private final CachedBodyOutputMessage cachedBodyOutputMessage;

        DecryptRequestDecorator(final HttpHeaders headers, final ServerWebExchange exchange,
                                       final CachedBodyOutputMessage cachedBodyOutputMessage) {
            super(exchange.getRequest());
            this.headers = headers;
            this.cachedBodyOutputMessage = cachedBodyOutputMessage;
        }

        @Override
        @reactor.util.annotation.NonNull
        public Flux<DataBuffer> getBody() {
            return cachedBodyOutputMessage.getBody();
        }

        @Override
        @reactor.util.annotation.NonNull
        public HttpHeaders getHeaders() {
            return ResponseUtils.chunkedHeader(headers);
        }
    }
}
