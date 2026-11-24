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
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Resolves the JDBC dialect after profile configuration and before conditional beans.
 */
public final class JdbcDialectEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    private static final String DIALECT = "shenyu.database.dialect";

    private static final String DAMENG = "dameng";

    private static final String POSTGRESQL = "postgresql";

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
        if (StringUtils.isNotBlank(dialect)) {
            dialect = dialect.toLowerCase(Locale.ROOT);
            if (!dialect.equals(properties.getDialect())) {
                defaults.put(DIALECT, dialect);
            }
        }
        if ("dm".equalsIgnoreCase(dialect)) {
            dialect = DAMENG;
            defaults.put(DIALECT, dialect);
        }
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
        applyDatabaseDefaults(environment, properties, dialect, defaults);
        if (!defaults.isEmpty()) {
            environment.getPropertySources().addFirst(new MapPropertySource("shenyuJdbcDefaults", defaults));
        }
    }

    private void applyDatabaseDefaults(final ConfigurableEnvironment environment, final DataBaseProperties properties,
                                      final String dialect, final Map<String, Object> defaults) {
        if (List.of("mysql", POSTGRESQL, DAMENG).contains(dialect)) {
            if (Objects.isNull(properties.getInitEnable())) {
                defaults.put("shenyu.database.init_enable", Boolean.TRUE);
            }
            if (StringUtils.isBlank(properties.getInitScript())) {
                defaults.put("shenyu.database.init_script", defaultScripts(dialect));
            }
        }
        if (DAMENG.equals(dialect)) {
            if (StringUtils.isBlank(environment.getProperty("spring.datasource.driver-class-name"))) {
                defaults.put("spring.datasource.driver-class-name", "dm.jdbc.driver.DmDriver");
            }
            // ShenYu owns SHENYU_LOCK; Boot cannot infer a Dameng platform for its unrelated INT_* schema.
            if (StringUtils.isBlank(environment.getProperty("spring.integration.jdbc.initialize-schema"))) {
                defaults.put("spring.integration.jdbc.initialize-schema", "never");
            }
        }
        if (POSTGRESQL.equals(dialect)) {
            String handlers = environment.getProperty("mybatis.type-handlers-package");
            if (StringUtils.isBlank(handlers) || "org.apache.shenyu.admin.mybatis.handler".equals(handlers)) {
                defaults.put("mybatis.type-handlers-package", "org.apache.shenyu.admin.mybatis.handler,org.apache.shenyu.admin.mybatis.pg.handler");
            }
        }
    }

    private String defaultScripts(final String dialect) {
        if (POSTGRESQL.equals(dialect)) {
            return "sql-script/pg/create-table.sql;sql-script/pg/unicom-postgresql-fresh.sql";
        }
        if (DAMENG.equals(dialect)) {
            return "sql-script/dm/schema.sql;sql-script/dm/unicom-dm-fresh.sql";
        }
        return "sql-script/mysql/schema.sql;sql-script/mysql/unicom-mysql-2.7.2-fresh.sql";
    }

    private String inferDialect(final String url) {
        if (StringUtils.startsWithIgnoreCase(url, "jdbc:dm:")) {
            return DAMENG;
        }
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
