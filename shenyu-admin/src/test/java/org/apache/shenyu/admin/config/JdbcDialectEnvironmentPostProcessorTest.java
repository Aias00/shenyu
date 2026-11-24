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

import org.apache.shenyu.admin.config.properties.DataBaseProperties;
import org.apache.shenyu.admin.spring.MysqlDataSourceInitializer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * JDBC-derived dialect and default initialization contracts.
 */
class JdbcDialectEnvironmentPostProcessorTest {

    private final JdbcDialectEnvironmentPostProcessor processor = new JdbcDialectEnvironmentPostProcessor();

    @ParameterizedTest
    @CsvSource({
        "jdbc:mysql://localhost/shenyu,mysql",
        "jdbc:postgresql://localhost/shenyu,postgresql",
        "jdbc:oracle:thin:@localhost:1521:shenyu,oracle",
        "jdbc:h2:mem:shenyu,h2",
        "jdbc:opengauss://localhost/shenyu,opengauss",
        "jdbc:oceanbase://localhost/shenyu,oceanbase",
        "jdbc:dm://localhost:5236/SHENYU,dameng"
    })
    void infersDialectFromJdbcUrl(final String url, final String expected) {
        MockEnvironment environment = new MockEnvironment().withProperty("spring.datasource.url", url);
        processor.postProcessEnvironment(environment, null);
        assertEquals(expected, environment.getProperty("shenyu.database.dialect"));
    }

    @Test
    void explicitDialectPreservesPostgresqlCompatibleVendorSelection() {
        MockEnvironment environment = new MockEnvironment().withProperty("spring.datasource.url", "jdbc:postgresql://localhost/shenyu")
                .withProperty("shenyu.database.dialect", "opengauss");
        processor.postProcessEnvironment(environment, null);
        assertEquals("opengauss", environment.getProperty("shenyu.database.dialect"));
    }

    @Test
    void autoSettingAndHikariUrlFallbackAreSupported() {
        MockEnvironment environment = new MockEnvironment().withProperty("spring.datasource.hikari.jdbc-url", "jdbc:mysql://localhost/shenyu")
                .withProperty("shenyu.database.dialect", "auto");
        processor.postProcessEnvironment(environment, null);
        assertEquals("mysql", environment.getProperty("shenyu.database.dialect"));
    }

    @Test
    void h2KeepsItsExistingInitializationOptInAndExplicitScripts() {
        MockEnvironment environment = new MockEnvironment().withProperty("spring.datasource.url", "jdbc:h2:mem:shenyu");
        processor.postProcessEnvironment(environment, null);
        assertNull(environment.getProperty("shenyu.database.init_script"));
        assertNull(environment.getProperty("shenyu.database.init_enable"));
        MockEnvironment custom = new MockEnvironment().withProperty("spring.datasource.url", "jdbc:h2:mem:shenyu")
                .withProperty("shenyu.database.init_script", "classpath:custom.sql");
        processor.postProcessEnvironment(custom, null);
        assertEquals("classpath:custom.sql", custom.getProperty("shenyu.database.init_script"));
    }

