# Multi-database first-install initialization

The internal Admin supports PostgreSQL, MySQL and Dameng with JDBC-selected
dialects and automatic first-install tables. Provide the datasource URL, username
and password; `shenyu.database.dialect`, `init_enable: true` and a driver class
are not required. The database, application user and target schema must already
exist, and the account must have the privileges needed by the initialization SQL.
Admin does not create a database or user, or migrate an existing installation.

The Admin runtime/distribution declares these bundled JDBC drivers:

| Database | JDBC URL prefix | Driver | Version |
| --- | --- | --- | --- |
| MySQL | `jdbc:mysql:` | MySQL Connector/J | 8.3.0 |
| PostgreSQL | `jdbc:postgresql:` | PostgreSQL JDBC | 42.7.11 |
| Dameng | `jdbc:dm:` | `com.dameng:DmJdbcDriver18` | 8.1.3.140 |

The JDBC drivers are pure Java and can be used by both AMD64 and ARM64 Admin
runtimes. They do not require an external driver bind mount. These changes require
a newly built Admin runtime; editing configuration does not update an older image.
Gateway does not connect to these databases and needs no datasource configuration.

## Datasource examples

Use one of the following datasource sections in the external Admin configuration.
The supplied JDBC URL determines the database even when using the default
application profile. Keep the normal Admin JWT and synchronization credentials
configured separately.

MySQL, using a pre-created empty `shenyu` database:

```yaml
spring:
  datasource:
    url: jdbc:mysql://mysql:3306/shenyu?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai
    username: shenyu
    password: ${MYSQL_PASSWORD}
```

PostgreSQL, using the `public` schema of a pre-created `shenyu` database:

```yaml
spring:
  datasource:
    url: jdbc:postgresql://postgres:5432/shenyu?currentSchema=public
    username: shenyu
    password: ${POSTGRES_PASSWORD}
```

Dameng, using the schema belonging to the pre-created application user `SHENYU`:

```yaml
spring:
  datasource:
    url: jdbc:dm://dameng:5236
    username: SHENYU
    password: ${DAMENG_PASSWORD}
```

Remove obsolete explicit driver/dialect settings when switching engines. Custom
pool SQL must also match the selected engine; a MySQL-specific `SET NAMES` must
not be retained for PostgreSQL or Dameng. Explicit dialects remain supported;
`dm` is normalized to `dameng`.

## Database prerequisites

PostgreSQL initialization checks the selected schema. The bundled DDL explicitly
targets `public`, so a fresh installation must select an existing, empty `public`
schema and have permission to create its tables, indexes and sequences. An empty
custom schema fails before DDL. An existing populated custom schema is preserved
and initialization is skipped; this does not change the search path or migrate it.

Dameng initialization requires a dedicated application schema. It refuses
`SYS`, `SYSDBA`, `SYSAUDITOR`, `SYSSSO` and `SYSTEM`; do not use a system account
as the Admin datasource. The tested application user has the `RESOURCE` role
for schema objects and `EXECUTE ON SYS.DBMS_LOCK` for the initialization lock.
A DBA must provision the user/schema and grant these privileges before startup.

The Dameng `SYS.DBMS_LOCK` system package must be installed. A DBA can check it
using `SF_CHECK_SYSTEM_PACKAGE('DBMS_LOCK')` and provision it using the database's
system-package administration procedure if absent. Admin does not install system
packages or grant itself privileges. Missing lock-package access fails startup
before initialization SQL runs. The lock uses `release_on_commit = FALSE`, so
commits in the scripts do not release it. Native Dameng validation does not
require the JDBC `compatibleMode=oracle` option; it is not added by Admin.

