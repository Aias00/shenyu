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
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Initializes an empty PostgreSQL public schema before business beans use it.
 */
@Component
@ConditionalOnProperty(name = "shenyu.database.dialect", havingValue = "postgresql")
public final class PostgresqlDataSourceInitializer extends AbstractJdbcDataSourceInitializer {

    private static final String SUPPORTED_SCHEMA = "public";

    private static final int LOCK_POLL_MILLIS = 100;

    private static final int LOCK_HASH_LENGTH = 16;

    private static final int HEX_RADIX = 16;

    public PostgresqlDataSourceInitializer(final ObjectProvider<DataBaseProperties> properties, final ResourceLoader resources) {
        super(properties, resources);
    }

    @Override
    protected String databaseName() {
        return "PostgreSQL";
    }

    @Override
    protected String defaultScript() {
        return "sql-script/pg/create-table.sql";
    }

    @Override
    protected List<String> existingObjects(final Connection connection) throws SQLException {
        List<String> objects = new ArrayList<>();
        try (ResultSet tables = connection.getMetaData().getTables(connection.getCatalog(), connection.getSchema(), "%",
                new String[]{"TABLE", "VIEW", "MATERIALIZED VIEW", "FOREIGN TABLE", "SEQUENCE"})) {
            while (tables.next()) {
                objects.add(tables.getString("TABLE_NAME"));
            }
        }
        return objects;
    }

    @Override
    protected AutoCloseable acquireLock(final Connection connection) throws Exception {
        validateSchema(connection);
        long lockId = Long.parseUnsignedLong(DigestUtils.md5Hex(connection.getCatalog() + ":" + connection.getSchema()).substring(0, LOCK_HASH_LENGTH), HEX_RADIX);
        long started = System.nanoTime();
        try (PreparedStatement statement = connection.prepareStatement("SELECT pg_try_advisory_lock(?)")) {
            statement.setLong(1, lockId);
            while (!readLockResult(statement)) {
                if (System.nanoTime() - started >= TimeUnit.SECONDS.toNanos(LOCK_TIMEOUT_SECONDS)) {
                    throw new BeanInitializationException("Could not acquire the PostgreSQL initialization lock within " + LOCK_TIMEOUT_SECONDS + " seconds.");
                }
                try {
                    Thread.sleep(LOCK_POLL_MILLIS);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    throw new BeanInitializationException("Interrupted while waiting for the PostgreSQL initialization lock.");
                }
            }
        }
        return () -> releaseLock(connection, lockId);
    }

    private void validateSchema(final Connection connection) throws SQLException {
        if (StringUtils.isBlank(connection.getCatalog())) {
            throw new BeanInitializationException("A pre-created PostgreSQL database must be selected in the JDBC URL.");
        }
        if (StringUtils.isBlank(connection.getSchema())) {
            throw new BeanInitializationException("A pre-created PostgreSQL schema must be selected in JDBC configuration.");
        }
    }

    @Override
    protected void validateEmptySchema(final Connection connection) throws SQLException {
        // Non-empty custom schemas are preserved; fresh-install SQL explicitly targets public.
        if (!SUPPORTED_SCHEMA.equals(connection.getSchema())) {
            throw new BeanInitializationException("PostgreSQL automatic initialization requires the public schema; other selected schemas are not supported.");
        }
    }

    private void releaseLock(final Connection connection, final long lockId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT pg_advisory_unlock(?)")) {
            statement.setLong(1, lockId);
            if (!readLockResult(statement)) {
                throw new BeanInitializationException("Could not release the PostgreSQL initialization lock.");
            }
        }
    }

    private boolean readLockResult(final PreparedStatement statement) throws SQLException {
        try (ResultSet result = statement.executeQuery()) {
            if (!result.next()) {
                throw new SQLException("PostgreSQL initialization check returned no result.");
            }
            return result.getBoolean(1);
        }
    }
}
