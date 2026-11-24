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

import org.apache.shenyu.admin.config.properties.DataBaseProperties;
import org.apache.shenyu.common.utils.DigestUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.BeanInitializationException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.io.ResourceLoader;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.AdditionalMatchers.aryEq;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * PostgreSQL schema boundary and session lock tests.
 */
class PostgresqlDataSourceInitializerTest {

    private Connection connection;

    private PreparedStatement lock;

    private PreparedStatement release;

    private PostgresqlDataSourceInitializer initializer;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() throws Exception {
        ObjectProvider<DataBaseProperties> provider = mock(ObjectProvider.class);
        initializer = new PostgresqlDataSourceInitializer(provider, mock(ResourceLoader.class));
        connection = mock(Connection.class);
        when(connection.getCatalog()).thenReturn("shenyu_test");
        when(connection.getSchema()).thenReturn("public");
        lock = mock(PreparedStatement.class);
        release = mock(PreparedStatement.class);
        when(connection.prepareStatement("SELECT pg_try_advisory_lock(?)")).thenReturn(lock);
        when(connection.prepareStatement("SELECT pg_advisory_unlock(?)")).thenReturn(release);
        when(lock.executeQuery()).thenAnswer(invocation -> value(true));
        when(release.executeQuery()).thenAnswer(invocation -> value(true));
    }

    @Test
    void usesCanonicalPostgresqlSchemaResource() {
        assertEquals("PostgreSQL", initializer.databaseName());
        assertEquals("sql-script/pg/create-table.sql", initializer.defaultScript());
    }

    @Test
    void rejectsEmptyNonPublicSchemaBeforeDdl() throws Exception {
        when(connection.getSchema()).thenReturn("custom_schema");
        BeanInitializationException failure = assertThrows(BeanInitializationException.class, () -> initializer.validateEmptySchema(connection));
        assertTrue(failure.getMessage().contains("public schema"));
        verifyNoInteractions(lock, release);
        verify(connection, never()).createStatement();
        verify(connection, never()).getMetaData();
    }

    @Test
    void rejectsMissingSelectedDatabaseBeforeTakingLock() throws Exception {
        when(connection.getCatalog()).thenReturn(null);
        assertThrows(BeanInitializationException.class, () -> initializer.acquireLock(connection));
        verifyNoInteractions(lock, release);
    }

    @Test
    void usesDatabaseAndSchemaIdentityForSessionLockAndRelease() throws Exception {
        long lockId = Long.parseUnsignedLong(DigestUtils.md5Hex("shenyu_test:public").substring(0, 16), 16);
        try (AutoCloseable ignored = initializer.acquireLock(connection)) {
            verify(lock).setLong(1, lockId);
            verifyNoInteractions(release);
        }
        verify(release).setLong(1, lockId);
        verify(release).executeQuery();
        verify(lock).close();
        verify(release).close();
    }

    @Test
    void retriesContendedLockWithoutOpeningAnotherSession() throws Exception {
        ResultSet busy = value(false);
        ResultSet acquired = value(true);
        when(lock.executeQuery()).thenReturn(busy, acquired);
        try (AutoCloseable ignored = initializer.acquireLock(connection)) {
            verify(lock, times(2)).executeQuery();
        }
        verify(release).executeQuery();
    }

    @Test
    void interruptedWaitPreservesInterruptAndDoesNotReleaseUnownedLock() throws Exception {
        when(lock.executeQuery()).thenAnswer(invocation -> value(false));
        Thread.currentThread().interrupt();
        try {
            assertThrows(BeanInitializationException.class, () -> initializer.acquireLock(connection));
            assertTrue(Thread.currentThread().isInterrupted());
            verifyNoInteractions(release);
            verify(lock).close();
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    void failedReleaseDoesNotSilentlyPass() throws Exception {
        when(release.executeQuery()).thenAnswer(invocation -> value(false));
        AutoCloseable acquired = initializer.acquireLock(connection);
        assertThrows(BeanInitializationException.class, acquired::close);
        verify(release).close();
    }

    @Test
    void inspectsAllSchemaObjectsThatCouldConflictWithBootstrap() throws Exception {
        DatabaseMetaData metadata = mock(DatabaseMetaData.class);
        ResultSet objects = mock(ResultSet.class);
        when(connection.getMetaData()).thenReturn(metadata);
        when(metadata.getTables(eq("shenyu_test"), eq("public"), eq("%"),
                aryEq(new String[]{"TABLE", "VIEW", "MATERIALIZED VIEW", "FOREIGN TABLE", "SEQUENCE"}))).thenReturn(objects);
        when(objects.next()).thenReturn(true, true, false);
        when(objects.getString("TABLE_NAME")).thenReturn("existing_view", "existing_sequence");
        assertEquals(Arrays.asList("existing_view", "existing_sequence"), initializer.existingObjects(connection));
        verify(objects).close();
    }

    @Test
    void doesNotRegisterForOtherDialects() {
        for (String dialect : new String[]{"h2", "mysql", "oracle", "dameng"}) {
            new ApplicationContextRunner().withUserConfiguration(PostgresqlDataSourceInitializer.class)
                    .withPropertyValues("shenyu.database.dialect=" + dialect)
                    .run(context -> assertThat(context).doesNotHaveBean(PostgresqlDataSourceInitializer.class));
        }
    }

    private ResultSet value(final boolean value) throws SQLException {
        ResultSet result = mock(ResultSet.class);
        when(result.next()).thenReturn(true);
        when(result.getBoolean(1)).thenReturn(value);
        return result;
    }
}
