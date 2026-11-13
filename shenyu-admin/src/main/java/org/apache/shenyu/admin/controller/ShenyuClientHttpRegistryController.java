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
import org.apache.shenyu.admin.service.fencing.RegistrationFencingGuard;
import org.apache.shenyu.common.constant.Constants;
import org.apache.shenyu.common.enums.MatchModeEnum;
import org.apache.shenyu.common.enums.OperatorEnum;
import org.apache.shenyu.common.enums.ParamTypeEnum;
import org.apache.shenyu.register.common.dto.ApiDocRegisterDTO;
import org.apache.shenyu.register.common.dto.DiscoveryConfigRegisterDTO;
import org.apache.shenyu.register.common.dto.McpToolsRegisterDTO;
import org.apache.shenyu.register.common.dto.MetaDataRegisterDTO;
import org.apache.shenyu.register.common.dto.URIRegisterDTO;
import org.apache.shenyu.register.common.protocol.RegistrationProtocol;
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
@RequestMapping
public class ShenyuClientHttpRegistryController {

    @Resource
    private ShenyuClientServerRegisterPublisher publisher;

    @Resource
    private NamespaceService namespaceService;

    @Resource
    private RegistrationFencingGuard registrationFencingGuard;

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
    @PostMapping(RegistrationProtocol.META_PATH)
    @ResponseBody
    public String registerMetadata(@RequestBody final MetaDataRegisterDTO metaDataRegisterDTO) {
        if (Objects.isNull(metaDataRegisterDTO.getNamespaceId())) {
            metaDataRegisterDTO.setNamespaceId(Constants.SYS_DEFAULT_NAMESPACE_ID);
        }
        publisher.publish(metaDataRegisterDTO);
        return RegistrationProtocol.SUCCESS;
    }

    /**
     * Register uri string.
     *
     * @param uriRegisterDTO the uri register dto
     * @return the string
     */
    @PostMapping(RegistrationProtocol.URI_PATH)
    @ResponseBody
    public String registerURI(@RequestBody final URIRegisterDTO uriRegisterDTO) {
        if (Objects.isNull(uriRegisterDTO.getNamespaceId())) {
            uriRegisterDTO.setNamespaceId(Constants.SYS_DEFAULT_NAMESPACE_ID);
        }
        if (Objects.nonNull(registrationFencingGuard)) {
            registrationFencingGuard.assertLegacyUriWriteByAddress(uriRegisterDTO.getNamespaceId(), uriRegisterDTO.getHost(), uriRegisterDTO.getPort());
        }
        publisher.publish(uriRegisterDTO);
        return RegistrationProtocol.SUCCESS;
    }

    /**
     * registerApiDoc.
     *
     * @param apiDocRegisterDTO apiDocRegisterDTO
     * @return String
     */
    @PostMapping(RegistrationProtocol.API_DOC_PATH)
    @ResponseBody
    public String registerApiDoc(@RequestBody final ApiDocRegisterDTO apiDocRegisterDTO) {
        publisher.publish(apiDocRegisterDTO);
        return RegistrationProtocol.SUCCESS;
    }

    /**
     * registerDiscoveryConfig.
     *
     * @param discoveryConfigRegisterDTO discoveryConfigRegisterDTO
     * @return String
     */
    @PostMapping(RegistrationProtocol.DISCOVERY_CONFIG_PATH)
    @ResponseBody
    public String registerDiscoveryConfig(@RequestBody final DiscoveryConfigRegisterDTO discoveryConfigRegisterDTO) {
        if (Objects.isNull(discoveryConfigRegisterDTO.getNamespaceId())) {
            discoveryConfigRegisterDTO.setNamespaceId(Constants.SYS_DEFAULT_NAMESPACE_ID);
        }
        publisher.publish(discoveryConfigRegisterDTO);
        return RegistrationProtocol.SUCCESS;
    }

    /**
     * registerMcpTools.
     *
     * @param mcpToolsRegisterDTO mcpToolsRegisterDTO
     * @return String
     */
    @PostMapping(RegistrationProtocol.MCP_TOOLS_PATH)
    @ResponseBody
    public String registerMcpTools(@RequestBody final McpToolsRegisterDTO mcpToolsRegisterDTO) {
        if (Objects.isNull(mcpToolsRegisterDTO.getNamespaceId())) {
            mcpToolsRegisterDTO.setNamespaceId(Constants.SYS_DEFAULT_NAMESPACE_ID);
        }
        publisher.publish(mcpToolsRegisterDTO);
        return RegistrationProtocol.SUCCESS;
    }

    /**
     * Offline result string.
     *
     * @param offlineDTO the offline dto
     * @return the string
     */
    @PostMapping(RegistrationProtocol.OFFLINE_PATH)
    @ResponseBody
    public String offline(@RequestBody final URIRegisterDTO offlineDTO) {
        if (Objects.isNull(offlineDTO.getNamespaceId())) {
            offlineDTO.setNamespaceId(Constants.SYS_DEFAULT_NAMESPACE_ID);
        }
        if (Objects.nonNull(registrationFencingGuard)) {
            registrationFencingGuard.assertLegacyUriWriteByAddress(offlineDTO.getNamespaceId(), offlineDTO.getHost(), offlineDTO.getPort());
        }
        publisher.publish(offlineDTO);
        return RegistrationProtocol.SUCCESS;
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
        if (Objects.nonNull(selectorDO)) {
            RuleDO ruleDO = ruleService.findBySelectorIdAndName(selectorDO.getId(), metaDataRegisterDTO.getRuleName());
            if (Objects.nonNull(ruleDO)) {
                ruleService.deleteByIdsAndNamespaceId(Lists.newArrayList(ruleDO.getId()), metaDataRegisterDTO.getNamespaceId());
            }
        }
        return RegistrationProtocol.SUCCESS;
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
        return RegistrationProtocol.SUCCESS;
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
                .logged(Boolean.TRUE)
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
