# JDBC-selected database bootstrap

Status: confirmed by the internal operator's request to support PostgreSQL,
MySQL and Dameng with automatic dialect detection and first-install tables.

## Design

Reuse the tested MySQL DataSource lifecycle through a shared initializer base.
Each of the three engines supplies its own schema/object discovery and session
lock implementation. Existing MySQL class/marker behavior stays compatible.
H2 retains its existing opt-in behavior. No existing-schema migration is automatic.

The application selects the dialect, driver and default SQL from JDBC configuration.
Supported internal Admin runtimes bundle all three pure-Java drivers. Explicit
initialization disable and deliberate vendor/dialect overrides remain supported.
Dameng uses a distinct dialect and tested DM scripts while sharing the compatible
Oracle MyBatis statement family; it is not treated as a MySQL database.

## Contracts

- Database/user/schema creation and permissions remain operator-owned operations.
- Validate the exact schema targeted by bundled SQL before any DDL; in particular,
  bundled PostgreSQL SQL targets public and must not be run after checking some
  other schema. Unsupported schema selection fails before initialization.
- Acquire an engine-appropriate session lock before checking schema emptiness;
  commits inside scripts cannot release that lock. Acquisition is bounded.
- Any existing application object prevents fresh-install scripts from running.
  A retained in-progress marker instead blocks automatic retry after failure.
- Validate all SQL resources before creating the marker. Remove it only after
  all scripts and connection-state cleanup succeed. Preserve partial state on
  failure; do not drop/recreate existing data.
- Restore borrowed connection state and release locks/readers/statements/results.
  SQL and JDBC URL credentials must not be exposed by error messages or causes.
- Test native PostgreSQL/MySQL/DM behavior where an isolated engine is available.
  Report any unvalidated DM SQL/runtime assumptions rather than calling mocks
  or H2 compatibility mode a native DM validation.

## Tasks

- Share lifecycle logic without weakening the existing MySQL regression suite.
- Add PostgreSQL and Dameng initialization/locking adapters and regression tests.
- Package dialect-appropriate schema and normalized internal seed resources.
- Register DM JDBC/MyBatis/pagination support and bundle all required licenses.
- Verify empty first start, repeat start, existing objects, concurrency, failure
  marker/retry and actual Admin startup on the target database engines.
