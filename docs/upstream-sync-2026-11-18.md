# 2026-11-18 内部分支同步

将开源 master `3a7e3ceb36dce4ec81cf883b6f9d41cd34a7002b` 合入 `upgrade/unicom-master`。起点为 `c001ecd8886b45917b242322ecf1848fddfc39c7`，相对上次开源基线 `23dc1bd221fa600df1473fdf92f648efe9f9e37d` 新增 26 个提交。

GitHub REST API 返回的 master SHA 与所取对象一致。直接 GitHub Git fetch 停滞后，使用本机另一个上游仓库中的该提交及其历史完成同步，没有把其工作区或未提交改动带入本分支。

## 合并结果

- 根 POM 保持 `2.7.3-unicom-SNAPSHOT` 及既有依赖基线，包括 Boot 3.5.16、Shiro 2.2.1、Jackson 2.21.7、H2 2.3.232 和内部 encrypt 仍需的 Fastjson 兼容坐标。
- 解决根 POM、RuleService 测试、三份许可证材料及集成测试 POM 的六处冲突。保留内部依赖声明及其许可材料，采用上游更完整的规则测试夹具和新版前端许可材料。
- 将新增 `shenyu-spring-boot-starter-agent-audit` 的父版本改为内部版本。内部插件和上次补充的 CI 分组保留。
- DividePlugin 测试补齐装饰后请求的 mock，并在各用例开始时复位共享测试上游的熔断状态，避免请求体超限测试影响后续用例。未为通过测试而修改网关的请求体限制或熔断逻辑。

上游增量包含新版控制台、密码公钥信封、资源生成幂等、授权路径状态保留、AI/MCP 调用审计、HTTPRoute 超时、AI 配置校验及客户端断连处理等。

## 部署兼容性

139 上此前单独部署的密码传输、资源生成、AppAuth 修复和前端已进入本次 master。相关密码生产源码、ResourceService 及 mapper、AppAuthService 与先前 overlay 的原始提交逐路径对比一致。

完整新包部署使用 JAR 内置前端和密码适配器，移除旧 `password-transport.jar` 与 `frontend` 的 classpath 优先项；保留现有只读密码密钥挂载、configtree 导入、HTTP 端口、数据库及 Redis 配置。

本次 MySQL 初始化脚本的唯一变化是将 `instance_info.instance_state` 的注释从 `0-unknown` 更正为 `0-deleted`。字段类型和数值编码未变，没有必需的结构或数据迁移，不转换历史值，也不重跑完整升级脚本。

## 验证范围

182 个模块的定向回归构建成功，报告 1,965 项测试，失败和错误均为 0；3 项因既有禁用标记或未配置外部 JDBC 而跳过。独立插件契约另有 24 项测试和 RAT 通过。55 项工作流测试、9 项仓库交接及发布产物 Python 测试、CI 工作流静态检查，以及 common、admin、bootstrap、内部统一响应和 divide 的 Checkstyle 通过。

Admin / Bootstrap 发布包已构建。打包后核验 JAR 内的密码适配器、所有前端文件和内部插件。许可证资源检查发现冲突合并遗漏了保留的内部依赖中 14 个资源所用的三段许可文本，已从实际 JAR 补齐这些文本。

根 RAT 检查仍被既有 CSV `db/unicom/unicom-mysql-2.7.2-fresh-id-map.csv` 缺少许可证声明阻断。KeyAuth HTTP 测试出现过 Netty 引用计数泄漏诊断日志，其断言通过；本轮没有据此开展独立故障修复。未运行全仓测试集或 Java 21 测试矩阵。

当前管理员密码曾在其他操作中变更，临时凭据已删除。部署验证保留账号和密码指纹，核对原公钥、加密的合成账号拒绝、匿名 API 拦截、前端资源和实际转发，不声称验证了真实账号的成功登录。

具体命令、测试及限制见 [验证记录](upstream-sync-2026-11-18-verification.json)。

本轮已更新部署到 139，见 [部署记录](deployment-master-2026-11-18.md)。
