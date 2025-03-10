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

package org.apache.shenyu.plugin.timeperiod.limiter;

import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.shenyu.common.constant.Constants;
import org.apache.shenyu.common.dto.RuleData;
import org.apache.shenyu.common.dto.SelectorData;
import org.apache.shenyu.common.enums.PluginEnum;
import org.apache.shenyu.common.utils.GsonUtils;
import org.apache.shenyu.common.utils.JsonUtils;
import org.apache.shenyu.plugin.api.ShenyuPluginChain;
import org.apache.shenyu.plugin.base.AbstractShenyuPlugin;
import org.apache.shenyu.plugin.timeperiod.limiter.dto.TimePeriodHandleDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * server limit time slot limit.
 * @since 2022/11/21 14:08
 */
@Component
public class CustomTimePeriodLimiterPlugin extends AbstractShenyuPlugin {

    private static final Logger LOG = LoggerFactory.getLogger(CustomTimePeriodLimiterPlugin.class);

    @Override
    public String named() {
        return PluginEnum.CUSTOM_TIMEPERIOD_LIMITER.getName();
    }

    @Override
    public int getOrder() {
        return PluginEnum.CUSTOM_TIMEPERIOD_LIMITER.getCode();
    }

    @Override
    protected Mono<Void> doExecute(final ServerWebExchange exchange, final ShenyuPluginChain chain,
                                   final SelectorData selector,
                                   final RuleData rule) {
        LOG.info("判断是否触发限流规则-调用时间段限制: {}", JsonUtils.toJson(rule));
        final Pair<Boolean, String> result = this.verifyTimePeriod(rule);
        if (Boolean.FALSE.equals(result.getLeft())) {
            LOG.info("触发了限流规则-调用时间段限制: {}", JsonUtils.toJson(rule));
            ServerHttpRequest modifiedRequest = exchange.getRequest()
                    .mutate()
                    .headers(httpHeaders -> httpHeaders.set("timePeriodLimiterNotPass", "true"))
                    .build();
            ServerWebExchange modifiedExchange =
                    exchange.mutate().request(modifiedRequest).build();
            return chain.execute(modifiedExchange);
        } else {
            return chain.execute(exchange);
        }

    }

    private Pair<Boolean, String> verifyTimePeriod(final RuleData rule) {
        // 如果没有配置该规则，默认全部数时间段可以访问
        if (null == rule || null == rule.getHandle()) {
            LOG.info("没有配置该规则，默认全部数时间段可以访问");
            return Pair.of(Boolean.TRUE, Constants.SUCCESS);
        }

        // 如果设置了该规则，则判断当前请求时间是否在允许访问时间范围内，如果在则允许访问，否则抛异常
        final List<TimePeriodHandleDTO> timePeriodHandleDTOList = GsonUtils.getInstance().fromList(rule.getHandle(),
                TimePeriodHandleDTO.class);
        if (null == timePeriodHandleDTOList || CollectionUtils.isEmpty(timePeriodHandleDTOList)) {
            LOG.info("没有配置该规则，默认全部数时间段可以访问");
            return Pair.of(Boolean.TRUE, Constants.SUCCESS);
        }

        String nowTime = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        for (TimePeriodHandleDTO timePeriodHandleDTO : timePeriodHandleDTOList) {
            if (nowTime.compareTo(timePeriodHandleDTO.getStartTime()) >= 0 && nowTime.compareTo(timePeriodHandleDTO.getEndTime()) <= 0) {
                LOG.info("当前在访问时间段内");
                return Pair.of(Boolean.TRUE, Constants.SUCCESS);
            }
        }

        return Pair.of(Boolean.FALSE, "当前不在允许访问的时间段内，无法访问");
    }

}
