# Internal exposure defaults

Status: confirmed by the internal operator's request in this workspace.

This policy applies to the internal `upgrade/unicom-2.7.3-SNAPSHOT` branch. It is
an internal distribution decision, not an upstream compatibility promise.

- Admin and Bootstrap runtime defaults and their checked-in deployment overlays
  deny Actuator access. Web discovery and Web/JMX endpoint exposure are disabled.
  The maximum endpoint access is `none`; an individual health opt-in does not
  reopen an endpoint while this ceiling is retained. Health details/components
  are never shown.
- Boot metrics and observations, Simple/Prometheus registry export and Boot
  tracing are disabled by default. Bootstrap's independent ShenYu metrics,
  tracing and AI/MCP invocation audit adapters are explicitly disabled too.
- Admin's generated OpenAPI and Swagger UI are disabled. Their paths, Actuator
  paths and alert ingestion are absent from Admin's anonymous whitelist.
- `/alert/report` has no controller mapping unless
  `shenyu.alert.report.enabled=true` is deliberately supplied. An explicit opt-in
  retains request validation and dispatch; it does not restore anonymous access.
- Failed stateless authentication and JWT verification log only fixed diagnostic
  messages, without submitted tokens, verification exception messages or their
  throwable payloads. Unauthorized responses remain HTTP 401.
- Existing login, embedded dashboard, password public-key transport, business
  routing, WebSocket synchronization and Admin configuration-change audit remain
  functional. General application logging is not disabled by this policy.
- Internal Compose uses local TCP listener checks on 9095/9195. These checks do
  not claim database or application readiness. The generic packaged Compose and
  Alpine images do not retain the former Actuator HTTP healthchecks; deployment
  operators must supply suitable probes.

Configuration remains deployment-owned. Intentionally replacing higher-priority
policy properties can change these defaults; publication must audit effective
environment variables, startup arguments and external configuration. In
particular, old Actuator healthchecks must be migrated with a new image rollout.

Verification exercises Boot endpoint/registry discovery from the shipped YAML,
alert-route absence and explicit opt-in, authentication failure log capture, and
local authenticated/anonymous HTTP requests against current runtime defaults.
