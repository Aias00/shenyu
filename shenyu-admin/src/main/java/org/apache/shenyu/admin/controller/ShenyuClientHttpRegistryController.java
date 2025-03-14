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

package org.apache.shenyu.admin.controller;

import com.google.common.collect.Lists;
import jakarta.annotation.Resource;

import org.apache.shenyu.admin.model.dto.RuleConditionDTO;
import org.apache.shenyu.admin.model.dto.RuleDTO;
import org.apache.shenyu.admin.model.entity.RuleDO;
import org.apache.shenyu.admin.model.entity.SelectorDO;
import org.apache.shenyu.admin.model.vo.NamespaceVO;
import org.apache.shenyu.admin.register.ShenyuClientServerRegisterPublisher;
import org.apache.shenyu.admin.service.NamespaceService;
import org.apache.shenyu.admin.service.RuleService;
import org.apache.shenyu.admin.service.SelectorService;
import org.apache.shenyu.admin.utils.ShenyuResultMessage;
import org.apache.shenyu.common.constant.Constants;
import org.apache.shenyu.common.enums.MatchModeEnum;
import org.apache.shenyu.common.enums.OperatorEnum;
import org.apache.shenyu.common.enums.ParamTypeEnum;
import org.apache.shenyu.register.common.dto.ApiDocRegisterDTO;
import org.apache.shenyu.register.common.dto.DiscoveryConfigRegisterDTO;
import org.apache.shenyu.register.common.dto.MetaDataRegisterDTO;
import org.apache.shenyu.register.common.dto.URIRegisterDTO;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.Objects;

/**
 * The type shenyu client controller.
 */
@RestController
@RequestMapping("/shenyu-client")
public class ShenyuClientHttpRegistryController {

    @Resource
    private ShenyuClientServerRegisterPublisher publisher;

    @Resource
    private NamespaceService namespaceService;

    /**
     * The Selector service.
     */
    @Resource
    private SelectorService selectorService;

    /**
     * The Rule service.
     */
    @Resource
    private RuleService ruleService;

    /**
     * Register metadata string.
     *
     * @param metaDataRegisterDTO the meta data register dto
     * @return the string
     */
    @PostMapping("/register-metadata")
    @ResponseBody
    public String registerMetadata(@RequestBody final MetaDataRegisterDTO metaDataRegisterDTO) {
        String namespaceId = metaDataRegisterDTO.getNamespaceId();
        if (Objects.isNull(namespaceId)) {
            namespaceId = Constants.SYS_DEFAULT_NAMESPACE_ID;
            metaDataRegisterDTO.setNamespaceId(namespaceId);
        }
//        checkClientNamespaceExist(namespaceId);
        publisher.publish(metaDataRegisterDTO);
        return ShenyuResultMessage.SUCCESS;
    }

    /**
     * Register uri string.
     *
     * @param uriRegisterDTO the uri register dto
     * @return the string
     */
    @PostMapping("/register-uri")
    @ResponseBody
    public String registerURI(@RequestBody final URIRegisterDTO uriRegisterDTO) {
        String namespaceId = uriRegisterDTO.getNamespaceId();
        if (Objects.isNull(namespaceId)) {
            namespaceId = Constants.SYS_DEFAULT_NAMESPACE_ID;
            uriRegisterDTO.setNamespaceId(namespaceId);
        }
//        checkClientNamespaceExist(uriRegisterDTO.getNamespaceId());
        publisher.publish(uriRegisterDTO);
        return ShenyuResultMessage.SUCCESS;
    }

    /**
     * registerApiDoc.
     *
     * @param apiDocRegisterDTO apiDocRegisterDTO
     * @return String
     */
    @PostMapping("/register-apiDoc")
    @ResponseBody
    public String registerApiDoc(@RequestBody final ApiDocRegisterDTO apiDocRegisterDTO) {
        publisher.publish(apiDocRegisterDTO);
        return ShenyuResultMessage.SUCCESS;
    }

    /**
     * registerDiscoveryConfig.
     *
     * @param discoveryConfigRegisterDTO discoveryConfigRegisterDTO
     * @return String
     */
    @PostMapping("/register-discoveryConfig")
    @ResponseBody
    public String registerDiscoveryConfig(@RequestBody final DiscoveryConfigRegisterDTO discoveryConfigRegisterDTO) {
        String namespaceId = discoveryConfigRegisterDTO.getNamespaceId();
        if (Objects.isNull(namespaceId)) {
            namespaceId = Constants.SYS_DEFAULT_NAMESPACE_ID;
            discoveryConfigRegisterDTO.setNamespaceId(namespaceId);
        }
//        checkClientNamespaceExist(discoveryConfigRegisterDTO.getNamespaceId());
        publisher.publish(discoveryConfigRegisterDTO);
        return ShenyuResultMessage.SUCCESS;
    }

