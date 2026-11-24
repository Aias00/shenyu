# Safe MySQL bootstrap

Status: confirmed by the internal operator's request to support MySQL automatic
initialization in this workspace. This is a local implementation contract; no
upstream proposal, review approval or merge readiness is claimed.

## Design and scope

Admin initializes a pre-created, empty MySQL catalog through its actual DataSource
before that bean reaches MyBatis and application startup runners. It reuses
`shenyu.database.init_enable` and the semicolon-separated `init_script` setting.
An environment postprocessor infers an omitted/auto dialect from the JDBC URL
before database-specific bean conditions. Explicit dialect/vendor overrides
remain supported. MySQL empty-catalog initialization defaults to enabled; an explicit
false setting still opts out. H2 does not receive an implicit initialization flag
or script, preserving its previous opt-in behavior. Existing H2 profiles and other dialects'
initialization mechanisms remain supported. No automatic version migration is added.

The existing Connector/J 8.3.0 dependency is runtime-scoped in Admin only, so the
custom distribution and both architecture images include the driver and its
license material. Other modules retain the parent dependency-management scope.

The default MySQL profile uses the maintained `db/init/mysql/schema.sql`, copied
without filtering into the Admin JAR. The internal deployment template additionally
uses the existing fresh-install internal metadata seed. These are first-install
scripts, not upgrade scripts. Seeded business plugin configuration still needs
site-specific Redis, authorization and backend settings.

## Observable requirements

- When initialization is disabled, the initializer does not open a connection.
- JDBC-only MySQL configuration infers the dialect and enables empty-catalog
  initialization without separate dialect/init flags or an external driver JAR.
- When enabled for MySQL, a selected database must already exist and the account
  must have the required schema/data privileges.
- A server-side named lock derived from the current catalog serializes cooperating
  Admin instances. Lock acquisition has a bounded timeout; failure aborts startup.
- Under that lock, any existing table or view prevents all initialization scripts
  from running. Restarts do not reset users, credentials or routing configuration.
- All configured resources must be readable before any script executes. Plain
  classpath locations, `classpath:` and `file:` locations are supported.
- On an empty catalog, scripts run in order and stop on the first SQL error.
  Failure aborts startup. SQL text and credentials are not included in failure
  logs/exceptions emitted by this initializer.
- After resource validation, an empty catalog receives the
  `shenyu_mysql_init_in_progress` guard table. It is removed only after successful
  script execution and connection-state restoration. If initialization fails or
  the process stops, subsequent enabled starts detect the guard and fail rather
  than mistaking partial DDL for a valid existing database.
- Connections, readers, statements and result sets are closed; named locks are
  released and connection autocommit/foreign-key-check state is restored.
- MySQL DDL is not transactionally reversible. Partial failure is not repaired or
  dropped automatically. Guarded incomplete catalogs require manual inspection
  and repair before the guard can be removed; unguarded existing catalogs remain
  untouched. Configured SQL must remain in the selected database and must not
  alter the reserved guard table.
- Existing MySQL container init-directory installations remain supported: their
  populated catalogs are skipped by Admin.

## Implementation and verification tasks

- [x] Add the MySQL-only DataSource initialization hook, empty-catalog guard, lock and
  failure cleanup.
- [x] Package canonical SQL resources; configure the MySQL and internal profiles and
  document first installation versus migration.
- [x] Exercise disabled/non-MySQL behavior, existing tables/views, SQL failure,
  missing resources and cleanup with targeted tests.
- [x] Verify the actual maintained schema and internal seed against an isolated
  MySQL instance, including restart data preservation and competing initializers.

Evidence: `docs/mysql-auto-initialization-verification.json` records 27 passing
tests, real Admin startup/restart, packaging and license/style checks. Image
publication is recorded separately from these isolated database checks.
