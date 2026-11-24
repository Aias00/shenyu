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
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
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
 * Optional PostgreSQL tests using only fresh catalogs on an explicitly configured local test server.
 */
@EnabledIfEnvironmentVariable(named = "SHENYU_PG_INIT_TEST_URL", matches = ".+")
class PostgresqlDataSourceInitializerPostgresTest {

    private static final String CATALOG_PREFIX = "shenyu_pg_init_test_";

    private static final String CANONICAL_SCRIPTS = "sql-script/pg/create-table.sql;sql-script/pg/unicom-postgresql-fresh.sql";

    @TempDir
    private Path temporaryDirectory;

    private String serverUrl;

    private String catalogUrl;

    private String catalog;

    private String username;

    private String password;

    private boolean catalogCreated;

    @BeforeEach
    void createFreshCatalog() throws Exception {
        serverUrl = System.getenv("SHENYU_PG_INIT_TEST_URL");
        assertTrue(serverUrl.matches("jdbc:postgresql://(?:127\\.0\\.0\\.1|localhost):[0-9]+/postgres(?:\\?.*)?"),
                "The integration test URL must select a loopback PostgreSQL server using its postgres maintenance database");
        username = System.getenv().getOrDefault("SHENYU_PG_INIT_TEST_USER", "postgres");
        password = System.getenv("SHENYU_PG_INIT_TEST_PASSWORD");
        assertTrue(Objects.nonNull(password), "SHENYU_PG_INIT_TEST_PASSWORD must be supplied for the isolated test server");
        catalog = CATALOG_PREFIX + UUID.randomUUID().toString().replace("-", "");
        String[] parts = serverUrl.split("\\?", 2);
        String options = parts.length == 2 ? "?" + parts[1] : "";
        serverUrl = parts[0] + options;
        catalogUrl = parts[0].substring(0, parts[0].lastIndexOf('/') + 1) + catalog + options;
        try (Connection connection = DriverManager.getConnection(serverUrl, username, password);
                Statement statement = connection.createStatement()) {
            statement.execute("CREATE DATABASE \"" + catalog + "\"");
            catalogCreated = true;
        }
    }

    @AfterEach
    void removeOnlyOwnedCatalog() throws Exception {
        if (catalogCreated) {
            assertTrue(catalog.startsWith(CATALOG_PREFIX));
            assertTrue(catalog.matches(CATALOG_PREFIX + "[a-f0-9]{32}"));
            try (Connection connection = DriverManager.getConnection(serverUrl, username, password);
                    Statement statement = connection.createStatement()) {
                statement.execute("DROP DATABASE \"" + catalog + "\" WITH (FORCE)");
            }
        }
    }

    @Test
    void canonicalSchemaAndInternalSeedInitializeOnceWithoutResettingData() throws Exception {
        DataSource dataSource = dataSource();
        assertSame(dataSource, initializer(true, CANONICAL_SCRIPTS).postProcessAfterInitialization(dataSource, "dataSource"));
        assertEquals(3, number(dataSource, "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = 'public'"
                + " AND table_name IN ('plugin', 'namespace_plugin_rel', 'dashboard_user')"));
        assertEquals(1, number(dataSource, "SELECT COUNT(*) FROM plugin WHERE name = 'license'"));
        assertEquals(1, number(dataSource, "SELECT COUNT(*) FROM namespace_plugin_rel r JOIN plugin p ON p.id = r.plugin_id"
                + " WHERE p.name = 'license' AND r.enabled = 0"));
        assertEquals(0, number(dataSource, "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = 'public'"
                + " AND table_name = 'shenyu_schema_init_in_progress'"));
        final long pluginCount = number(dataSource, "SELECT COUNT(*) FROM plugin");
        execute(dataSource, "CREATE TABLE bootstrap_sentinel (id INT PRIMARY KEY, payload VARCHAR(64))",
                "INSERT INTO bootstrap_sentinel VALUES (1, 'keep-on-restart')");
        initializer(true, CANONICAL_SCRIPTS).postProcessAfterInitialization(dataSource, "dataSource");
        assertEquals("keep-on-restart", text(dataSource, "SELECT payload FROM bootstrap_sentinel WHERE id = 1"));
        assertEquals(pluginCount, number(dataSource, "SELECT COUNT(*) FROM plugin"));
    }

    @Test
    void existingTablePreservesRowsAndDoesNotResolveInitializationResources() throws Exception {
        DataSource dataSource = dataSource();
        execute(dataSource, "CREATE TABLE existing_data (id INT PRIMARY KEY, payload VARCHAR(64))",
                "INSERT INTO existing_data VALUES (1, 'untouched')");
        assertSame(dataSource, initializer(true, "classpath:must-not-be-read.sql")
                .postProcessAfterInitialization(dataSource, "dataSource"));
        assertEquals("untouched", text(dataSource, "SELECT payload FROM existing_data WHERE id = 1"));
        assertEquals(1, number(dataSource, "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = 'public'"));
    }

    @Test
    void existingViewAlsoPreventsInitialization() throws Exception {
        DataSource dataSource = dataSource();
        execute(dataSource, "CREATE VIEW existing_view AS SELECT 17 AS marker");
        assertSame(dataSource, initializer(true, "classpath:must-not-be-read.sql")
                .postProcessAfterInitialization(dataSource, "dataSource"));
        assertEquals(17, number(dataSource, "SELECT marker FROM existing_view"));
        assertEquals(1, number(dataSource, "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = 'public'"));
    }

