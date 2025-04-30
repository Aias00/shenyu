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
import com.google.common.collect.Sets;
import org.apache.commons.lang3.StringUtils;
import org.apache.shenyu.common.dto.RuleData;
import org.apache.shenyu.common.dto.SelectorData;
import org.apache.shenyu.common.enums.PluginEnum;
import org.apache.shenyu.common.utils.Singleton;
import org.apache.shenyu.plugin.api.ShenyuPluginChain;
import org.apache.shenyu.plugin.base.utils.CacheKeyUtils;
import org.apache.shenyu.plugin.base.utils.HostAddressUtils;
import org.apache.shenyu.plugin.base.utils.PathMatchUtils;
import org.apache.shenyu.plugin.logging.common.AbstractLoggingPlugin;
import org.apache.shenyu.plugin.logging.common.body.LoggingServerHttpRequest;
import org.apache.shenyu.plugin.logging.common.collector.LogCollector;
import org.apache.shenyu.plugin.logging.common.constant.GenericLoggingConstant;
import org.apache.shenyu.plugin.logging.common.entity.CommonLoggingRuleHandle;
import org.apache.shenyu.plugin.logging.common.handler.AbstractLogPluginDataHandler;
import org.apache.shenyu.plugin.logging.common.utils.LogCollectConfigUtils;
import org.apache.shenyu.plugin.logging.common.utils.LogCollectUtils;
import org.apache.shenyu.plugin.logging.desensitize.api.enums.DataDesensitizeEnum;
import org.apache.shenyu.plugin.logging.operation.elasticsearch.collector.OperationEsServerHttpResponse;
import org.apache.shenyu.plugin.logging.operation.elasticsearch.collector.OperationKafkaLogCollector;
import org.apache.shenyu.plugin.logging.operation.elasticsearch.collector.OperationKafkaServerHttpResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.util.Assert;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Integrated kafka collect log.
 */
public class LoggingOperationKafkaPlugin extends AbstractLoggingPlugin<ShenyuKafkaRequestLog> {
    
    private static final Logger LOG = LoggerFactory.getLogger(LoggingOperationKafkaPlugin.class);

    @Override
    protected LogCollector<ShenyuKafkaRequestLog> logCollector() {
        return OperationKafkaLogCollector.getInstance();
    }

