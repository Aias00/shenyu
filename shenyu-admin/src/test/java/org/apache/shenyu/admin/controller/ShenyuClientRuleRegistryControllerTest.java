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

import org.apache.shenyu.admin.model.dto.RuleDTO;
import org.apache.shenyu.admin.model.entity.RuleDO;
import org.apache.shenyu.admin.model.entity.SelectorDO;
import org.apache.shenyu.admin.service.RuleService;
import org.apache.shenyu.admin.service.SelectorService;
import org.apache.shenyu.common.constant.Constants;
import org.apache.shenyu.register.common.dto.MetaDataRegisterDTO;
import org.apache.shenyu.register.common.protocol.RegistrationProtocol;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Internal rule registration contracts retained across the upstream upgrade.
 */
@ExtendWith(MockitoExtension.class)
class ShenyuClientRuleRegistryControllerTest {

    @Mock
    private SelectorService selectorService;

    @Mock
    private RuleService ruleService;

    @InjectMocks
    private ShenyuClientHttpRegistryController controller;

    @Test
    void registerRulePreservesDefaultNamespaceAndLoggedFlag() {
        MetaDataRegisterDTO metadata = metadata();
        when(selectorService.registerDefault(metadata, "divide", "{}")).thenReturn("selector-id");

        assertEquals(RegistrationProtocol.SUCCESS, controller.registerRule(metadata));

        ArgumentCaptor<RuleDTO> rule = ArgumentCaptor.forClass(RuleDTO.class);
        verify(ruleService).registerDefault(rule.capture());
        assertEquals(Constants.SYS_DEFAULT_NAMESPACE_ID, metadata.getNamespaceId());
        assertEquals(Constants.SYS_DEFAULT_NAMESPACE_ID, rule.getValue().getNamespaceId());
        assertEquals("selector-id", rule.getValue().getSelectorId());
        assertEquals("/internal/test", rule.getValue().getName());
        assertEquals("/internal/test", rule.getValue().getRuleConditions().get(0).getParamValue());
        assertTrue(rule.getValue().getLogged());
    }

    @Test
    void removeRuleKeepsTheRequestedNamespace() {
        MetaDataRegisterDTO metadata = metadata();
        metadata.setNamespaceId("internal-namespace");
        SelectorDO selector = new SelectorDO();
        selector.setId("selector-id");
        RuleDO rule = new RuleDO();
        rule.setId("rule-id");
        when(selectorService.findByNameAndPluginNameAndNamespaceId("/internal", "divide", "internal-namespace")).thenReturn(selector);
        when(ruleService.findBySelectorIdAndName("selector-id", "/internal/test")).thenReturn(rule);

        assertEquals(RegistrationProtocol.SUCCESS, controller.removeDivideRule(metadata));

        verify(ruleService).deleteByIdsAndNamespaceId(List.of("rule-id"), "internal-namespace");
    }

    @Test
    void removingAnAbsentSelectorRemainsIdempotent() {
        MetaDataRegisterDTO metadata = metadata();

        assertEquals(RegistrationProtocol.SUCCESS, controller.removeDivideRule(metadata));

        verifyNoInteractions(ruleService);
    }

    private MetaDataRegisterDTO metadata() {
        MetaDataRegisterDTO metadata = new MetaDataRegisterDTO();
        metadata.setPluginNames(List.of("divide"));
        metadata.setContextPath("/internal");
        metadata.setRuleName("/internal/test");
        metadata.setPath("/internal/test");
        metadata.setRpcExt("{}");
        return metadata;
    }
}
