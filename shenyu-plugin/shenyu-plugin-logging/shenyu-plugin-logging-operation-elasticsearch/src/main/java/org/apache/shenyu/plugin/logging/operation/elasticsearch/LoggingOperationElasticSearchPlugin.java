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

package org.apache.shenyu.plugin.logging.operation.elasticsearch;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.commons.lang3.StringUtils;
import org.apache.shenyu.common.dto.RuleData;
import org.apache.shenyu.common.dto.SelectorData;
import org.apache.shenyu.common.enums.PluginEnum;
import org.apache.shenyu.common.utils.JsonUtils;
import org.apache.shenyu.common.utils.Singleton;
import org.apache.shenyu.plugin.api.ShenyuPluginChain;
import org.apache.shenyu.plugin.base.utils.HostAddressUtils;
import org.apache.shenyu.plugin.base.utils.PathMatchUtils;
import org.apache.shenyu.plugin.logging.common.AbstractLoggingPlugin;
import org.apache.shenyu.plugin.logging.common.body.LoggingServerHttpRequest;
import org.apache.shenyu.plugin.logging.common.collector.LogCollector;
import org.apache.shenyu.plugin.logging.common.constant.GenericLoggingConstant;
import org.apache.shenyu.plugin.logging.common.utils.LogCollectUtils;
import org.apache.shenyu.plugin.logging.operation.elasticsearch.collector.OperationElasticSearchLogCollector;
import org.apache.shenyu.plugin.logging.operation.elasticsearch.collector.OperationEsServerHttpResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Integrated elasticsearch collect log.
 */
public class LoggingOperationElasticSearchPlugin extends AbstractLoggingPlugin<OperationLog> {
    
    private static final Logger LOG = LoggerFactory.getLogger(LoggingOperationElasticSearchPlugin.class);
    
    @Override
    protected LogCollector<OperationLog> logCollector() {
        return OperationElasticSearchLogCollector.getInstance();
    }
    
    /**
     * pluginEnum.
     *
     * @return plugin
     */
    @Override
    public PluginEnum pluginEnum() {
        return PluginEnum.LOGGING_OPERATION_ELASTIC_SEARCH;
    }
    
    /**
     * log collect extension.
     * base on ShenyuRequestLog to extend log
     *
     * @param exchange exchange
     * @param selector selector
     * @param rule rule
     * @return base ShenyuRequestLog
     */
    @Override
    protected OperationLog doLogExecute(final ServerWebExchange exchange, final SelectorData selector, final RuleData rule) {
        return new OperationLog();
    }
    
    private String resolveClientIp(final ServerWebExchange exchange) {
        ServerHttpRequest request = exchange.getRequest();
        String xRealIp = request.getHeaders().getFirst("X-Real-IP");
        if (StringUtils.isNotBlank(xRealIp)) {
            return xRealIp;
        }
        String xForwardedFor = request.getHeaders().getFirst("X-Forwarded-For");
        if (StringUtils.isNotBlank(xForwardedFor)) {
            return xForwardedFor.split(",")[0].trim();
        }
        return HostAddressUtils.acquireIp(exchange);
    }

