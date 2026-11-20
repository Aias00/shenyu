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

import org.apache.shenyu.admin.service.AlertDispatchService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Alert ingestion must have no HTTP mapping until explicitly enabled.
 */
class AlertReportExposureTest {

    private static final String REQUEST = "{\"title\":\"test\",\"content\":\"test\",\"level\":1}";

    private final WebApplicationContextRunner runner = new WebApplicationContextRunner()
            .withUserConfiguration(ReportConfiguration.class)
            .withBean(AlertDispatchService.class, () -> mock(AlertDispatchService.class));

    @Test
    void noReportEndpointWhenPropertyIsMissing() {
        assertDisabled(runner);
    }

    @Test
    void noReportEndpointWhenExplicitlyDisabled() {
        assertDisabled(runner.withPropertyValues("shenyu.alert.report.enabled=false"));
    }

    @Test
    void explicitOptInRetainsReportValidationAndDispatch() {
        runner.withPropertyValues("shenyu.alert.report.enabled=true").run(context -> {
            assertEquals(1, context.getBeanNamesForType(AlertReportController.class).length);
            MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).build();
            mvc.perform(post("/alert/report").contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                    .andExpect(status().isOk());
            verify(context.getBean(AlertDispatchService.class)).dispatchAlert(any());
        });
    }

    private void assertDisabled(final WebApplicationContextRunner contextRunner) {
        contextRunner.run(context -> {
            assertEquals(0, context.getBeanNamesForType(AlertReportController.class).length);
            MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).build();
            mvc.perform(post("/alert/report").contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                    .andExpect(status().isNotFound());
            verifyNoInteractions(context.getBean(AlertDispatchService.class));
        });
    }

    @Configuration(proxyBeanMethods = false)
    @EnableWebMvc
    @Import(AlertReportController.class)
    static class ReportConfiguration {
    }
}
