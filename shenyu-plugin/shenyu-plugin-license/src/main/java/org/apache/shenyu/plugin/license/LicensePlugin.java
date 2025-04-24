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

package org.apache.shenyu.plugin.license;

import org.apache.shenyu.common.dto.RuleData;
import org.apache.shenyu.common.dto.SelectorData;
import org.apache.shenyu.common.utils.GsonUtils;
import org.apache.shenyu.common.utils.JsonUtils;
import org.apache.shenyu.common.utils.Singleton;
import org.apache.shenyu.plugin.api.ShenyuPluginChain;
import org.apache.shenyu.plugin.api.result.ShenyuResultEnum;
import org.apache.shenyu.plugin.api.result.ShenyuResultWrap;
import org.apache.shenyu.plugin.api.utils.WebFluxResultUtils;
import org.apache.shenyu.plugin.base.AbstractShenyuPlugin;
import org.apache.shenyu.plugin.license.config.LicensePluginConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.Optional;

public class LicensePlugin extends AbstractShenyuPlugin {
    
    private static final Logger LOG = LoggerFactory.getLogger(LicensePlugin.class);
    
    @Override
    public int getOrder() {
        return 99;
    }
    
    @Override
    public String named() {
        return "license";
    }
    
    
    @Override
    protected Mono<Void> doExecute(final ServerWebExchange exchange, final ShenyuPluginChain chain, final SelectorData selector, final RuleData rule) {
        Object error = ShenyuResultWrap.error(exchange, ShenyuResultEnum.LICENSE_EXPIRATION, null);
        LicensePluginConfig pluginConfig = Singleton.INST.get(LicensePluginConfig.class);
        LOG.info("get config:{}", JsonUtils.toJson(pluginConfig));
        return this.getLicenseInfo()
                .flatMap(licenseValue -> {
                    if (!licenseValue.isPresent()) {
                        LOG.info("license not present");
                        return WebFluxResultUtils.result(exchange, error);
                    }
                    // 在这里处理异步结果license
                    try {
                        String licenseInfo = licenseValue.get().toString();
//                        String licenseInfo = GsonUtils.getInstance().toJson(licenseValue.get());
                        LOG.info("licenseInfo :{}", licenseInfo);
                        Map<String, Object> stringObjectMap = GsonUtils.getInstance().convertToMap(licenseInfo);
                        String decrypted = AES.decrypt(stringObjectMap.get("licenseInfo").toString(), "DQyA2XoJ3vORH4Wb3ckMVpjFPh2tVYV3ibkRgWzmhQc=", "U8TA8pMUq7Sz1VYsut+95w==");
                        LOG.info("license decrypted:{}", decrypted);
                        Map<String, Object> licenseMap = GsonUtils.getInstance().convertToMap(decrypted);
                        Object licenseExpired = licenseMap.get("licenseExpired");
                        if (licenseExpired == null || "true".equals(licenseExpired.toString())) {
                            LOG.error("license已过期");
                            return WebFluxResultUtils.result(exchange, error);
                        }
                        return chain.execute(exchange);
                    } catch (Exception e) {
                        LOG.error("获取license信息失败", e);
                        return WebFluxResultUtils.result(exchange, error);
                    }
                });
    }
    
    @SuppressWarnings("unchecked")
    private Mono<Optional<Object>> getLicenseInfo() {
        //a、以reactive的方式查询redis，获取token对应value值
        return Singleton.INST.get(ReactiveRedisTemplate.class, "LicensePluginReactiveRedisTemplate").opsForValue().get("expos_license")
                //b、对redis返回结果进行Optional封装，这里v为String类型的用户id
                .map(Optional::ofNullable)
                //                //c、如果token无效，b不会执行，在这里返回1个值为null的Optional对象
                .switchIfEmpty(Mono.just(Optional.empty()));
    }
    
}
