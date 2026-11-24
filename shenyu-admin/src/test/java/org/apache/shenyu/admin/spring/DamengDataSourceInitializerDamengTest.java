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
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.BeanInitializationException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Optional native Dameng tests using only test-owned users on an isolated local server.
 */
@EnabledIfEnvironmentVariable(named = "SHENYU_DM_INIT_TEST_URL", matches = ".+")
class DamengDataSourceInitializerDamengTest {

    private static final String USER_PREFIX = "SHENYU_DM_TST_";

    private static final String CANONICAL_SCRIPTS = "sql-script/dm/schema.sql;sql-script/dm/unicom-dm-fresh.sql";

    private static final int MAX_LOCK_ID = 1073741823;

    @TempDir
    private Path temporaryDirectory;

    private String serverUrl;

    private String administrator;

    private String administratorPassword;

    private String applicationUser;

    private String applicationPassword;

    private boolean userCreated;

    @BeforeEach
    void createOwnedUser() throws Exception {
        Class.forName("dm.jdbc.driver.DmDriver");
        serverUrl = System.getenv("SHENYU_DM_INIT_TEST_URL");
        assertTrue(serverUrl.matches("jdbc:dm://(?:127\\.0\\.0\\.1|localhost):[0-9]+"),
                "The integration test URL must select a loopback Dameng server without a schema or URL parameters");
        administrator = System.getenv().getOrDefault("SHENYU_DM_INIT_TEST_USER", "SYSDBA");
        administratorPassword = System.getenv("SHENYU_DM_INIT_TEST_PASSWORD");
        assertTrue(Objects.nonNull(administratorPassword), "SHENYU_DM_INIT_TEST_PASSWORD must be supplied for the isolated test server");
        applicationUser = USER_PREFIX + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT);
        applicationPassword = "Init_" + UUID.randomUUID().toString().replace("-", "") + "!9a";
        try (Connection connection = DriverManager.getConnection(serverUrl, administrator, administratorPassword);
                Statement statement = connection.createStatement()) {
            statement.execute("CREATE USER " + applicationUser + " IDENTIFIED BY \"" + applicationPassword + "\"");
            userCreated = true;
            statement.execute("GRANT RESOURCE TO " + applicationUser);
            statement.execute("GRANT EXECUTE ON SYS.DBMS_LOCK TO " + applicationUser);
        }
    }

    @AfterEach
    void removeOnlyOwnedUser() throws Exception {
        if (userCreated) {
            assertTrue(applicationUser.matches(USER_PREFIX + "[A-F0-9]{8}"));
            try (Connection connection = DriverManager.getConnection(serverUrl, administrator, administratorPassword);
                    Statement statement = connection.createStatement()) {
                statement.execute("DROP USER " + applicationUser + " CASCADE");
            }
        }
    }

    @Test
    void canonicalSchemaAndInternalSeedInitializeOnceWithoutResettingData() throws Exception {
        DataSource dataSource = dataSource();
        assertSame(dataSource, initializer(true, CANONICAL_SCRIPTS).postProcessAfterInitialization(dataSource, "dataSource"));
        assertEquals(3, number(dataSource, "SELECT COUNT(*) FROM USER_TABLES"
                + " WHERE TABLE_NAME IN ('PLUGIN', 'NAMESPACE_PLUGIN_REL', 'DASHBOARD_USER')"));
        assertTrue(number(dataSource, "SELECT COUNT(*) FROM dashboard_user") > 0);
        assertEquals(1, number(dataSource, "SELECT COUNT(*) FROM plugin WHERE name = 'license'"));
        assertEquals(1, number(dataSource, "SELECT COUNT(*) FROM namespace_plugin_rel r JOIN plugin p ON p.id = r.plugin_id"
                + " WHERE p.name = 'license' AND r.enabled = 0"));
        assertEquals(0, number(dataSource, "SELECT COUNT(*) FROM USER_TABLES WHERE TABLE_NAME = 'SHENYU_SCHEMA_INIT_IN_PROGRESS'"));
        final long pluginCount = number(dataSource, "SELECT COUNT(*) FROM plugin");
        execute(dataSource, "CREATE TABLE bootstrap_sentinel (id INT PRIMARY KEY, payload VARCHAR(64))",
                "INSERT INTO bootstrap_sentinel VALUES (1, 'keep-on-restart')");
        initializer(true, CANONICAL_SCRIPTS).postProcessAfterInitialization(dataSource, "dataSource");
        assertEquals("keep-on-restart", text(dataSource, "SELECT payload FROM bootstrap_sentinel WHERE id = 1"));
        assertEquals(pluginCount, number(dataSource, "SELECT COUNT(*) FROM plugin"));
        assertLockAvailable();
    }

    @Test
    void existingTablePreservesRowsWithoutResolvingScripts() throws Exception {
        DataSource dataSource = dataSource();
        execute(dataSource, "CREATE TABLE existing_data (id INT PRIMARY KEY, payload VARCHAR(64))",
                "INSERT INTO existing_data VALUES (1, 'untouched')");
        assertSame(dataSource, initializer(true, "classpath:must-not-be-read.sql").postProcessAfterInitialization(dataSource, "dataSource"));
        assertEquals("untouched", text(dataSource, "SELECT payload FROM existing_data WHERE id = 1"));
        assertEquals(1, number(dataSource, "SELECT COUNT(*) FROM USER_TABLES"));
        assertLockAvailable();
    }

    @Test
    void existingViewPreventsInitialization() throws Exception {
        DataSource dataSource = dataSource();
        execute(dataSource, "CREATE VIEW existing_view AS SELECT 17 AS marker FROM DUAL");
        assertSame(dataSource, initializer(true, "classpath:must-not-be-read.sql").postProcessAfterInitialization(dataSource, "dataSource"));
        assertEquals(17, number(dataSource, "SELECT marker FROM existing_view"));
        assertEquals(0, number(dataSource, "SELECT COUNT(*) FROM USER_TABLES"));
        assertLockAvailable();
    }

    @Test
    void existingSequencePreventsInitialization() throws Exception {
        DataSource dataSource = dataSource();
        execute(dataSource, "CREATE SEQUENCE existing_sequence START WITH 17");
        assertSame(dataSource, initializer(true, "classpath:must-not-be-read.sql").postProcessAfterInitialization(dataSource, "dataSource"));
        assertEquals(17, number(dataSource, "SELECT existing_sequence.NEXTVAL FROM DUAL"));
        assertEquals(0, number(dataSource, "SELECT COUNT(*) FROM USER_TABLES"));
        assertLockAvailable();
    }

    @Test
    void competingInitializersRunDdlAndSeedOnce() throws Exception {
        DataSource dataSource = dataSource();
        String script = script("concurrent.sql", "CREATE TABLE initialized_once (id INT PRIMARY KEY);\nINSERT INTO initialized_once VALUES (1);\n");
        CyclicBarrier barrier = new CyclicBarrier(2);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Object> first = executor.submit(startup(dataSource, script, barrier));
            Future<Object> second = executor.submit(startup(dataSource, script, barrier));
            assertSame(dataSource, first.get(30, TimeUnit.SECONDS));
            assertSame(dataSource, second.get(30, TimeUnit.SECONDS));
            assertEquals(1, number(dataSource, "SELECT COUNT(*) FROM initialized_once"));
            assertLockAvailable();
        } finally {
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(30, TimeUnit.SECONDS));
        }
    }

    @Test
    void failureLeavesMarkerBlocksRetryAndReleasesSessionLock() throws Exception {
        DataSource dataSource = dataSource();
        String script = script("failure.sql", "CREATE TABLE preserved_after_failure (id INT PRIMARY KEY);\n"
                + "INSERT INTO preserved_after_failure VALUES (1);\n"
                + "INSERT INTO missing_table VALUES ('private-fixture-value');\n"
                + "CREATE TABLE must_not_run (id INT);\n");
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(true);
            SingleConnectionDataSource singleConnection = new SingleConnectionDataSource(connection, true);
            BeanInitializationException failure = assertThrows(BeanInitializationException.class,
                    () -> initializer(true, script).postProcessAfterInitialization(singleConnection, "dataSource"));
            assertFalse(failure.getMessage().contains("private-fixture-value"));
            assertFalse(failure.getMessage().contains("INSERT"));
            assertNull(failure.getCause());
            assertTrue(connection.getAutoCommit());
            assertEquals(1, number(connection, "SELECT COUNT(*) FROM USER_TABLES WHERE TABLE_NAME = 'SHENYU_SCHEMA_INIT_IN_PROGRESS'"));
            assertEquals(0, number(connection, "SELECT COUNT(*) FROM USER_TABLES WHERE TABLE_NAME = 'MUST_NOT_RUN'"));
            assertLockAvailable();
            BeanInitializationException retry = assertThrows(BeanInitializationException.class,
                    () -> initializer(true, script).postProcessAfterInitialization(singleConnection, "dataSource"));
            assertTrue(retry.getMessage().contains("automatic retries are blocked"));
            assertLockAvailable();
        }
    }

    @Test
    void disabledInitializationLeavesEmptySchemaUntouched() throws Exception {
        DataSource dataSource = dataSource();
        assertSame(dataSource, initializer(false, CANONICAL_SCRIPTS).postProcessAfterInitialization(dataSource, "dataSource"));
        assertEquals(0, number(dataSource, "SELECT COUNT(*) FROM USER_OBJECTS"));
    }

    private void assertLockAvailable() throws SQLException {
        int lockId = applicationUser.hashCode() & MAX_LOCK_ID;
        try (Connection connection = dataSource().getConnection();
                CallableStatement acquire = connection.prepareCall("BEGIN ? := SYS.DBMS_LOCK.REQUEST(?, SYS.DBMS_LOCK.X_MODE, 0, FALSE); END;")) {
            acquire.registerOutParameter(1, Types.INTEGER);
            acquire.setInt(2, lockId);
            acquire.execute();
            assertEquals(0, acquire.getInt(1), "An independent application session must be able to acquire the released bootstrap lock");
            try (CallableStatement release = connection.prepareCall("BEGIN ? := SYS.DBMS_LOCK.RELEASE(?); END;")) {
                release.registerOutParameter(1, Types.INTEGER);
                release.setInt(2, lockId);
                release.execute();
                assertEquals(0, release.getInt(1));
            }
        }
    }

    private DataSource dataSource() {
        return new DriverManagerDataSource(serverUrl, applicationUser, applicationPassword);
    }

    @SuppressWarnings("unchecked")
    private DamengDataSourceInitializer initializer(final boolean enabled, final String script) {
        DataBaseProperties properties = new DataBaseProperties();
        properties.setDialect("dameng");
        properties.setInitEnable(enabled);
        properties.setInitScript(script);
        ObjectProvider<DataBaseProperties> provider = mock(ObjectProvider.class);
        when(provider.getObject()).thenReturn(properties);
        return new DamengDataSourceInitializer(provider, new DefaultResourceLoader());
    }

    private Callable<Object> startup(final DataSource dataSource, final String script, final CyclicBarrier barrier) {
        return () -> {
            barrier.await(10, TimeUnit.SECONDS);
            return initializer(true, script).postProcessAfterInitialization(dataSource, "dataSource");
        };
    }

    private String script(final String name, final String sql) throws Exception {
        Path path = temporaryDirectory.resolve(name);
        Files.writeString(path, sql, StandardCharsets.UTF_8);
        return path.toUri().toString();
    }

    private void execute(final DataSource dataSource, final String... statements) throws SQLException {
        try (Connection connection = dataSource.getConnection();
                Statement statement = connection.createStatement()) {
            for (String sql : statements) {
                statement.execute(sql);
            }
        }
    }

    private long number(final DataSource dataSource, final String sql) throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            return number(connection, sql);
        }
    }

    private long number(final Connection connection, final String sql) throws SQLException {
        try (Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(sql)) {
            assertTrue(result.next());
            return result.getLong(1);
        }
    }

    private String text(final DataSource dataSource, final String sql) throws SQLException {
        try (Connection connection = dataSource.getConnection();
                Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(sql)) {
            assertTrue(result.next());
            return result.getString(1);
        }
    }
}
