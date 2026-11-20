# 内部分支接口与观测关闭策略

内部默认关闭 Admin / Gateway Actuator、公开 Swagger/OpenAPI、Gateway 专用 Prometheus、Tracing/OTLP 和 AI/MCP 调用审计。Admin 的告警接收路由默认不注册；相关接口也已移出匿名白名单。

配置分布在两个应用的主 `application.yml` 和 `deploy/unicom-272/config/` 部署 overlay。当前 Boot 3.5 使用 `management.endpoints.access.default/max-permitted: none`，同时关闭 Web 发现页、Web/JMX 暴露、health 明细以及 Boot 指标、observation 和导出器。未同时配置互斥的旧 `enabled-by-default` 属性。

`shenyu.alert.report.enabled` 默认 false。显式开启时仍需通过 Admin 原有鉴权，不会恢复匿名白名单。登录、控制台静态资源、密码公钥能力和 WebSocket 同步所需例外保留。常规应用日志和配置变更操作审计保留。

鉴权过滤器和 `JwtUtils.verifyToken` 的失败日志只保留固定提示，不记录 token 原值、异常内容或异常堆栈；鉴权失败仍返回 401。

## 发布注意事项

- 内部 Ubuntu/Temurin 部署的 Compose 改为 Bash TCP 监听检查，端口为 9095 / 9195。它只验证端口可连接，不能代表数据库、同步或业务就绪。
- Alpine 分发镜像声明 `HEALTHCHECK NONE`，通用打包 Compose 的旧 Actuator 探针也已禁用。需要健康监控时由部署端提供 TCP 或业务探针。
- 发布新镜像时同步迁移旧站点 Compose 的健康检查，不能继续等待 `/actuator/health` 返回 UP。
- 旧 Kubernetes/CI 示例中以 Actuator 为前提的探针属于上游参考配置，内部部署必须按此策略替换后再使用。
- 环境变量、启动参数、外部配置仍有更高优先级；发布验收应核对有效设置。单独修改 `management.endpoint.health.access` 无法越过保留的最大访问级别。
- 本次是源码分支修改。之前部署到 139 的版本与已导出的 ARM64 镜像需要在后续重新发布时带入这些改动。

## 验证

新增测试使用实际运行 YAML 构建 Boot 测试上下文，检查 endpoint 和导出 registry 均不装配，并验证单独开启 health 仍不可访问。另有告警路由关闭/显式开启测试，以及过滤器/JWT 验证失败不记录凭据的日志回归。

本地 HTTP 验证使用新 Maven Admin JAR、当前运行 YAML、隔离 H2 数据库和文件模式 Gateway，复用未变化的基础镜像依赖。它检查匿名及已认证请求的接口关闭、业务页面/转发正常、鉴权失败日志无 token，以及 TCP 探针可用；不涉及服务器部署。

77 项定向测试、37 模块构建及 Checkstyle 通过，Admin RAT 无未批准许可证。有效运行 YAML 的测试还覆盖旧、新 health 单项开启方式，证明保留的最大访问级别仍会关闭 endpoint。

关闭的路径不保证都返回 HTTP 404：Admin 原有异常处理可能返回 HTTP 200 搭配普通错误 JSON，Gateway 可能返回业务错误码 `-107`。验收检查的是没有健康明细、指标、OpenAPI 或告警接收映射，不能只依据 HTTP 状态码判断。

行为契约见 [internal exposure spec](../issue-spec/specs/internal-exposure-policy/spec.md)，完整证据见 [验证记录](internal-exposure-policy-verification.json)。