For Dameng, Admin also defaults `spring.integration.jdbc.initialize-schema` to
`never`. ShenYu's own SQL creates `SHENYU_LOCK`; this avoids Spring Boot trying
to detect Dameng for its separate `INT_*` schema. An explicit Spring Integration
initialization setting is preserved. See Spring Boot's
[property reference](https://docs.spring.io/spring-boot/appendix/application-properties/).

MySQL requires privileges for creating and populating the selected database's
tables and indexes, as described in the [MySQL guide](mysql-auto-initialization.md).

## Initialization and restart behavior

For these three dialects, an omitted `init_enable` defaults to `true`. An explicit
disable remains effective and opens no initialization connection:

```yaml
shenyu:
  database:
    init_enable: false
```

The initializer runs before business beans receive the DataSource. It obtains a
database/schema-scoped session lock, with a 60-second acquisition limit, and then
checks for existing objects. MySQL checks tables/views; PostgreSQL also checks
materialized views, foreign tables and sequences; Dameng also checks sequences,
synonyms and materialized views. Any such existing object makes Admin skip the
fresh-install SQL. Restarting an initialized installation preserves its users,
credentials, plugin settings and routes.

On an empty target, Admin validates all configured SQL resources, creates a guard
table and executes the schema followed by the internal fresh-install seed:

| Database | Default script order |
| --- | --- |
| MySQL | `sql-script/mysql/schema.sql`; `sql-script/mysql/unicom-mysql-2.7.2-fresh.sql` |
| PostgreSQL | `sql-script/pg/create-table.sql`; `sql-script/pg/unicom-postgresql-fresh.sql` |
| Dameng | `sql-script/dm/schema.sql`; `sql-script/dm/unicom-dm-fresh.sql` |

The resources are packaged from the maintained files in `db/`. The internal seed
adds plugin/menu/permission metadata and leaves namespace plugin flags disabled.
Review sample plugin endpoints, credentials and the seeded bootstrap account
before enabling plugins or exposing the installation.

SQL stops on the first error and startup fails. A failed or interrupted attempt
can leave partial state; it retains `shenyu_mysql_init_in_progress` for MySQL or
`shenyu_schema_init_in_progress` for PostgreSQL/Dameng. A retained guard blocks
subsequent enabled starts, even when other objects exist. Inspect and repair that
failed installation before manually removing its guard, or recreate only a target
known to belong to the failed new installation. Admin does not automatically drop
objects, retry a partial schema or run upgrade scripts on an existing schema.

Custom `shenyu.database.init_script` lists remain supported, with `;` separating
classpath or `file:` resources. Scripts must stay in the selected schema/database
and leave the reserved guard untouched. Connection state is restored and session
locks are released before returning the connection. Initialization failures do
not include raw SQL, inserted values or chained JDBC exceptions in their messages.
H2 retains its previous opt-in initialization behavior.

## Verification scope

The targeted Maven checks passed 93 distinct tests with no failures, errors or
skips: 72 final unit/configuration tests and 21 native database tests. The native
checks include six MySQL 8 tests, eight PostgreSQL 16 tests and seven Dameng
8.1.3.26 tests, using isolated test databases/users. Native checks
cover complete schema/seed initialization, repeat initialization, existing-object
preservation, concurrent initialization and failed-install guard/retry behavior.
The remaining tests cover JDBC inference/defaults, SQL adapters and configuration
regressions. The complete Admin distribution also passed JDBC-only cold start,
authenticated reads, pagination, namespace writes, audit writes/reads and restart
preservation on all three engines. Checkstyle and Admin/distribution RAT passed.
The root RAT check reports 12 pre-existing unrelated unapproved files; these
were left unchanged. See the [verification record](multi-database-bootstrap-verification.json)
for exact scope, commands, source hashes and image-release results.

## Published Admin image

`harbor.dap.local/middleware/shenyu-admin:2.7.3` includes all three drivers and
initializers for `linux/amd64` and `linux/arm64`, using a single multiarchitecture
tag. Pull the updated image and recreate the Admin container to apply it:

```bash
docker pull harbor.dap.local/middleware/shenyu-admin:2.7.3
```

The architecture-specific `2.7.3-amd64` and `2.7.3-arm64` tags were updated too.
The Gateway image is unchanged. Publication did not restart any running service.
Existing explicit `init_enable: false` remains effective after an image update.
