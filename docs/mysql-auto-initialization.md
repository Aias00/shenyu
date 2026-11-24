# MySQL first-install initialization

Admin supports automatic schema initialization for a **pre-created, empty MySQL
database**. The MySQL account needs the privileges required by the selected SQL
scripts. Database creation, user creation and existing-database upgrades remain
operator-owned operations.

```yaml
shenyu:
  database:
    dialect: mysql
    init_enable: true
    init_script: sql-script/mysql/schema.sql
```

`init_enable: false` disables the initializer without opening a connection.
The MySQL profile defaults to the canonical schema above. Plain classpath paths,
`classpath:` paths and `file:` paths are supported; separate multiple scripts with
`;`. All resources are checked before any SQL executes.

The internal deployment template uses:

```yaml
shenyu:
  database:
    dialect: mysql
    init_enable: true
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
H2 initialization and the other supported SQL dialects keep their existing behavior.

The new behavior requires an Admin build containing `MysqlDataSourceInitializer`
and the packaged SQL resources. Previously published images are not changed by
editing YAML alone.

Verification: 27 targeted tests passed, including six tests against an isolated
MySQL 8 server and the failed-initialization/retry guard scenario. A newly packaged
Admin JAR also started against an empty MySQL database and preserved a sentinel
row on restart. Checkstyle, Admin RAT and release packaging passed. See the
[verification record](mysql-auto-initialization-verification.json) for scope,
commands, source hashes and the unpublished-image limitation.

## Published Admin image

`harbor.dap.local/middleware/shenyu-admin:2.7.3` now contains this initializer for
both linux/amd64 and linux/arm64. The architecture-specific 2.7.3 tags were updated
as well. Gateway images are unchanged, and no running server was restarted.
Pull the updated Admin image and recreate its container to apply it. If an older
external configuration still sets `init_enable: false`, change that explicitly
for empty-database initialization; an image update does not override that setting.
