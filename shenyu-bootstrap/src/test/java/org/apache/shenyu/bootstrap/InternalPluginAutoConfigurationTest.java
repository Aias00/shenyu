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

package org.apache.shenyu.bootstrap;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.shenyu.plugin.api.ShenyuPlugin;
import org.apache.shenyu.plugin.api.config.CustomApiConfiguration;
import org.apache.shenyu.plugin.api.result.CustomShenyuResult;
import org.apache.shenyu.plugin.api.result.ShenyuResult;
import org.apache.shenyu.web.configuration.ShenyuExtConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.annotation.ImportCandidates;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Internal starters must be discovered by Boot 3 and instantiate all gateway plugins.
 */
class InternalPluginAutoConfigurationTest {

    @Test
    void retainsTheInternalErrorResponseAlongsideTheUpstreamDefault() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.setAllowBeanDefinitionOverriding(false);
            context.register(CustomApiConfiguration.class, ShenyuExtConfiguration.class);
            context.refresh();
            ShenyuResult<?> result = context.getBean(ShenyuResult.class);
            assertTrue(result instanceof CustomShenyuResult);
            JsonNode response = new ObjectMapper().valueToTree(result.error(9401, "expired", null));
            assertEquals(9401, response.path("code").asInt());
            assertEquals("expired", response.path("msg").asText());
            assertTrue(response.path("timestamp").asLong() > 0);
        }
    }

    @Test
    void discoversAndCreatesInternalPlugins() throws ClassNotFoundException {
        List<String> configurations = List.of(
                "org.apache.shenyu.springboot.starter.plugin.custom.sign.CustomSignPluginAutoConfiguration",
                "org.apache.shenyu.springboot.starter.plugin.custom.encrypt.CustomEncryptPluginAutoConfiguration",
                "org.apache.shenyu.springboot.starter.plugin.custom.ratelimiter.CustomRateLimiterPluginAutoConfiguration",
                "org.apache.shenyu.springboot.starter.plugin.license.LicensePluginAutoConfiguration",
                "org.apache.shenyu.springboot.starter.plugin.token.info.TokenInfoPluginAutoConfiguration",
                "org.apache.shenyu.springboot.starter.plugin.logging.operation.elasticsearch.LoggingOperationElasticSearchPluginConfiguration");
        ClassLoader classLoader = getClass().getClassLoader();
        Set<String> candidates = new HashSet<>(ImportCandidates.load(AutoConfiguration.class, classLoader).getCandidates());
        assertTrue(candidates.containsAll(configurations), "All six internal starters must provide Boot 3 auto-configuration metadata");

        Class<?>[] configurationClasses = new Class<?>[configurations.size()];
        for (int index = 0; index < configurations.size(); index++) {
            configurationClasses[index] = Class.forName(configurations.get(index), true, classLoader);
        }
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.register(configurationClasses);
            context.refresh();
            Set<String> pluginNames = context.getBeansOfType(ShenyuPlugin.class).values().stream()
                    .map(ShenyuPlugin::named).collect(Collectors.toSet());
            assertEquals(Set.of("custom_sign", "RequestEncrypt", "ResponseEncrypt", "FrequencyLimiter", "TimeLimiter",
                    "license", "token_info", "operationEs", "operationKafka"), pluginNames);
        }
    }
}
