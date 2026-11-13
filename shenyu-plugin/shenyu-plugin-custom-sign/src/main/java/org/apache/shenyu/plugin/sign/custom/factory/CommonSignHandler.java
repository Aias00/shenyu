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

package org.apache.shenyu.plugin.sign.custom.factory;

import org.apache.commons.collections4.CollectionUtils;
import org.apache.shenyu.common.utils.GsonUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.DigestUtils;
import org.springframework.util.MultiValueMap;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Component
public class CommonSignHandler implements SignHandler, InitializingBean {

    private static final Logger LOG = LoggerFactory.getLogger(CommonSignHandler.class);

    /**
     * Verify the frontend signature first, then fall back to the legacy signature containing query parameters.
     */
    @Override
    public boolean handle(final ServerHttpRequest request, final Map<String, Object> signInfo) {
        try {
            String clientId = getHeaderIgnoreCase(request.getHeaders(), "clientId");
            String legacyClientId = signInfo.get("appKey").toString();
            String clientSecret = signInfo.get("appSecret").toString();
            String inputSign = getHeaderIgnoreCase(request.getHeaders(), "sign");
            String frontendSign = buildFrontendSignature(request, clientId, clientSecret);
            if (frontendSign.equals(inputSign)) {
                LOG.debug("sign verified with frontend-compatible mode, clientId: {}", clientId);
                return true;
            }
            String legacySign = buildLegacySignature(request, legacyClientId, clientSecret);
            boolean verified = legacySign.equals(inputSign);
            if (verified) {
                LOG.debug("sign verified with legacy-query mode, clientId: {}", clientId);
                return true;
            }
            LOG.error("sign verification failed, path: {}, requestClientId: {}, redisClientId: {}, "
                            + "clientIdExactMatch: {}, clientIdIgnoreCaseMatch: {}, timestamp: {}, "
                            + "queryParameterNames: {}, clientSecretLength: {}, inputSignLength: {}, "
                            + "inputSignFingerprint: {}, frontendSignFingerprint: {}, legacySignFingerprint: {}",
                    request.getURI().getRawPath(), clientId, legacyClientId, legacyClientId.equals(clientId),
                    legacyClientId.equalsIgnoreCase(clientId), getHeaderIgnoreCase(request.getHeaders(), "timestamp"),
                    request.getQueryParams().keySet(), clientSecret.length(), inputSign.length(), signFingerprint(inputSign),
                    signFingerprint(frontendSign), signFingerprint(legacySign));
            return verified;
        } catch (Exception e) {
            LOG.error("check sign error", e);
            return false;
        }
    }

    @Override
    public void afterPropertiesSet() throws Exception {
        HandlerFactory.register("common", this);
    }

    /**
     * Build the frontend-compatible signature without query parameters.
     *
     * @param request request
     * @param clientId clientId from the request header
     * @param clientSecret clientSecret
     * @return sign
     */
    private String buildFrontendSignature(final ServerHttpRequest request, final String clientId, final String clientSecret) {
        String timestamp = getHeaderIgnoreCase(request.getHeaders(), "timestamp");
        String signContent = "clientId=" + clientId + "&timestamp=" + timestamp + "&clientSecret=" + clientSecret;
        return DigestUtils.md5DigestAsHex(signContent.getBytes(StandardCharsets.UTF_8)).toUpperCase();
    }

    /**
     * Build the legacy signature containing sorted query parameters.
     *
     * @param request request
     * @param clientId clientId from Redis
     * @param clientSecret clientSecret
     * @return sign
     */
    private String buildLegacySignature(final ServerHttpRequest request, final String clientId, final String clientSecret) {
        SortedMap<String, Object> param = new TreeMap<>();
        // 获取header头上的参数
        param.put("clientId", clientId);
        param.put("timestamp", getHeaderIgnoreCase(request.getHeaders(), "timestamp"));
        // 获取URL上的参数
        Map<String, String> urlParams = getQueryParams(request);
        if (CollectionUtils.isNotEmpty(urlParams.entrySet())) {
            param.putAll(urlParams);
        }
        // get请求不需要拿body参数
//        if (!HttpMethod.GET.equals(request.getMethod())) {
////            Map<String, String> requestBodyParam = getRequestBodyParam(request);
//            StringBuilder sb = new StringBuilder();
//            request.getBody().subscribe(buffer -> {
//                byte[] bytes = new byte[buffer.readableByteCount()];
//                buffer.read(bytes);
//                DataBufferUtils.release(buffer);
//                String bodyString = new String(bytes, StandardCharsets.UTF_8);
//                sb.append(bodyString);
//            });
//            LOG.debug("request body:{}", sb);
//            //转化成json对象，使用 Object 类型以支持各种值类型（String、Number、List、Map 等）
//            Map<String, Object> requestBodyParam = GsonUtils.getInstance().fromJson(sb.toString(), Map.class);
//            // 将URL的参数和body参数进行合并
//            if (requestBodyParam != null) {
//                param.putAll(requestBodyParam);
//            }
//        }
        String signContent = param.entrySet().stream().map(entry -> {
            Object value = entry.getValue();
            String valueStr;
            // 处理 Map 类型，转换为 JSON 字符串
            // 需要规范化数字类型，确保整数保持为整数格式（1.0 -> 1）
            if (value instanceof Map) {
                Object normalizedValue = normalizeNumbers(value);
                valueStr = GsonUtils.getInstance().toJson(normalizedValue);
            } 
            // 处理 List/Collection 类型，转换为 JSON 字符串
            // 需要规范化数字类型，确保整数保持为整数格式（1.0 -> 1）
            else if (value instanceof java.util.Collection) {
                Object normalizedValue = normalizeNumbers(value);
                valueStr = GsonUtils.getInstance().toJson(normalizedValue);
            }
            // 处理 String 类型，直接使用
            else if (value instanceof String) {
                valueStr = (String) value;
            }
            // 处理其他类型（Number、Boolean 等），转换为字符串
            else {
                valueStr = String.valueOf(value);
            }

            return String.join("=", entry.getKey(), valueStr);
        }).collect(Collectors.joining("&")).trim();
        if (LOG.isDebugEnabled()) {
            LOG.debug("build legacy signature, clientId: {}, timestamp: {}, sortedParameterNames: {}, "
                            + "queryParameterNames: {}, signContentLength: {}, signContentFingerprint: {}, "
                            + "clientSecretLength: {}",
                    clientId, getHeaderIgnoreCase(request.getHeaders(), "timestamp"), param.keySet(),
                    request.getQueryParams().keySet(), signContent.length(), signFingerprint(signContent),
                    clientSecret.length());
        }
        String signContentWithSecret = signContent.concat("&" + "clientSecret" + "=" + clientSecret);
        return DigestUtils.md5DigestAsHex(signContentWithSecret.getBytes(StandardCharsets.UTF_8)).toUpperCase();
    }