    /**
     * Offline result string.
     *
     * @param offlineDTO the offline dto
     * @return the string
     */
    @PostMapping("/offline")
    @ResponseBody
    public String offline(@RequestBody final URIRegisterDTO offlineDTO) {
        String namespaceId = offlineDTO.getNamespaceId();
        if (Objects.isNull(namespaceId)) {
            namespaceId = Constants.SYS_DEFAULT_NAMESPACE_ID;
            offlineDTO.setNamespaceId(namespaceId);
        }
//        checkClientNamespaceExist(offlineDTO.getNamespaceId());
        publisher.publish(offlineDTO);
        return ShenyuResultMessage.SUCCESS;
    }

    /**
     * remove rule.
     *
     * @param metaDataRegisterDTO the meta data register dto
     * @return the string
     */
    @PostMapping("/remove-rule")
    @ResponseBody
    public String removeDivideRule(@RequestBody final MetaDataRegisterDTO metaDataRegisterDTO) {
        
        String namespaceId = metaDataRegisterDTO.getNamespaceId();
        if (Objects.isNull(namespaceId)) {
            namespaceId = Constants.SYS_DEFAULT_NAMESPACE_ID;
            metaDataRegisterDTO.setNamespaceId(namespaceId);
        }
        SelectorDO selectorDO = selectorService.findByNameAndPluginNameAndNamespaceId(metaDataRegisterDTO.getContextPath(),
                metaDataRegisterDTO.getPluginNames().get(0), metaDataRegisterDTO.getNamespaceId());
        if (null != selectorDO) {
            RuleDO ruleDO = ruleService.findBySelectorIdAndName(selectorDO.getId(), metaDataRegisterDTO.getRuleName());
            if (null != ruleDO) {
                ruleService.deleteByIdsAndNamespaceId(Lists.newArrayList(ruleDO.getId()), metaDataRegisterDTO.getNamespaceId());
            }
        }
        return ShenyuResultMessage.SUCCESS;
    }

    /**
     * Register rule.
     *
     * @param metaDataRegisterDTO the meta data register dto
     * @return the string
     */
    @PostMapping("/register-rule")
    @ResponseBody
    public String registerRule(@RequestBody final MetaDataRegisterDTO metaDataRegisterDTO) {
        
        String namespaceId = metaDataRegisterDTO.getNamespaceId();
        if (Objects.isNull(namespaceId)) {
            namespaceId = Constants.SYS_DEFAULT_NAMESPACE_ID;
            metaDataRegisterDTO.setNamespaceId(namespaceId);
        }
        String selectorId = selectorService.registerDefault(metaDataRegisterDTO,
                metaDataRegisterDTO.getPluginNames().get(0), metaDataRegisterDTO.getRpcExt());
        RuleDTO ruleDTO = buildRpcDefaultRuleDTO(selectorId, metaDataRegisterDTO, metaDataRegisterDTO.getRpcExt());
        ruleService.registerDefault(ruleDTO);
        return ShenyuResultMessage.SUCCESS;
    }

    public void checkClientNamespaceExist(final String namespaceId) {
        NamespaceVO namespaceVO = namespaceService.findByNamespaceId(namespaceId);
        if (Objects.isNull(namespaceVO)) {
            throw new IllegalArgumentException("namespaceId is not exist");
        }
    }

    private RuleDTO buildRpcDefaultRuleDTO(final String selectorId, final MetaDataRegisterDTO metaDataDTO, final String ruleHandler) {
        return buildRuleDTO(selectorId, ruleHandler, metaDataDTO, metaDataDTO.getPath());
    }

    private RuleDTO buildRuleDTO(final String selectorId, final String ruleHandler, final MetaDataRegisterDTO metaDataDTO, final String path) {
        RuleDTO ruleDTO = RuleDTO.builder()
                .selectorId(selectorId)
                .name(metaDataDTO.getRuleName())
                .namespaceId(metaDataDTO.getNamespaceId())
                .matchMode(MatchModeEnum.AND.getCode())
                .enabled(Boolean.TRUE)
                .matchRestful(Boolean.FALSE)
                .loged(Boolean.TRUE)
                .sort(1)
                .handle(ruleHandler)
                .build();
        RuleConditionDTO ruleConditionDTO = RuleConditionDTO.builder()
                .paramType(ParamTypeEnum.URI.getName())
                .paramName("/")
                .paramValue(path)
                .build();
        if (path.indexOf("*") > 1) {
            ruleConditionDTO.setOperator(OperatorEnum.MATCH.getAlias());
        } else {
            ruleConditionDTO.setOperator(OperatorEnum.EQ.getAlias());
        }
        ruleDTO.setRuleConditions(Collections.singletonList(ruleConditionDTO));
        return ruleDTO;
    }
}