    @Test
    void nonPublicSelectedSchemaFailsBeforeAnyDdl() throws Exception {
        DataSource dataSource = dataSource();
        execute(dataSource, "CREATE SCHEMA other_schema", "CREATE TABLE public.existing_data (id INT PRIMARY KEY)",
                "INSERT INTO public.existing_data VALUES (17)");
        try (Connection connection = dataSource.getConnection()) {
            connection.setSchema("other_schema");
            SingleConnectionDataSource selectedSchema = new SingleConnectionDataSource(connection, true);
            BeanInitializationException failure = assertThrows(BeanInitializationException.class,
                    () -> initializer(true, "classpath:must-not-be-read.sql").postProcessAfterInitialization(selectedSchema, "dataSource"));
            assertTrue(failure.getMessage().contains("public schema"));
            assertEquals(17, number(connection, "SELECT id FROM public.existing_data"));
            assertEquals(0, number(connection, "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = 'other_schema'"));
            assertEquals(0, number(connection, "SELECT COUNT(*) FROM pg_locks WHERE locktype = 'advisory' AND pid = pg_backend_pid()"));
        }
    }

    @Test
    void populatedCustomSchemaIsPreservedWithoutRunningPublicBootstrap() throws Exception {
        DataSource dataSource = dataSource();
        execute(dataSource, "CREATE SCHEMA other_schema", "CREATE TABLE other_schema.existing_data (id INT PRIMARY KEY)",
                "INSERT INTO other_schema.existing_data VALUES (17)");
        try (Connection connection = dataSource.getConnection()) {
            connection.setSchema("other_schema");
            SingleConnectionDataSource selectedSchema = new SingleConnectionDataSource(connection, true);
            initializer(true, "classpath:must-not-be-read.sql").postProcessAfterInitialization(selectedSchema, "dataSource");
            assertEquals(17, number(connection, "SELECT id FROM existing_data"));
            assertEquals(0, number(connection, "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = 'public'"));
        }
    }

    @Test
    void competingInitializersSerializeBeforeTheFirstDdl() throws Exception {
        DataSource dataSource = dataSource();
        String script = script("concurrent.sql", "SELECT pg_sleep(1);\nCREATE TABLE initialized_once (id INT PRIMARY KEY);\n"
                + "INSERT INTO initialized_once VALUES (1);\n");
        CyclicBarrier barrier = new CyclicBarrier(2);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Object> first = executor.submit(startup(dataSource, script, barrier));
            Future<Object> second = executor.submit(startup(dataSource, script, barrier));
            assertSame(dataSource, first.get(30, TimeUnit.SECONDS));
            assertSame(dataSource, second.get(30, TimeUnit.SECONDS));
            assertEquals(1, number(dataSource, "SELECT COUNT(*) FROM initialized_once"));
        } finally {
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(30, TimeUnit.SECONDS));
        }
    }

    @Test
    void sqlFailureStopsLaterStatementsAndRestoresConnectionAndLockState() throws Exception {
        DataSource dataSource = dataSource();
        String script = script("failure.sql", "CREATE TABLE preserved_after_failure (id INT PRIMARY KEY);\n"
                + "INSERT INTO preserved_after_failure VALUES (1);\n"
                + "INSERT INTO missing_table VALUES ('private-fixture-value');\n"
                + "CREATE TABLE must_not_run (id INT);\n");
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(true);
            SingleConnectionDataSource singleConnection = new SingleConnectionDataSource(connection, true);
            BeanInitializationException exception = assertThrows(BeanInitializationException.class,
                    () -> initializer(true, script).postProcessAfterInitialization(singleConnection, "dataSource"));
            assertFalse(exception.getMessage().contains("private-fixture-value"));
            assertFalse(exception.getMessage().contains("INSERT"));
            assertNull(exception.getCause());
            assertTrue(connection.getAutoCommit());
            assertEquals(0, number(connection, "SELECT COUNT(*) FROM pg_locks WHERE locktype = 'advisory' AND pid = pg_backend_pid()"));
            assertEquals(0, number(connection, "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = 'public'"
                    + " AND table_name IN ('must_not_run', 'preserved_after_failure')"));
            assertEquals(1, number(connection, "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = 'public'"
                    + " AND table_name = 'shenyu_schema_init_in_progress'"));
            BeanInitializationException retry = assertThrows(BeanInitializationException.class,
                    () -> initializer(true, script).postProcessAfterInitialization(singleConnection, "dataSource"));
            assertTrue(retry.getMessage().contains("automatic retries are blocked"));
            assertEquals(0, number(connection, "SELECT COUNT(*) FROM pg_locks WHERE locktype = 'advisory' AND pid = pg_backend_pid()"));
        }
    }

    @Test
    void disabledInitializationLeavesAnEmptyCatalogEmpty() throws Exception {
        DataSource dataSource = dataSource();
        assertSame(dataSource, initializer(false, CANONICAL_SCRIPTS).postProcessAfterInitialization(dataSource, "dataSource"));
        assertEquals(0, number(dataSource, "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = 'public'"));
    }

    private DataSource dataSource() {
        return new DriverManagerDataSource(catalogUrl, username, password);
    }

    @SuppressWarnings("unchecked")
    private PostgresqlDataSourceInitializer initializer(final boolean enabled, final String script) {
        DataBaseProperties properties = new DataBaseProperties();
        properties.setDialect("postgresql");
        properties.setInitEnable(enabled);
        properties.setInitScript(script);
        ObjectProvider<DataBaseProperties> provider = mock(ObjectProvider.class);
        when(provider.getObject()).thenReturn(properties);
        return new PostgresqlDataSourceInitializer(provider, new DefaultResourceLoader());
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
