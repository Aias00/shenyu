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
//        LicensePluginConfig pluginConfig = Singleton.INST.get(LicensePluginConfig.class);
//        String path = exchange.getRequest().getURI().getPath();
//        LOG.info("license plugin path:{}", path);
//        LOG.info("get config:{}", JsonUtils.toJson(pluginConfig));
        return this.getLicenseInfo()
                .flatMap(licenseValue -> {
                    if (!licenseValue.isPresent()) {
                        LOG.error("license not present in redis");
                        return WebFluxResultUtils.result(exchange, error);
                    }
                    // 在这里处理异步结果license
                    try {
                        Object valueObj = licenseValue.get();
//                        LOG.info("licenseValue:{}", valueObj);
                        
                        // 将Redis返回的数据转换为Map
                        Map<String, Object> licenseDataMap;
                        if (valueObj instanceof Map) {
                            // 如果已经是Map类型，直接使用
                            @SuppressWarnings("unchecked")
                            Map<String, Object> temp = (Map<String, Object>) valueObj;
                            licenseDataMap = temp;
//                            LOG.info("licenseValue已是Map类型，直接使用");
                        } else if (valueObj instanceof String) {
                            // 如果是String类型，解析JSON
                            String jsonStr = (String) valueObj;
                            licenseDataMap = GsonUtils.getInstance().convertToMap(jsonStr);
                            if (licenseDataMap == null) {
                                LOG.error("licenseValue转换为Map后结果为null, json:{}", jsonStr);
                                return WebFluxResultUtils.result(exchange, error);
                            }
//                            LOG.info("licenseValue从String转换为Map成功");
                        } else {
                            // 其他类型，先转JSON再解析
                            String temp = GsonUtils.getInstance().toJson(valueObj);
//                            LOG.info("licenseValue toJson:{}", temp);
                            licenseDataMap = GsonUtils.getInstance().convertToMap(temp);
                            if (licenseDataMap == null) {
                                LOG.error("licenseValue转换为Map后结果为null, type:{}, json:{}", valueObj.getClass().getName(), temp);
                                return WebFluxResultUtils.result(exchange, error);
                            }
//                            LOG.info("licenseValue转换为Map成功");
                        }
                        
                        // 检查是否需要解密license字段
                        Map<String, Object> licenseMap;
                        if (licenseDataMap.containsKey("licenseInfo")) {
                            // 如果有licenseInfo字段，说明需要解密
                            String licenseInfo = licenseDataMap.get("licenseInfo").toString();
//                            LOG.info("获取到加密的licenseInfo:{}", licenseInfo);
                            String decrypted = AES.decrypt(licenseInfo, "DQyA2XoJ3vORH4Wb3ckMVpjFPh2tVYV3ibkRgWzmhQc=", "U8TA8pMUq7Sz1VYsut+95w==");
//                            LOG.info("license解密成功");
                            licenseMap = GsonUtils.getInstance().convertToMap(decrypted);
                        } else {
                            // 如果没有licenseInfo字段，说明数据已经是解密后的格式
//                            LOG.info("数据已是解密格式，直接使用");
                            licenseMap = licenseDataMap;
                        }
                        
                        // 检查license是否可以和系统配置进行匹配
                        String productUUID = System.getenv("PRODUCT_UUID");
//                        LOG.info("获取到的productUUID env:{}", productUUID);
                        
                        if (!licenseMap.containsKey("productUUID")) {
                            LOG.error("license中缺少productUUID字段");
                            return WebFluxResultUtils.result(exchange, error);
                        }
                        
                        String licenseProductUUID = licenseMap.get("productUUID").toString();
//                        LOG.info("license中的productUUID:{}", licenseProductUUID);
                        
                        if (productUUID == null) {
                            LOG.error("环境变量PRODUCT_UUID未设置");
                            return WebFluxResultUtils.result(exchange, error);
                        }
                        
                        if (!licenseProductUUID.contains(productUUID)) {
                            LOG.error("license productUUID不匹配,expected:{}, actual:{}", productUUID, licenseProductUUID);
                            return WebFluxResultUtils.result(exchange, error);
                        }
                        
                        // 检查license对象中的过期信息
                        if (licenseMap.containsKey("license")) {
                            Object licenseObj = licenseMap.get("license");
                            if (licenseObj instanceof Map) {
                                @SuppressWarnings("unchecked")
                                Map<String, Object> licenseDetails = (Map<String, Object>) licenseObj;
                                String expiredDate = licenseDetails.getOrDefault("ExpiredDate", "").toString();
//                                LOG.info("license过期时间:{}", expiredDate);
                                // 可以在这里添加日期校验逻辑
                            }
                        }
                        
//                        LOG.info("license验证通过");
                        return chain.execute(exchange);
                    } catch (Exception e) {
//                        LOG.error("获取license信息失败", e);
                        return WebFluxResultUtils.result(exchange, error);
                    }
                })
                .onErrorResume(throwable -> {
                    LOG.error("license plugin执行异常", throwable);
                    return WebFluxResultUtils.result(exchange, error);
                });
    }
    
    @SuppressWarnings("unchecked")
    private Mono<Optional<Object>> getLicenseInfo() {
        return Mono.defer(() -> {
            ReactiveRedisTemplate<String, Object> template = Singleton.INST.get(ReactiveRedisTemplate.class, "LicensePluginReactiveRedisTemplate");
            if (template == null) {
                return Mono.error(new IllegalStateException("LicensePlugin ReactiveRedisTemplate未初始化，请检查插件配置"));
            }
            //a、以reactive的方式查询redis，获取token对应value值
            return template.opsForValue().get("expos:license")
                    //b、对redis返回结果进行Optional封装，这里v为String类型的用户id
                    .map(Optional::ofNullable)
                    //c、如果token无效，b不会执行，在这里返回1个值为null的Optional对象
                    .switchIfEmpty(Mono.just(Optional.empty()));
        });
    }
    
}
