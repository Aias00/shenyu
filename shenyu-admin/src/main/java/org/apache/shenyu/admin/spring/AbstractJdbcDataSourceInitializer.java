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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.BeanInitializationException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;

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
 * Common empty-schema initialization with engine-specific session locking.
 */
public abstract class AbstractJdbcDataSourceInitializer implements BeanPostProcessor {

    protected static final int LOCK_TIMEOUT_SECONDS = 60;

    private static final Logger LOG = LoggerFactory.getLogger(AbstractJdbcDataSourceInitializer.class);

    private final ObjectProvider<DataBaseProperties> properties;

    private final ResourceLoader resourceLoader;

    protected AbstractJdbcDataSourceInitializer(final ObjectProvider<DataBaseProperties> properties, final ResourceLoader resourceLoader) {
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
        try (AutoCloseable lock = acquireLock(connection)) {
            if (hasObjects(connection)) {
                LOG.info("{} {} is not empty; automatic schema initialization skipped.", databaseName(), schemaDescription());
                return;
            }
            validateEmptySchema(connection);
            List<Resource> resources = resolveScripts();
            executeMarkerStatement(connection, "CREATE TABLE " + markerTable() + " (id INT PRIMARY KEY)");
            executeScripts(connection, resources);
            executeMarkerStatement(connection, "DROP TABLE " + markerTable());
            LOG.info("{} empty-{} initialization completed.", databaseName(), schemaDescription());
        }
    }

    private boolean hasObjects(final Connection connection) throws SQLException {
        List<String> objects = existingObjects(connection);
        for (String object : objects) {
            if (markerTable().equalsIgnoreCase(object)) {
                throw new BeanInitializationException("A previous " + databaseName() + " initialization did not complete. Inspect and repair the database"
                        + " before removing " + markerTable() + "; automatic retries are blocked.");
            }
        }
        return !objects.isEmpty();
    }

    private void executeMarkerStatement(final Connection connection, final String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
        if (!connection.getAutoCommit()) {
            connection.commit();
        }
    }

    private List<Resource> resolveScripts() {
        String configured = properties.getObject().getInitScript();
        String scripts = StringUtils.isBlank(configured) ? defaultScript() : configured;
        List<Resource> resources = new ArrayList<>();
        for (String script : Splitter.on(';').trimResults().omitEmptyStrings().split(scripts)) {
            String location = script.startsWith("file:") || script.startsWith("classpath:") ? script : "classpath:" + script;
            Resource resource = resourceLoader.getResource(location);
            if (!resource.isReadable()) {
                throw new BeanInitializationException(databaseName() + " initialization resource is not readable: " + script);
            }
            resources.add(resource);
        }
        if (resources.isEmpty()) {
            throw new BeanInitializationException(databaseName() + " init_script must identify at least one SQL resource.");
        }
        return resources;
    }

    protected void executeScripts(final Connection connection, final List<Resource> resources) throws Exception {
        boolean autoCommit = connection.getAutoCommit();
        try {
            connection.setAutoCommit(false);
            for (Resource resource : resources) {
                executeScript(connection, resource);
            }
        } finally {
            try {
                connection.rollback();
            } finally {
                connection.setAutoCommit(autoCommit);
            }
        }
    }

    protected final void executeScript(final Connection connection, final Resource resource) throws Exception {
        ScriptRunner runner = new ScriptRunner(connection);
        runner.setAutoCommit(false);
        runner.setStopOnError(true);
        runner.setLogWriter(null);
        runner.setErrorLogWriter(null);
        try (Reader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)) {
            runner.runScript(reader);
        }
    }

    protected final int readResult(final PreparedStatement statement) throws SQLException {
        try (ResultSet result = statement.executeQuery()) {
            if (!result.next()) {
                throw new SQLException("Database initialization check returned no result.");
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
        // JDBC exceptions may embed complete SQL and inserted credentials.
        return new BeanInitializationException(databaseName() + " automatic initialization failed (" + details
                + "). Check permissions and initialization scripts; partial DDL requires manual inspection.");
    }

    protected String markerTable() {
        return "shenyu_schema_init_in_progress";
    }

    protected String schemaDescription() {
        return "schema";
    }

    protected void validateEmptySchema(final Connection connection) throws SQLException {
        // Engines with schema-qualified bootstrap scripts validate their exact DDL target here.
    }

    protected abstract String databaseName();

    protected abstract String defaultScript();

    protected abstract List<String> existingObjects(Connection connection) throws SQLException;

    protected abstract AutoCloseable acquireLock(Connection connection) throws Exception;
}
