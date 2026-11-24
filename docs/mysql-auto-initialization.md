# MySQL first-install initialization

For PostgreSQL and Dameng configuration and the shared initialization contract,
see [Multi-database first-install initialization](multi-database-auto-initialization.md).

Admin supports automatic schema initialization for a **pre-created, empty MySQL
database**. The MySQL account needs the privileges required by the selected SQL
scripts. Database creation, user creation and existing-database upgrades remain
operator-owned operations.

MySQL Connector/J 8.3.0 is bundled in the internal Admin runtime/distribution and
both architecture images. No driver bind mount is needed. Configure JDBC only:

```yaml
spring:
  datasource:
    url: jdbc:mysql://mysql:3306/shenyu?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai
    username: shenyu
    password: ${MYSQL_PASSWORD}
```

When `shenyu.database.dialect` is omitted or `auto`, Admin resolves it from the
JDBC URL after loading profile configuration and before evaluating database-specific
beans. Explicit dialects remain supported, including PostgreSQL-compatible vendor
overrides. MySQL empty-catalog initialization defaults to enabled; neither
`dialect: mysql` nor `init_enable: true` is required.

`shenyu.database.init_enable: false` remains an explicit opt-out and does not open
an initialization connection. The application defaults run the canonical schema
and the internal fresh-install metadata seed in order.
Plain classpath paths,
`classpath:` paths and `file:` paths are supported; separate multiple scripts with
`;`. All resources are checked before any SQL executes.

The built-in MySQL script list below needs no manual setting. It can also be
supplied explicitly when overriding initialization resources:

```yaml
shenyu:
  database:
    init_script: sql-script/mysql/schema.sql;sql-script/mysql/unicom-mysql-2.7.2-fresh.sql
```

Both resources are copied from their maintained files in `db/` into the Admin JAR
without filtering. The internal seed adds plugin/menu/permission metadata. It
contains example plugin settings such as Redis endpoints/passwords; configure
real site settings and credentials before enabling those business plugins. The
standard bootstrap account also comes from the selected seed; do not treat its
sample credentials as production credentials.

The initializer executes before the DataSource is supplied to business beans.
A MySQL named lock scoped to the current database serializes cooperating Admin
instances. The lock timeout is 60 seconds. After acquiring the lock, Admin checks
for **any table or view** in the selected database. A non-empty database is left
unchanged, even if a configured script is missing. Existing users, credentials,
plugins and routing data are not reset on restart.

SQL executes in order and stops at the first error. Startup fails rather than
continuing with a successful initialization status. Error reporting does not
include complete SQL statements, inserted values or chained SQL exceptions.
The connection's autocommit and foreign-key-check settings are restored and the
named lock is released before the connection is returned.

MySQL DDL cannot be rolled back as a unit. A failed first installation may leave
partially created tables. Before executing the scripts, Admin creates the reserved
`shenyu_mysql_init_in_progress` guard table, removing it only on success. A failed
or interrupted attempt leaves that guard in place, and subsequent enabled starts
fail instead of silently accepting a partial installation. Inspect and repair the
database before manually removing the guard, or recreate only a database known
to belong to that failed new installation. Custom scripts must remain in the
selected database and must not modify this reserved table. Do not use fresh-install SQL as
an upgrade script. Existing installations require the reviewed migration chain.

The existing MySQL Docker init-directory workflow remains valid. It populates an
empty data volume before Admin starts, so Admin's own initializer then skips it.
H2 keeps its existing opt-in initialization behavior. PostgreSQL and Dameng now
have their own JDBC-selected first-install initializers, described in the
[multi-database guide](multi-database-auto-initialization.md).

The new behavior requires an Admin build containing `MysqlDataSourceInitializer`
and the packaged SQL resources. Previously published images are not changed by
editing YAML alone.

Verification: 27 targeted tests passed, including six tests against an isolated
MySQL 8 server and the failed-initialization/retry guard scenario. A newly packaged
Admin JAR also started against an empty MySQL database and preserved a sentinel
row on restart. Checkstyle, Admin RAT and release packaging passed. See the
[verification record](mysql-auto-initialization-verification.json) for scope,
commands and source hashes.

## Published Admin image

`harbor.dap.local/middleware/shenyu-admin:2.7.3` now contains this initializer for
both linux/amd64 and linux/arm64. The architecture-specific 2.7.3 tags were updated
as well. Gateway images are unchanged, and no running server was restarted.
Pull the updated Admin image and recreate its container to apply it. If an older
external configuration still sets `init_enable: false`, change that explicitly
for empty-database initialization; an image update does not override that setting.

Latest bundled-driver/JDBC-default verification: [43 tests, self-contained distribution and JDBC-only cold start](mysql-jdbc-defaults-verification.json). This also covers the persistent-H2 opt-in regression and JDBC placeholder error redaction.

The current `middleware/shenyu-admin:2.7.3` multiarchitecture image includes Connector/J and JDBC-derived MySQL defaults. Pull and recreate the Admin container; remove the obsolete external driver bind mount. Explicit `init_enable: false` continues to disable initialization. The Gateway image was not changed.

The same tag now also bundles PostgreSQL and Dameng drivers and JDBC-selected
initialization. See the [three-database verification record](multi-database-bootstrap-verification.json).