    @Test
    void unknownJdbcDriverFailsWithoutExposingCredentials() {
        MockEnvironment environment = new MockEnvironment().withProperty("spring.datasource.url", "jdbc:unknown://localhost/db?password=private-value");
        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> processor.postProcessEnvironment(environment, null));
        assertFalse(exception.getMessage().contains("private-value"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"spring.datasource.url", "spring.datasource.hikari.jdbc-url"})
    void unresolvedJdbcPlaceholdersDoNotExposeUrlCredentials(final String property) {
        MockEnvironment environment = new MockEnvironment().withProperty(property,
                "jdbc:mysql://localhost/db?password=private-jdbc-password&option=${MISSING_JDBC_OPTION}");
        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> processor.postProcessEnvironment(environment, null));
        assertFalse(exception.getMessage().contains("private-jdbc-password"));
        assertFalse(exception.getMessage().contains("jdbc:mysql"));
        assertNull(exception.getCause());
    }

    @Test
    void inferredMysqlEnablesInitializerBeforeBeanConditionsAndDefaultsToEnabled() {
        contextRunner().run(context -> {
            assertThat(context).hasSingleBean(MysqlDataSourceInitializer.class);
            assertEquals("mysql", context.getBean(DataBaseProperties.class).getDialect());
            assertTrue(context.getBean(DataBaseProperties.class).getInitEnable());
            assertEquals("sql-script/mysql/schema.sql;sql-script/mysql/unicom-mysql-2.7.2-fresh.sql",
                    context.getBean(DataBaseProperties.class).getInitScript());
        });
    }

    @Test
    void explicitDisableSurvivesInference() {
        contextRunner().withPropertyValues("shenyu.database.init_enable=false").run(context -> {
            assertEquals("mysql", context.getBean(DataBaseProperties.class).getDialect());
            assertFalse(context.getBean(DataBaseProperties.class).getInitEnable());
        });
    }

    @ParameterizedTest
    @CsvSource({"jdbc:postgresql://localhost/shenyu,pg", "jdbc:dm://localhost:5236/SHENYU,dm"})
    void postgresAndDamengDefaultToDialectSpecificInitialization(final String url, final String path) {
        MockEnvironment environment = new MockEnvironment().withProperty("spring.datasource.url", url);
        processor.postProcessEnvironment(environment, null);
        assertTrue(environment.getProperty("shenyu.database.init_enable", Boolean.class));
        assertTrue(environment.getProperty("shenyu.database.init_script").contains("sql-script/" + path + "/"));
        if ("dm".equals(path)) {
            assertEquals("dm.jdbc.driver.DmDriver", environment.getProperty("spring.datasource.driver-class-name"));
        } else {
            assertTrue(environment.getProperty("mybatis.type-handlers-package").contains("mybatis.pg.handler"));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"jdbc:postgresql://localhost/shenyu", "jdbc:dm://localhost:5236/SHENYU"})
    void postgresAndDamengKeepExplicitInitializationDisable(final String url) {
        MockEnvironment environment = new MockEnvironment().withProperty("spring.datasource.url", url)
                .withProperty("shenyu.database.init_enable", "false");
        processor.postProcessEnvironment(environment, null);
        assertFalse(environment.getProperty("shenyu.database.init_enable", Boolean.class));
    }

    @Test
    void damengDoesNotRunSpringIntegrationPlatformInference() {
        MockEnvironment environment = new MockEnvironment().withProperty("spring.datasource.url", "jdbc:dm://localhost:5236/SHENYU");
        processor.postProcessEnvironment(environment, null);
        assertEquals("never", environment.getProperty("spring.integration.jdbc.initialize-schema"));
    }

    @Test
    void damengPreservesExplicitSpringIntegrationSchemaChoice() {
        MockEnvironment environment = new MockEnvironment().withProperty("spring.datasource.url", "jdbc:dm://localhost:5236/SHENYU")
                .withProperty("spring.integration.jdbc.initialize-schema", "always");
        processor.postProcessEnvironment(environment, null);
        assertEquals("always", environment.getProperty("spring.integration.jdbc.initialize-schema"));
    }

    @Test
    void persistentH2WithoutInitFlagDoesNotStartInitializingExistingData() {
        new ApplicationContextRunner().withUserConfiguration(PropertiesConfiguration.class, MysqlDataSourceInitializer.class)
                .withPropertyValues("spring.datasource.url=jdbc:h2:file:/tmp/must-not-open", "shenyu.database.dialect=h2")
                .withInitializer(context -> processor.postProcessEnvironment(context.getEnvironment(), null))
                .run(context -> {
                    assertThat(context).doesNotHaveBean(MysqlDataSourceInitializer.class);
                    assertNull(context.getBean(DataBaseProperties.class).getInitEnable());
                    assertNull(context.getBean(DataBaseProperties.class).getInitScript());
                });
    }

    @Test
    void runsAfterProfileConfiguration() {
        assertTrue(processor.getOrder() > ConfigDataEnvironmentPostProcessor.ORDER);
    }

    private ApplicationContextRunner contextRunner() {
        return new ApplicationContextRunner().withUserConfiguration(PropertiesConfiguration.class, MysqlDataSourceInitializer.class)
                .withPropertyValues("spring.datasource.url=jdbc:mysql://localhost/shenyu")
                .withInitializer(context -> processor.postProcessEnvironment(context.getEnvironment(), null));
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(DataBaseProperties.class)
    static class PropertiesConfiguration {
    }
}
