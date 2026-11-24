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

package org.apache.shenyu.admin.spring;

import com.google.common.base.Splitter;
import org.apache.commons.lang3.StringUtils;
import org.apache.ibatis.jdbc.ScriptRunner;
import org.apache.shenyu.admin.config.properties.DataBaseProperties;
import org.apache.shenyu.common.utils.DigestUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.BeanInitializationException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Initializes an empty MySQL catalog before its data source reaches business beans.
 */
@Component
@ConditionalOnProperty(name = "shenyu.database.dialect", havingValue = "mysql")
public final class MysqlDataSourceInitializer implements BeanPostProcessor {

    private static final Logger LOG = LoggerFactory.getLogger(MysqlDataSourceInitializer.class);

    private static final String DEFAULT_SCRIPT = "sql-script/mysql/schema.sql";

    private static final String IN_PROGRESS_TABLE = "shenyu_mysql_init_in_progress";

    private static final int LOCK_TIMEOUT_SECONDS = 60;

    private static final String ACQUIRE_LOCK_SQL = "SELECT GET_LOCK(?, ?)";

    private static final String RELEASE_LOCK_SQL = "SELECT RELEASE_LOCK(?)";

    private static final String FOREIGN_KEY_CHECKS_SQL = "SELECT @@SESSION.FOREIGN_KEY_CHECKS";

    private static final String RESTORE_FOREIGN_KEY_CHECKS_SQL = "SET SESSION FOREIGN_KEY_CHECKS = ?";

    private final ObjectProvider<DataBaseProperties> properties;

    private final ResourceLoader resourceLoader;

    public MysqlDataSourceInitializer(final ObjectProvider<DataBaseProperties> properties, final ResourceLoader resourceLoader) {
        this.properties = properties;
        this.resourceLoader = resourceLoader;
    }

    @Override
    public Object postProcessAfterInitialization(final Object bean, final String beanName) {
        if (!(bean instanceof DataSource) || !Boolean.TRUE.equals(properties.getObject().getInitEnable())) {
            return bean;
        }
        try (Connection connection = ((DataSource) bean).getConnection()) {
            initialize(connection);
        } catch (Exception exception) {
            throw initializationFailure(exception);
        }
        return bean;
    }

    private void initialize(final Connection connection) throws Exception {
        if (StringUtils.isBlank(connection.getCatalog())) {
            throw new BeanInitializationException("A pre-created MySQL catalog must be selected in the JDBC URL.");
        }
        String lockName = "shenyu-init:" + DigestUtils.md5Hex(connection.getCatalog());
        try (PreparedStatement statement = connection.prepareStatement(ACQUIRE_LOCK_SQL)) {
            statement.setString(1, lockName);
            statement.setInt(2, LOCK_TIMEOUT_SECONDS);
            if (readResult(statement) != 1) {
                throw new BeanInitializationException("Could not acquire the MySQL initialization lock within " + LOCK_TIMEOUT_SECONDS + " seconds.");
            }
        }
        try {
            if (hasTables(connection)) {
                LOG.info("MySQL catalog is not empty; automatic schema initialization skipped.");
                return;
            }
            List<Resource> resources = resolveScripts();
            executeMarkerStatement(connection, "CREATE TABLE " + IN_PROGRESS_TABLE + " (id INT PRIMARY KEY)");
            executeScripts(connection, resources);
            executeMarkerStatement(connection, "DROP TABLE " + IN_PROGRESS_TABLE);
            LOG.info("MySQL empty-catalog initialization completed.");
        } finally {
            try (PreparedStatement statement = connection.prepareStatement(RELEASE_LOCK_SQL)) {
                statement.setString(1, lockName);
                if (readResult(statement) != 1) {
                    throw new BeanInitializationException("Could not release the MySQL initialization lock.");
                }
            }
        }
    }

    private boolean hasTables(final Connection connection) throws SQLException {
        boolean populated = false;
        try (ResultSet tables = connection.getMetaData().getTables(connection.getCatalog(), null, "%", new String[]{"TABLE", "VIEW"})) {
            while (tables.next()) {
                if (IN_PROGRESS_TABLE.equalsIgnoreCase(tables.getString("TABLE_NAME"))) {
                    throw new BeanInitializationException("A previous MySQL initialization did not complete. Inspect and repair the database"
                            + " before removing " + IN_PROGRESS_TABLE + "; automatic retries are blocked.");
                }
                populated = true;
            }
        }
        return populated;
    }

    private void executeMarkerStatement(final Connection connection, final String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private List<Resource> resolveScripts() {
        String configured = properties.getObject().getInitScript();
        String scripts = StringUtils.isBlank(configured) ? DEFAULT_SCRIPT : configured;
        List<Resource> resources = new ArrayList<>();
        for (String script : Splitter.on(';').trimResults().omitEmptyStrings().split(scripts)) {
            String location = script.startsWith("file:") || script.startsWith("classpath:") ? script : "classpath:" + script;
            Resource resource = resourceLoader.getResource(location);
            if (!resource.isReadable()) {
                throw new BeanInitializationException("MySQL initialization resource is not readable: " + script);
            }
            resources.add(resource);
        }
        if (resources.isEmpty()) {
            throw new BeanInitializationException("MySQL init_script must identify at least one SQL resource.");
        }
        return resources;
    }

    private void executeScripts(final Connection connection, final List<Resource> resources) throws Exception {
        boolean autoCommit = connection.getAutoCommit();
        int foreignKeyChecks;
        try (PreparedStatement statement = connection.prepareStatement(FOREIGN_KEY_CHECKS_SQL)) {
            foreignKeyChecks = readResult(statement);
        }
        try {
            connection.setAutoCommit(false);
            for (Resource resource : resources) {
                executeScript(connection, resource);
            }
        } finally {
            restoreConnection(connection, autoCommit, foreignKeyChecks);
        }
    }

    private void restoreConnection(final Connection connection, final boolean autoCommit, final int foreignKeyChecks) throws SQLException {
        try {
            connection.rollback();
        } finally {
            try (PreparedStatement statement = connection.prepareStatement(RESTORE_FOREIGN_KEY_CHECKS_SQL)) {
                statement.setInt(1, foreignKeyChecks);
                statement.execute();
            } finally {
                connection.setAutoCommit(autoCommit);
            }
        }
    }

    private void executeScript(final Connection connection, final Resource resource) throws Exception {
        ScriptRunner runner = new ScriptRunner(connection);
        runner.setAutoCommit(false);
        runner.setStopOnError(true);
        runner.setLogWriter(null);
        runner.setErrorLogWriter(null);
        try (Reader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)) {
            runner.runScript(reader);
        }
    }

    private int readResult(final PreparedStatement statement) throws SQLException {
        try (ResultSet result = statement.executeQuery()) {
            if (!result.next()) {
                throw new SQLException("MySQL initialization check returned no result.");
            }
            return result.getInt(1);
        }
    }

    private BeanInitializationException initializationFailure(final Exception exception) {
        if (exception instanceof BeanInitializationException) {
            return (BeanInitializationException) exception;
        }
        Throwable cause = exception instanceof SQLException ? exception : exception.getCause();
        String details = exception.getClass().getSimpleName();
        if (cause instanceof SQLException) {
            SQLException sqlException = (SQLException) cause;
            details = "SQL state " + sqlException.getSQLState() + ", vendor code " + sqlException.getErrorCode();
        }
        // ScriptRunner exceptions can include complete INSERT statements containing credentials.
        return new BeanInitializationException("MySQL automatic initialization failed (" + details
                + "). Check database permissions and initialization scripts; partial DDL requires manual inspection.");
    }
}