    /**
     * pluginEnum.
     *
     * @return plugin
     */
    @Override
    public PluginEnum pluginEnum() {
        return PluginEnum.LOGGING_KAFKA_OPERATION;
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
    protected ShenyuKafkaRequestLog doLogExecute(final ServerWebExchange exchange, final SelectorData selector, final RuleData rule) {
        ShenyuKafkaRequestLog requestLog = new ShenyuKafkaRequestLog();
        requestLog.setIP_ADDRESS(exchange.getRequest().getRemoteAddress().getAddress().getHostAddress());
        requestLog.setOPERATIONS_DATE(LocalDateTime.now().toString());
        
        return requestLog;
    }
    
    
    @Override
    public Mono<Void> doExecute(final ServerWebExchange exchange, final ShenyuPluginChain chain,
                                final SelectorData selector, final RuleData rule) {
        
        ServerHttpRequest request = exchange.getRequest();
        // Get Redis template
        ReactiveRedisTemplate reactiveRedisTemplate = Singleton.INST.get(ReactiveRedisTemplate.class, "OperationKafkaRedis");
        Assert.notNull(reactiveRedisTemplate, "reactiveRedisTemplate is null");
        // Get the Redis key
        return reactiveRedisTemplate.opsForValue().get("EXPOS:LOG-CENTER:SYS-FUNCTION-CONFIG").flatMap(value -> {
            if (Objects.isNull(value)) {
                // Redis key does not exist, return empty Mono
                LOG.info("Redis value does not exist, skipping logging");
                return chain.execute(exchange);
            }
            CommonLoggingRuleHandle commonLoggingRuleHandle = AbstractLogPluginDataHandler.CACHED_HANDLE.get().obtainHandle(CacheKeyUtils.INST.getKey(rule));
            boolean desensitized = Boolean.FALSE;
            Set<String> keywordSets = Sets.newHashSet();
            String dataDesensitizeAlg = DataDesensitizeEnum.MD5_ENCRYPT.getDataDesensitizeAlg();
            if (Objects.nonNull(commonLoggingRuleHandle)) {
                String keywords = commonLoggingRuleHandle.getKeyword();
                desensitized = StringUtils.isNotBlank(keywords) && commonLoggingRuleHandle.getMaskStatus();
                if (desensitized) {
                    Collections.addAll(keywordSets, keywords.split(";"));
                    dataDesensitizeAlg = Optional.ofNullable(commonLoggingRuleHandle.getMaskType()).orElse(DataDesensitizeEnum.MD5_ENCRYPT.getDataDesensitizeAlg());
                    LOG.info("current plugin:{}, keyword:{}, dataDesensitizeAlg:{}", pluginEnum().getName(), keywords, dataDesensitizeAlg);
                }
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
            
            String requestMethod = request.getMethod().name();
            String requestUri = request.getURI().getRawPath();
            // Check if any map contains matching method and URI
            Map<String, Object> matchedConfig = functionList.stream().filter(map -> {
                String configMethod = String.valueOf(map.get("method"));
                String configUri = String.valueOf(map.get("url"));
                return requestMethod.equalsIgnoreCase(configMethod) && PathMatchUtils.match(configUri, requestUri);
            }).findFirst().orElse(null);
            
            if (matchedConfig == null) {
                LOG.info("Method {} and URI {} not configured for logging, skipping", requestMethod, requestUri);
                return chain.execute(exchange);
            }
            
            // Redis key exists, continue with logging logic
            ShenyuKafkaRequestLog requestInfo = new ShenyuKafkaRequestLog();
            requestInfo.setRequestUri(request.getURI().toString());
            requestInfo.setMethod(request.getMethod().name());
            requestInfo.setRequestMethod(request.getMethod().name());
            requestInfo.setRequestHeader(LogCollectUtils.getHeaders(request.getHeaders()));
            requestInfo.setQueryParams(request.getURI().getQuery());
            requestInfo.setClientIp(HostAddressUtils.acquireIp(exchange));
            requestInfo.setUserAgent(request.getHeaders().getFirst(GenericLoggingConstant.USER_AGENT));
            requestInfo.setHost(request.getHeaders().getFirst(GenericLoggingConstant.HOST));
            requestInfo.setPath(request.getURI().getRawPath());
            requestInfo.setSelectorId(selector.getId());
            requestInfo.setRuleId(rule.getId());
            requestInfo.setNamespaceId(rule.getNamespaceId());
            
            String userId = request.getHeaders().getFirst("userId");
            String userName = request.getHeaders().getFirst("userName");
            String account = request.getHeaders().getFirst("account");
            String deptId = request.getHeaders().getFirst("deptId");
            requestInfo.setUSER_ID(userId);
            requestInfo.setUSER_NAME(userName);
            requestInfo.setACCOUNT(account);
            requestInfo.setDEPT_ID(deptId);
            requestInfo.setIP_ADDRESS(exchange.getRequest().getRemoteAddress().getAddress().getHostAddress());
            requestInfo.setOPERATIONS_DATE(LocalDateTime.now().toString());
            requestInfo.setBROWSERINFO(request.getHeaders().getFirst(GenericLoggingConstant.USER_AGENT));
            requestInfo.setOSINFO(request.getHeaders().getFirst(GenericLoggingConstant.USER_AGENT));
            requestInfo.setOPERATIONS_URL(request.getURI().toString());
            requestInfo.setOPERATIONS_TYPE(matchedConfig.get("page_select").toString());
            requestInfo.setOPERATIONS_MODEL(matchedConfig.get("moduleName").toString());
            requestInfo.setOPERATIONS_DESC(matchedConfig.get("title").toString() + "-" + matchedConfig.get("opContent").toString());
            requestInfo.setOPERATIONS_RESULT("success");
            
            LoggingServerHttpRequest<ShenyuKafkaRequestLog> loggingServerHttpRequest = new LoggingServerHttpRequest<>(request, requestInfo);
            OperationKafkaServerHttpResponse<ShenyuKafkaRequestLog> loggingServerHttpResponse = new OperationKafkaServerHttpResponse<>(exchange.getResponse(),
                    requestInfo, this.logCollector(), desensitized, keywordSets, dataDesensitizeAlg);
            ServerWebExchange webExchange = exchange.mutate().request(loggingServerHttpRequest)
                    .response(loggingServerHttpResponse).build();
            loggingServerHttpResponse.setExchange(webExchange);
            try {
                return chain.execute(webExchange).doOnError(loggingServerHttpResponse::logError);
            } catch (Exception e) {
                loggingServerHttpResponse.logError(e);
                throw e;
            }
        });
        
    }
}