    @Override
    public Mono<Void> doExecute(final ServerWebExchange exchange, final ShenyuPluginChain chain, final SelectorData selector, final RuleData rule) {
        LOG.info("operation es plugin execute");
        ServerHttpRequest request = exchange.getRequest();
        // Get the current request method and URI
        String requestMethod = request.getMethod().name();
        String requestUri = request.getURI().getRawPath();
        String userId = request.getHeaders().getFirst("userId");
        String userName = StringUtils.defaultIfBlank(request.getHeaders().getFirst("userName"), "游客");
        String deptId = request.getHeaders().getFirst("deptId");
        String tenantId = request.getHeaders().getFirst("tenantId");
        LOG.debug("request method: {}, request uri: {}", requestMethod, requestUri);
        // Get Redis template
        ReactiveRedisTemplate reactiveRedisTemplate = Singleton.INST.get(ReactiveRedisTemplate.class, "OperationEsRedis");
        if (reactiveRedisTemplate == null) {
            LOG.warn("OperationEsRedis ReactiveRedisTemplate未初始化，跳过操作日志记录，请求继续往后流转");
            return chain.execute(exchange);
        }
        // Get the Redis key
        // TODO optimize the Redis key management
        return reactiveRedisTemplate.opsForValue().get("EXPOS:LOG-CENTER:SYS-FUNCTION-CONFIG").flatMap(value -> {
            if (Objects.isNull(value)) {
                // Redis key does not exist, return empty Mono
                LOG.debug("Redis value does not exist, skipping logging");
                return chain.execute(exchange);
            }
            // Convert Redis value to List<Map>
            ObjectMapper objectMapper = new ObjectMapper();
            List<Map<String, Object>> functionList;
            try {
                functionList = objectMapper.readValue(value.toString(), new TypeReference<>() {
                });
            } catch (JsonProcessingException e) {
                LOG.error("Failed to parse Redis value to List<Map>", e);
                return chain.execute(exchange);
            }
            
            // Check if any map contains matching method and URI
            Map<String, Object> matchedConfig = functionList.stream().filter(map -> {
                String configMethod = String.valueOf(map.get("method"));
                String configUri = String.valueOf(map.get("uri"));
                return requestMethod.equalsIgnoreCase(configMethod) && PathMatchUtils.match(configUri, requestUri);
            }).findFirst().orElse(null);
            
            if (matchedConfig == null) {
                LOG.error("Method {} and URI {} not configured for logging, skipping", requestMethod, requestUri);
                return chain.execute(exchange);
            }
            
            // Redis key exists, continue with logging logic
            OperationLog requestInfo = new OperationLog();
            requestInfo.setRequestUri(request.getURI().toString());
            requestInfo.setMethod(request.getMethod().name());
            requestInfo.setRequestMethod(request.getMethod().name());
            requestInfo.setRequestHeader(LogCollectUtils.getHeaders(request.getHeaders()));
            requestInfo.setQueryParams(request.getURI().getQuery());
            requestInfo.setClientIp(resolveClientIp(exchange));
            requestInfo.setUserAgent(request.getHeaders().getFirst(GenericLoggingConstant.USER_AGENT));
            requestInfo.setHost(request.getHeaders().getFirst(GenericLoggingConstant.HOST));
            requestInfo.setPath(request.getURI().getRawPath());
            requestInfo.setSelectorId(selector.getId());
            requestInfo.setRuleId(rule.getId());
            requestInfo.setNamespaceId(rule.getNamespaceId());
            
            requestInfo.setModuleCode(String.valueOf(matchedConfig.get("moduleCode")));
            requestInfo.setModuleName(String.valueOf(matchedConfig.get("moduleName")));
            requestInfo.setTitle(String.valueOf(matchedConfig.get("title")));
            requestInfo.setOpType(String.valueOf(matchedConfig.get("opType")));
            requestInfo.setOpContent(String.valueOf(matchedConfig.get("opContent")));
            requestInfo.setUri(String.valueOf(matchedConfig.get("uri")));
            requestInfo.setMenuCode(String.valueOf(matchedConfig.get("menuCode")));
            requestInfo.setUserId(userId);
            requestInfo.setDeptId(deptId);
            requestInfo.setTenantId(tenantId);
            requestInfo.setUserName(userName);
            LoggingServerHttpRequest<OperationLog> loggingServerHttpRequest = new LoggingServerHttpRequest<>(request, requestInfo);
            OperationEsServerHttpResponse<OperationLog> loggingServerHttpResponse = new OperationEsServerHttpResponse<>(exchange.getResponse(), requestInfo, this.logCollector());
            ServerWebExchange webExchange = exchange.mutate().request(loggingServerHttpRequest).response(loggingServerHttpResponse).build();
            loggingServerHttpResponse.setExchange(webExchange);
            try {
                return chain.execute(webExchange).doOnError(loggingServerHttpResponse::logError);
            } catch (Exception e) {
                loggingServerHttpResponse.logError(e);
                return Mono.error(e);
            }
        }).switchIfEmpty(Mono.defer(() -> {
            LOG.debug("Redis key EXPOS:LOG-CENTER:SYS-FUNCTION-CONFIG not found, skipping logging");
            return chain.execute(exchange);
        }));
    }
}
