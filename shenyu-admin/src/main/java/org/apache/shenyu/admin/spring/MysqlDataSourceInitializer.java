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

import org.apache.commons.lang3.StringUtils;
import org.apache.shenyu.admin.config.properties.DataBaseProperties;
import org.apache.shenyu.common.utils.DigestUtils;
import org.springframework.beans.factory.BeanInitializationException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * MySQL empty-catalog initialization and connection-scoped locking.
 */
@Component
@ConditionalOnProperty(name = "shenyu.database.dialect", havingValue = "mysql")
public final class MysqlDataSourceInitializer extends AbstractJdbcDataSourceInitializer {

    private static final String ACQUIRE_LOCK_SQL = "SELECT GET_LOCK(?, ?)";

    private static final String RELEASE_LOCK_SQL = "SELECT RELEASE_LOCK(?)";

    private static final String FOREIGN_KEY_CHECKS_SQL = "SELECT @@SESSION.FOREIGN_KEY_CHECKS";

    private static final String RESTORE_FOREIGN_KEY_CHECKS_SQL = "SET SESSION FOREIGN_KEY_CHECKS = ?";

    public MysqlDataSourceInitializer(final ObjectProvider<DataBaseProperties> properties, final ResourceLoader resourceLoader) {
        super(properties, resourceLoader);
    }

    @Override
    protected String databaseName() {
        return "MySQL";
    }

    @Override
    protected String defaultScript() {
        return "sql-script/mysql/schema.sql";
    }

    @Override
    protected String schemaDescription() {
        return "catalog";
    }

    @Override
    protected String markerTable() {
        return "shenyu_mysql_init_in_progress";
    }

    @Override
    protected AutoCloseable acquireLock(final Connection connection) throws SQLException {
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
        return () -> {
            try (PreparedStatement statement = connection.prepareStatement(RELEASE_LOCK_SQL)) {
                statement.setString(1, lockName);
                if (readResult(statement) != 1) {
                    throw new BeanInitializationException("Could not release the MySQL initialization lock.");
                }
            }
        };
    }

    @Override
    protected List<String> existingObjects(final Connection connection) throws SQLException {
        List<String> names = new ArrayList<>();
        try (ResultSet tables = connection.getMetaData().getTables(connection.getCatalog(), null, "%", new String[]{"TABLE", "VIEW"})) {
            while (tables.next()) {
                names.add(tables.getString("TABLE_NAME"));
            }
        }
        return names;
    }

    @Override
    protected void executeScripts(final Connection connection, final List<Resource> resources) throws Exception {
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
}