    private String signFingerprint(final String sign) {
        String fingerprint = DigestUtils.md5DigestAsHex(sign.getBytes(StandardCharsets.UTF_8)).toUpperCase();
        return fingerprint.substring(0, 12);
    }


    /**
     * 将URL的参数和body参数合并.
     *
     * @param request 请求
     * @return 排序好的map
     * @throws IOException io异常
     */
    public static SortedMap<String, String> getParams(final ServerHttpRequest request) throws IOException {
        SortedMap<String, String> result = new TreeMap<>();
        // 获取header头上的参数
        result.put("appKey", getHeaderIgnoreCase(request.getHeaders(), "appKey"));
        result.put("timestamp", getHeaderIgnoreCase(request.getHeaders(), "timestamp"));
        // 获取URL上的参数
        Map<String, String> urlParams = getQueryParams(request);
        if (CollectionUtils.isNotEmpty(urlParams.entrySet())) {
            result.putAll(urlParams);
        }
        // get请求不需要拿body参数
        if (!HttpMethod.GET.equals(request.getMethod())) {
            Map<String, String> requestBodyParam = getRequestBodyParam(request);
            // 将URL的参数和body参数进行合并
            if (requestBodyParam != null) {
                result.putAll(requestBodyParam);
            }
        }
        return result;
    }

    /**
     * 获取 Body 参数.
     *
     * @param request 请求request
     * @return 参数map
     */
    public static Map<String, String> getRequestBodyParam(final ServerHttpRequest request) {
        StringBuilder sb = new StringBuilder();
//
        request.getBody().subscribe(buffer -> {
            byte[] bytes = new byte[buffer.readableByteCount()];
            buffer.read(bytes);
            DataBufferUtils.release(buffer);
            String bodyString = new String(bytes, StandardCharsets.UTF_8);
            sb.append(bodyString);
        });
        LOG.debug("request body:{}", sb);
        //转化成json对象
        return GsonUtils.getInstance().fromJson(sb.toString(), Map.class);

    }

    /**
     * 获取get请求参数.
     *
     * @param request request 对象
     * @return 参数map
     */
    private static Map<String, String> getQueryParams(final ServerHttpRequest request) {
        MultiValueMap<String, String> params = request.getQueryParams();
        return params.toSingleValueMap();
    }

    /**
     * 规范化数字类型，确保整数保持为整数格式（1.0 -> 1）
     * 递归处理集合和 Map 中的数字
     *
     * @param value 需要规范化的值
     * @return 规范化后的值
     */
    private Object normalizeNumbers(Object value) {
        if (value == null) {
            return null;
        }
        
        // 处理集合类型
        if (value instanceof Collection) {
            Collection<?> collection = (Collection<?>) value;
            List<Object> normalizedList = new ArrayList<>();
            for (Object item : collection) {
                normalizedList.add(normalizeNumbers(item));
            }
            return normalizedList;
        }
        
        // 处理 Map 类型
        if (value instanceof Map) {
            Map<?, ?> map = (Map<?, ?>) value;
            Map<Object, Object> normalizedMap = new java.util.LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                normalizedMap.put(entry.getKey(), normalizeNumbers(entry.getValue()));
            }
            return normalizedMap;
        }
        
        // 处理数字类型：将 Double 类型的整数值转换为 Integer
        if (value instanceof Double) {
            Double doubleValue = (Double) value;
            // 检查是否为整数值（没有小数部分）
            if (doubleValue == doubleValue.intValue()) {
                return doubleValue.intValue();
            }
        }
        
        // 其他类型直接返回
        return value;
    }
    
    /**
     * 忽略大小写获取请求头值
     *
     * @param headers HttpHeaders对象
     * @param headerName 请求头名称
     * @return 请求头值，如果不存在则返回null
     */
    private static String getHeaderIgnoreCase(final HttpHeaders headers, final String headerName) {
        return headers.entrySet().stream()
                .filter(entry -> entry.getKey().equalsIgnoreCase(headerName))
                .findFirst()
                .map(entry -> entry.getValue().isEmpty() ? null : entry.getValue().get(0))
                .orElse(null);
    }

}
