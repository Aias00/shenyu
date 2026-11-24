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

import org.apache.commons.lang3.StringUtils;
import org.apache.shenyu.admin.config.properties.DataBaseProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.boot.jdbc.DatabaseDriver;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Resolves the JDBC dialect after profile configuration and before conditional beans.
 */
public final class JdbcDialectEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    private static final String DIALECT = "shenyu.database.dialect";

    @Override
    public void postProcessEnvironment(final ConfigurableEnvironment environment, final SpringApplication application) {
        try {
            applyDefaults(environment);
        } catch (RuntimeException exception) {
            // Placeholder-resolution failures can embed the complete URL and its credentials.
            throw new IllegalStateException("Cannot resolve JDBC database configuration. Check datasource placeholders"
                    + " and configure shenyu.database.dialect explicitly for an unsupported JDBC URL.");
        }
    }

    private void applyDefaults(final ConfigurableEnvironment environment) {
        DataBaseProperties properties = Binder.get(environment).bind("shenyu.database", DataBaseProperties.class).orElseGet(DataBaseProperties::new);
        String dialect = properties.getDialect();
        Map<String, Object> defaults = new LinkedHashMap<>();
        if (StringUtils.isBlank(dialect) || "auto".equalsIgnoreCase(dialect)) {
            String url = environment.getProperty("spring.datasource.url");
            if (StringUtils.isBlank(url)) {
                url = environment.getProperty("spring.datasource.hikari.jdbc-url");
            }
            if (StringUtils.isBlank(url)) {
                return;
            }
            dialect = inferDialect(url);
            defaults.put(DIALECT, dialect);
        }
        if ("mysql".equalsIgnoreCase(dialect)) {
            if (Objects.isNull(properties.getInitEnable())) {
                defaults.put("shenyu.database.init_enable", Boolean.TRUE);
            }
            if (StringUtils.isBlank(properties.getInitScript())) {
                defaults.put("shenyu.database.init_script", "sql-script/mysql/schema.sql;sql-script/mysql/unicom-mysql-2.7.2-fresh.sql");
            }
        }
        if (!defaults.isEmpty()) {
            environment.getPropertySources().addFirst(new MapPropertySource("shenyuJdbcDefaults", defaults));
        }
    }

    private String inferDialect(final String url) {
        for (String dialect : new String[]{"opengauss", "oceanbase"}) {
            if (StringUtils.startsWithIgnoreCase(url, "jdbc:" + dialect + ":")) {
                return dialect;
            }
        }
        DatabaseDriver driver = DatabaseDriver.fromJdbcUrl(url);
        if (driver == DatabaseDriver.UNKNOWN) {
            throw new IllegalStateException("Cannot infer the database dialect from JDBC configuration; configure shenyu.database.dialect explicitly.");
        }
        return driver.getId();
    }

    @Override
    public int getOrder() {
        return ConfigDataEnvironmentPostProcessor.ORDER + 1;
    }
}
