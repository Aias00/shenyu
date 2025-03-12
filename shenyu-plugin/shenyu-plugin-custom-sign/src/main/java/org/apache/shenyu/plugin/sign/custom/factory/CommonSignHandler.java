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
import org.apache.shenyu.plugin.sign.custom.AppInfoDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpMethod;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.DigestUtils;
import org.springframework.util.MultiValueMap;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Component
public class CommonSignHandler implements SignHandler, InitializingBean {

    private static final Logger LOG = LoggerFactory.getLogger(CommonSignHandler.class);

    /**
     * 1. 对除签名外的所有请求参数按key做升序排列，value无需编码。（假设当前时间戳是1251234334，有三个参数，c=1,b=2,a=3,加上时间戳之后，
     * 按key排序为：a=3,b=2,c=1,timestamp=1251234334）
     * 2. 把参数名和参数值连接成字符串并排序，得到拼装字符：a3b2c1timestamp1251234334
     * 3. 用申请的appSecret连接到拼装字符串的头部和尾部，然后进行32位MD5加密，最后得到的MD5加密摘要转化为大写。
     */
    @Override
    public boolean handle(final ServerHttpRequest request, final AppInfoDTO signInfo) {
        // 获取全部参数(包括URL和body上的)
//        SortedMap<String, String> requestParams;
        try {
            String appSecret = signInfo.getAppSecret();
//            requestParams = getParams(request);
            String built = buildSignature(request, appSecret);
            String in = request.getHeaders().getFirst("sign");
            LOG.info("生成的签名信息:{}, 传入的签名信息:{}", built, in);
            return built.equals(in);
        } catch (Exception e) {
            LOG.info("check sign error", e);
            return false;
        }
    }

    @Override
    public void afterPropertiesSet() throws Exception {
        HandlerFactory.register("common", this);
    }

    /**
     * 构建sign.
     *
     * @param request   request
     * @param appSecret appSecret
     * @return sign
     */
    private String buildSignature(final ServerHttpRequest request, final String appSecret) {
        SortedMap<String, String> param = new TreeMap<>();
        // 获取header头上的参数
        param.put("appKey", request.getHeaders().getFirst("appKey"));
        param.put("timestamp", request.getHeaders().getFirst("timestamp"));
        // 获取URL上的参数
        Map<String, String> urlParams = getQueryParams(request);
        if (CollectionUtils.isNotEmpty(urlParams.entrySet())) {
            param.putAll(urlParams);
        }
        // get请求不需要拿body参数
        if (!HttpMethod.GET.equals(request.getMethod())) {
//            Map<String, String> requestBodyParam = getRequestBodyParam(request);
            StringBuilder sb = new StringBuilder();
            request.getBody().subscribe(buffer -> {
                byte[] bytes = new byte[buffer.readableByteCount()];
                buffer.read(bytes);
                DataBufferUtils.release(buffer);
                String bodyString = new String(bytes, StandardCharsets.UTF_8);
                sb.append(bodyString);
            });
            LOG.debug("request body:{}", sb);
            //转化成json对象
            Map<String, String> requestBodyParam = GsonUtils.getInstance().fromJson(sb.toString(), Map.class);
            // 将URL的参数和body参数进行合并
            if (requestBodyParam != null) {
                param.putAll(requestBodyParam);
            }
        }
        String trim = param.entrySet().stream().map(entry -> {
            Object value = entry.getValue();
            String valueStr;
            if (value instanceof Map) {
                valueStr = GsonUtils.getInstance().toJson(value);
            } else {
                valueStr = (String) value;
            }

            return String.join("=", entry.getKey(), valueStr);
        }).collect(Collectors.joining("&")).trim().concat("&" + "appSecret" + "=" + appSecret);
        LOG.info("trim for sign:{}", trim);
        return DigestUtils.md5DigestAsHex(trim.getBytes()).toUpperCase();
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
        result.put("appKey", request.getHeaders().getFirst("appKey"));
        result.put("timestamp", request.getHeaders().getFirst("timestamp"));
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


}
