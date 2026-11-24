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
import org.springframework.beans.factory.BeanInitializationException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Initializes a dedicated empty Dameng schema with a commit-independent DBMS lock.
 */
@Component
@ConditionalOnProperty(name = "shenyu.database.dialect", havingValue = "dameng")
public final class DamengDataSourceInitializer extends AbstractJdbcDataSourceInitializer {

    private static final int MAX_LOCK_ID = 1073741823;

    private static final String CURRENT_SCHEMA_SQL = "SELECT SYS_CONTEXT('USERENV','CURRENT_SCHEMA') FROM DUAL";

    private static final String ACQUIRE_LOCK_SQL = "BEGIN ? := SYS.DBMS_LOCK.REQUEST(?, SYS.DBMS_LOCK.X_MODE, ?, FALSE); END;";

    private static final String RELEASE_LOCK_SQL = "BEGIN ? := SYS.DBMS_LOCK.RELEASE(?); END;";

    public DamengDataSourceInitializer(final ObjectProvider<DataBaseProperties> properties, final ResourceLoader resources) {
        super(properties, resources);
    }

    @Override
    protected String databaseName() {
        return "Dameng";
    }

    @Override
    protected String defaultScript() {
        return "sql-script/dm/schema.sql";
    }

    @Override
    protected AutoCloseable acquireLock(final Connection connection) throws SQLException {
        String schema = currentSchema(connection);
        if (List.of("SYS", "SYSDBA", "SYSAUDITOR", "SYSSSO", "SYSTEM").stream().anyMatch(schema::equalsIgnoreCase)) {
            throw new BeanInitializationException("Dameng initialization requires a dedicated application schema, not a system schema.");
        }
        int lockId = schema.hashCode() & MAX_LOCK_ID;
        try (CallableStatement statement = connection.prepareCall(ACQUIRE_LOCK_SQL)) {
            statement.registerOutParameter(1, Types.INTEGER);
            statement.setInt(2, lockId);
            statement.setInt(3, LOCK_TIMEOUT_SECONDS);
            statement.execute();
            if (statement.getInt(1) != 0) {
                throw new BeanInitializationException("Could not acquire the Dameng initialization lock within " + LOCK_TIMEOUT_SECONDS + " seconds.");
            }
        } catch (SQLException exception) {
            throw new BeanInitializationException("Dameng initialization requires an installed SYS.DBMS_LOCK package and application EXECUTE permission.");
        }
        return () -> releaseLock(connection, lockId);
    }

    @Override
    protected List<String> existingObjects(final Connection connection) throws SQLException {
        String schema = currentSchema(connection);
        List<String> names = new ArrayList<>();
        String sql = "SELECT OBJECT_NAME FROM ALL_OBJECTS WHERE OWNER = ? AND OBJECT_TYPE IN ('TABLE','VIEW','SEQUENCE','SYNONYM','MATERIALIZED VIEW')";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    names.add(result.getString(1));
                }
            }
        }
        return names;
    }

    private String currentSchema(final Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(CURRENT_SCHEMA_SQL);
                ResultSet result = statement.executeQuery()) {
            if (!result.next() || StringUtils.isBlank(result.getString(1))) {
                throw new BeanInitializationException("A pre-created Dameng application schema must be selected in JDBC configuration.");
            }
            return result.getString(1);
        }
    }

    private void releaseLock(final Connection connection, final int lockId) throws SQLException {
        try (CallableStatement statement = connection.prepareCall(RELEASE_LOCK_SQL)) {
            statement.registerOutParameter(1, Types.INTEGER);
            statement.setInt(2, lockId);
            statement.execute();
            if (statement.getInt(1) != 0) {
                throw new BeanInitializationException("Could not release the Dameng initialization lock.");
            }
        }
    }
}
