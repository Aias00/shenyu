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

package org.apache.shenyu.admin.config;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.actuate.autoconfigure.endpoint.EndpointAutoConfiguration;
import org.springframework.boot.actuate.autoconfigure.endpoint.web.WebEndpointAutoConfiguration;
import org.springframework.boot.actuate.autoconfigure.health.HealthEndpointAutoConfiguration;
import org.springframework.boot.actuate.autoconfigure.info.InfoEndpointAutoConfiguration;
import org.springframework.boot.actuate.autoconfigure.metrics.CompositeMeterRegistryAutoConfiguration;
import org.springframework.boot.actuate.autoconfigure.metrics.MetricsAutoConfiguration;
import org.springframework.boot.actuate.autoconfigure.metrics.export.prometheus.PrometheusMetricsExportAutoConfiguration;
import org.springframework.boot.actuate.autoconfigure.metrics.export.simple.SimpleMetricsExportAutoConfiguration;
import org.springframework.boot.actuate.endpoint.web.WebEndpointsSupplier;
import org.springframework.boot.actuate.health.HealthEndpoint;
import org.springframework.boot.actuate.info.InfoEndpoint;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.context.ConfigurationPropertiesAutoConfiguration;
import org.springframework.boot.convert.ApplicationConversionService;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.FileSystemResource;

import java.io.IOException;
import java.io.UncheckedIOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Exercise Boot endpoint and registry discovery using the shipped runtime YAML.
 */
class InternalExposurePolicyTest {

    private final WebApplicationContextRunner runner = new WebApplicationContextRunner()
            .withInitializer(context -> context.getEnvironment().setConversionService(new ApplicationConversionService()))
            .withConfiguration(AutoConfigurations.of(ConfigurationPropertiesAutoConfiguration.class,
                    EndpointAutoConfiguration.class, HealthEndpointAutoConfiguration.class, InfoEndpointAutoConfiguration.class,
                    WebEndpointAutoConfiguration.class, MetricsAutoConfiguration.class, CompositeMeterRegistryAutoConfiguration.class,
                    SimpleMetricsExportAutoConfiguration.class, PrometheusMetricsExportAutoConfiguration.class));

    @Test
    void controlContextCanDiscoverEndpointsAndPrometheusRegistry() {
        runner.withPropertyValues("management.endpoints.web.exposure.include=health,info,prometheus").run(context -> {
            assertEquals(1, context.getBeansOfType(HealthEndpoint.class).size());
            assertEquals(1, context.getBeansOfType(InfoEndpoint.class).size());
            assertEquals(1, context.getBeansOfType(PrometheusMeterRegistry.class).size());
            assertFalse(context.getBean(WebEndpointsSupplier.class).getEndpoints().isEmpty());
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"src/main/resources/application.yml", "../shenyu-bootstrap/src/main/resources/application.yml",
            "../deploy/unicom-272/config/admin.yml", "../deploy/unicom-272/config/gateway.yml"})
    void shippedPolicyRemovesEndpointAndExportBeans(final String configuration) {
        withRuntimePolicy(configuration).run(context -> {
            assertTrue(context.getBeansOfType(HealthEndpoint.class).isEmpty());
            assertTrue(context.getBeansOfType(InfoEndpoint.class).isEmpty());
            assertTrue(context.getBean(WebEndpointsSupplier.class).getEndpoints().isEmpty());
            assertTrue(context.getBeansOfType(PrometheusMeterRegistry.class).isEmpty());
            assertTrue(context.getBeansOfType(SimpleMeterRegistry.class).isEmpty());
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"management.endpoint.health.access=unrestricted", "management.endpoint.health.enabled=true"})
    void accessCeilingPreventsIndividualEndpointOptIn(final String endpointOverride) {
        withRuntimePolicy("src/main/resources/application.yml")
                .withPropertyValues(endpointOverride,
                        "management.endpoints.web.exposure.include=*")
                .run(context -> {
                    assertTrue(context.getBeansOfType(HealthEndpoint.class).isEmpty());
                    assertTrue(context.getBean(WebEndpointsSupplier.class).getEndpoints().isEmpty());
                });
    }

    private WebApplicationContextRunner withRuntimePolicy(final String configuration) {
        return runner.withInitializer(context -> {
            try {
                for (PropertySource<?> source : new YamlPropertySourceLoader().load("runtime-policy", new FileSystemResource(configuration))) {
                    context.getEnvironment().getPropertySources().addLast(source);
                }
            } catch (IOException exception) {
                throw new UncheckedIOException(exception);
            }
        });
    }
}
