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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.BeanInitializationException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * MySQL initialization safety and lifecycle tests.
 */
class MysqlDataSourceInitializerTest {

    private DataBaseProperties properties;

    private ObjectProvider<DataBaseProperties> provider;

    private ResourceLoader resources;

    private DataSource dataSource;

    private Connection connection;

    private DatabaseMetaData metadata;

    private ResultSet tables;

    private PreparedStatement lock;

    private PreparedStatement release;

    private PreparedStatement restore;

    private Statement scriptStatement;

    private AtomicBoolean autoCommit;

    private MysqlDataSourceInitializer initializer;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() throws Exception {
        properties = new DataBaseProperties();
        properties.setInitEnable(true);
        provider = mock(ObjectProvider.class);
        when(provider.getObject()).thenReturn(properties);
        resources = mock(ResourceLoader.class);
        when(resources.getResource(anyString())).thenReturn(script("CREATE TABLE initialized (id INT);\nINSERT INTO initialized VALUES (1);\n"));
        dataSource = mock(DataSource.class);
        connection = mock(Connection.class);
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.getCatalog()).thenReturn("shenyu_test");
        metadata = mock(DatabaseMetaData.class);
        tables = mock(ResultSet.class);
        when(connection.getMetaData()).thenReturn(metadata);
        when(metadata.getTables(eq("shenyu_test"), eq(null), eq("%"), any(String[].class))).thenReturn(tables);
        lock = mock(PreparedStatement.class);
        release = mock(PreparedStatement.class);
        restore = mock(PreparedStatement.class);
        PreparedStatement foreignKeys = mock(PreparedStatement.class);
        when(connection.prepareStatement(contains("GET_LOCK"))).thenReturn(lock);
        when(connection.prepareStatement(contains("RELEASE_LOCK"))).thenReturn(release);
        when(connection.prepareStatement("SELECT @@SESSION.FOREIGN_KEY_CHECKS")).thenReturn(foreignKeys);
        when(connection.prepareStatement("SET SESSION FOREIGN_KEY_CHECKS = ?")).thenReturn(restore);
        when(lock.executeQuery()).thenAnswer(invocation -> value(1));
        when(release.executeQuery()).thenAnswer(invocation -> value(1));
        when(foreignKeys.executeQuery()).thenAnswer(invocation -> value(1));
        scriptStatement = mock(Statement.class);
        when(connection.createStatement()).thenReturn(scriptStatement);
        when(scriptStatement.getUpdateCount()).thenReturn(-1);
        autoCommit = new AtomicBoolean(true);
        when(connection.getAutoCommit()).thenAnswer(invocation -> autoCommit.get());
        doAnswer(invocation -> {
            autoCommit.set(invocation.getArgument(0));
            return null;
        }).when(connection).setAutoCommit(any(Boolean.class));
        initializer = new MysqlDataSourceInitializer(provider, resources);
    }

    @Test
    void disabledInitializationDoesNotConnect() {
        properties.setInitEnable(false);
        assertSame(dataSource, initializer.postProcessAfterInitialization(dataSource, "dataSource"));
        verifyNoInteractions(dataSource, resources);
    }

    @Test
    void ignoresOtherBeanTypes() {
        Object bean = new Object();
        assertSame(bean, initializer.postProcessAfterInitialization(bean, "otherBean"));
        verifyNoInteractions(provider, dataSource, resources);
    }

    @Test
    void existingTablesOrViewsSkipAllScripts() throws Exception {
        when(tables.next()).thenReturn(true, false);
        initializer.postProcessAfterInitialization(dataSource, "dataSource");
        verifyNoInteractions(resources, scriptStatement);
        verify(release).executeQuery();
        verify(connection).close();
        verify(connection, never()).commit();
    }

    @Test
    void emptyCatalogRunsDefaultScriptAndRestoresConnection() throws Exception {
        initializer.postProcessAfterInitialization(dataSource, "dataSource");
        verify(resources).getResource("classpath:sql-script/mysql/schema.sql");
        verify(scriptStatement, times(4)).execute(anyString());
        verify(connection).commit();
        verify(restore).setInt(1, 1);
        verify(release).executeQuery();
        verify(connection).close();
        assertTrue(autoCommit.get());
    }

    @Test
    void validatesAllResourcesBeforeExecutingSql() throws Exception {
        properties.setInitScript("one.sql; missing.sql");
        Resource missing = mock(Resource.class);
        when(resources.getResource("classpath:missing.sql")).thenReturn(missing);
        BeanInitializationException exception = assertThrows(BeanInitializationException.class,
                () -> initializer.postProcessAfterInitialization(dataSource, "dataSource"));
        assertTrue(exception.getMessage().contains("missing.sql"));
        verifyNoInteractions(scriptStatement);
        verify(release).executeQuery();
        verify(connection).close();
    }

    @Test
    void customClasspathAndFileScriptsRunInOrder() throws Exception {
        properties.setInitScript(" classpath:one.sql ; ; file:/tmp/two.sql ");
        when(resources.getResource("classpath:one.sql")).thenReturn(script("CREATE TABLE first_table (id INT);\n"));
        when(resources.getResource("file:/tmp/two.sql")).thenReturn(script("INSERT INTO first_table VALUES (1);\n"));
        initializer.postProcessAfterInitialization(dataSource, "dataSource");
        org.mockito.InOrder order = org.mockito.Mockito.inOrder(scriptStatement);
        order.verify(scriptStatement).execute(contains("CREATE TABLE first_table"));
        order.verify(scriptStatement).execute(contains("INSERT INTO first_table"));
    }

    @Test
    void sqlFailureStopsStartupWithoutExposingSqlOrCredentials() throws Exception {
        when(scriptStatement.execute(contains("INSERT"))).thenThrow(new SQLException("secret-input-must-not-be-logged", "42000", 1064));
        BeanInitializationException exception = assertThrows(BeanInitializationException.class,
                () -> initializer.postProcessAfterInitialization(dataSource, "dataSource"));
        assertFalse(exception.getMessage().contains("secret-input"));
        assertFalse(exception.getMessage().contains("INSERT"));
        assertTrue(exception.getMessage().contains("42000"));
        assertNull(exception.getCause());
        verify(restore).setInt(1, 1);
        verify(release).executeQuery();
        verify(connection).close();
        assertTrue(autoCommit.get());
    }

    @Test
    void lockTimeoutDoesNotRunSqlOrReleaseAnUnownedLock() throws Exception {
        when(lock.executeQuery()).thenAnswer(invocation -> value(0));
        assertThrows(BeanInitializationException.class,
                () -> initializer.postProcessAfterInitialization(dataSource, "dataSource"));
        verifyNoInteractions(metadata, resources, scriptStatement, release);
        verify(connection).close();
    }

    @Test
    void missingSelectedCatalogFailsWithoutTakingLock() throws Exception {
        when(connection.getCatalog()).thenReturn(null);
        assertThrows(BeanInitializationException.class,
                () -> initializer.postProcessAfterInitialization(dataSource, "dataSource"));
        verifyNoInteractions(lock, resources, scriptStatement);
        verify(connection).close();
    }

    @Test
    void incompleteInitializationMarkerBlocksAutomaticRetry() throws Exception {
        when(tables.next()).thenReturn(true, true, false);
        when(tables.getString("TABLE_NAME")).thenReturn("an_existing_table", "shenyu_mysql_init_in_progress");
        BeanInitializationException exception = assertThrows(BeanInitializationException.class,
                () -> initializer.postProcessAfterInitialization(dataSource, "dataSource"));
        assertTrue(exception.getMessage().contains("automatic retries are blocked"));
        verifyNoInteractions(resources, scriptStatement);
        verify(release).executeQuery();
        verify(connection).close();
    }

    @Test
    void doesNotRegisterForH2OrOtherDialects() {
        for (String dialect : new String[]{"h2", "postgresql", "oracle"}) {
            new ApplicationContextRunner().withUserConfiguration(MysqlDataSourceInitializer.class)
                    .withPropertyValues("shenyu.database.dialect=" + dialect)
                    .run(context -> assertThat(context).doesNotHaveBean(MysqlDataSourceInitializer.class));
        }
    }

    private Resource script(final String sql) {
        return new ByteArrayResource(sql.getBytes(StandardCharsets.UTF_8));
    }

    private ResultSet value(final int number) throws SQLException {
        ResultSet result = mock(ResultSet.class);
        when(result.next()).thenReturn(true);
        when(result.getInt(1)).thenReturn(number);
        return result;
    }
}
