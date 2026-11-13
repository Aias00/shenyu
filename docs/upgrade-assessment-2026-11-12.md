# 内部 ShenYu 与开源版差异及升级工作量评估

评估日期：2026-11-12。评估对象：当前 `2.7.0-dev` 工作树，包含已有未提交修改及独立 dashboard 仓库。

建议采用“官方 2.7.2 正式版作为新基线，移植仍需保留的内部能力”的方式升级。按保留全部内部能力、单种生产数据库、完成联调与灰度验收估算，基础工作量为 **43–70 人日**，加约 20% 风险余量后建议预算 **55–85 人日**。配置 2 名后端、阶段性投入的前端和测试，日历周期初估 **6–8 周**。

这是代码和脚本静态评估，尚未做目标版本编译、真实数据库演练、流量回放或压测。实际启用插件、生产数据库、调用方协议和部署拓扑未取得，估算置信度为中等。首轮 3–5 人日的基线核对与验证可收窄区间，该投入包含在下表工项中。

## 1. 比较基线：本地同名 tag 与官方正式版不同

| 对象 | 已核实版本 / 提交 | 用途 |
| --- | --- | --- |
| 内部版本 | `2.7.0-unicom-snapshot`，分支 `2.7.0-dev`，HEAD `131e9f0117f88fed6dfaa79b4e3fa05c0af77a97` | 内部比较对象；HEAD 日期 2026-09-29 |
| 原始开源基线 | `v2.7.0`，`2728a79c8a283bd4076eed7ebb93f0e9e0442aa2` | 已验证为内部 HEAD 的祖先，用于识别内部定制 |
| 本地旧 `v2.7.2` | `8ec4945370f8228849c242b0d158f7bf30dbcdbe` | 与官方当前同名 tag 不同，不用于最终估算 |
| 官方正式目标 | `v2.7.2`，`0b69b8df886be458e55a9e1794dc8c1cdae85921` | GitHub 正式 release 于 2026-11-06 发布，Apache 下载站同时提供 2.7.2 |
| 内部前端 | 独立仓库 `shenyu-dashboard`，HEAD `7d5d42523a5a3772a086bf19fabc5d2f9ea3cd98`，2025-05-10 | 工作树 clean；其 package.json 的 `2.2.1` 不能用来判断后端兼容版本 |

本次将官方 tag 获取至 `refs/assessment/upstream-v2.7.2-20261112`，没有覆盖原有 tag、切换分支或修改业务代码。后续实施应固定正式 commit 或已验证的发行包，不使用本地旧 tag 或浮动 master 作为验收基线。

官方来源：

- [2.7.2 正式发布说明](https://github.com/apache/shenyu/releases/tag/v2.7.2)
- [Apache 下载目录](https://downloads.apache.org/shenyu/)
- [官方 tag 对象及其目标 commit](https://api.github.com/repos/apache/shenyu/git/tags/b6e3aa4a7e534419e84b9a74f080cfc0bb0dc204)
- [固定正式提交的 RELEASE-NOTES](https://github.com/apache/shenyu/blob/0b69b8df886be458e55a9e1794dc8c1cdae85921/RELEASE-NOTES.md)

## 2. 差异规模及统计口径

| 维度 | 实测结果 | 解释 |
| --- | --- | --- |
| 内部相对 v2.7.0 | 445 个已跟踪文件，新增 15,812 行、删除 567 行 | 包含当前已跟踪文件的未提交修改，排除 `.idea` |
| 去除 pom.xml 后 | 147 个文件，新增 14,625 行、删除 268 行 | 大量 POM 差异只是版本坐标调整，不能按 445 个业务文件估算 |
| 内部新增业务模块 | 7 个模块，62 个主代码 Java 文件，11,356 行 | 不含 starter、测试和其他已有模块中的新增文件 |
| 内部提交 | v2.7.0 之后 92 个可达提交 | 含合并提交，不能等同于 92 个独立需求 |
| 开源演进规模 | v2.7.0 到正式 2.7.2：1,229 个可达提交；3,618 个文件，新增 378,205 行、删除 65,965 行 | 包含前端构建产物、文档、测试及新增功能，不是需要手工迁移的代码量 |
| 内部修改的既有生产源码 / 资源 | 36 个文件，其中 33 个路径在开源演进中也发生变化 | 排除 examples 和 dist；共同修改不一定产生文本冲突 |
| 对上述共同修改路径做三方文本预合并 | 22 个冲突、10 个自动合并、1 个目标路径已删除或迁移 | 在临时文件上运行 `git merge-file`；不代表编译通过或行为兼容 |
| 当前未提交状态 | 30 个已跟踪文件有修改，其中 1 个为 IDE 配置；另有 18 个未跟踪 Java 测试文件 | 未跟踪测试不计入上述 git diff 行数；这些已有改动需要纳入迁移基线 |
| 前端相对其 2.7.0 tag | 16 个文件，新增 59 行、删除 31 行 | 未发现明显内部专属业务页面；这只是当前前端相对旧 tag 的差异 |

逐文件清单见 [差异清单 CSV](upgrade-assessment-2026-11-12-files.csv)。它同时标出已有文件三方比较的状态；新增文件只表示需要逐项核对迁移。

## 3. 内部增加了哪些能力

以下 7 个模块均不存在于目标正式版本的对应目录中。开源已有 sign、JWT、cryptor、ratelimiter、logging 等插件，但不能据名称认定它们与内部协议等价。

| 内部模块 / 能力 | 本地证据 | 升级需要保持的行为 |
| --- | --- | --- |
| `shenyu-plugin-custom-sign`：`custom_sign` | [CommonSignHandler.java](../shenyu-plugin/shenyu-plugin-custom-sign/src/main/java/org/apache/shenyu/plugin/sign/custom/factory/CommonSignHandler.java#L49)；[CustomSignPlugin.java](../shenyu-plugin/shenyu-plugin-custom-sign/src/main/java/org/apache/shenyu/plugin/sign/custom/CustomSignPlugin.java#L73) | `clientId/sign/timestamp` 请求头、Redis 中 appKey/appSecret 数据、前端兼容签名与旧 query 签名两种模式、大小写与数字序列化规则 |
| `shenyu-plugin-token-info`：`token_info` | [TokenPlugin.java](../shenyu-plugin/shenyu-plugin-token-info/src/main/java/org/apache/shenyu/plugin/auth/TokenPlugin.java#L44) | 从 Cookie/Header 读取 token、Redis 用户信息反序列化、用户信息向下游传递；不能直接换成通用 JWT 校验 |
| `shenyu-plugin-license`：`license` | [LicensePlugin.java](../shenyu-plugin/shenyu-plugin-license/src/main/java/org/apache/shenyu/plugin/license/LicensePlugin.java#L118) | 许可证解析、有效期与 `PRODUCT_UUID` 匹配、Redis 配置和失败响应 |
| `shenyu-plugin-encrypt`：`RequestEncrypt`、`ResponseEncrypt` | [CustomEncryptPlugin.java](../shenyu-plugin/shenyu-plugin-encrypt/src/main/java/org/apache/shenyu/plugin/encrypt/CustomEncryptPlugin.java#L83)；[CustomResponseEncryptPlugin.java](../shenyu-plugin/shenyu-plugin-encrypt/src/main/java/org/apache/shenyu/plugin/encrypt/CustomResponseEncryptPlugin.java#L66) | 按应用 / API 配置处理参数、Header 和 body，DES/SM4/RSA/SM2 等实际报文兼容；请求 / 响应装饰器和流式处理 |
| `shenyu-plugin-frequencylimiter`：`FrequencyLimiter`、`TimeLimiter` | [CustomFrequencyLimiterPlugin.java](../shenyu-plugin/shenyu-plugin-frequencylimiter/src/main/java/org/apache/shenyu/plugin/frequency/limiter/CustomFrequencyLimiterPlugin.java#L53)；[CustomTimePeriodLimiterPlugin.java](../shenyu-plugin/shenyu-plugin-frequencylimiter/src/main/java/org/apache/shenyu/plugin/timeperiod/limiter/CustomTimePeriodLimiterPlugin.java#L47) | 滑动窗口限频和时间段限制；计数 key、边界时刻、Redis 故障策略与规则热更新 |
| `shenyu-plugin-logging-operation-elasticsearch`：`operationEs`、`operationKafka` | [LoggingOperationElasticSearchPlugin.java](../shenyu-plugin/shenyu-plugin-logging/shenyu-plugin-logging-operation-elasticsearch/src/main/java/org/apache/shenyu/plugin/logging/operation/elasticsearch/LoggingOperationElasticSearchPlugin.java#L53)；[LoggingOperationKafkaPlugin.java](../shenyu-plugin/shenyu-plugin-logging/shenyu-plugin-logging-operation-elasticsearch/src/main/java/org/apache/shenyu/plugin/logging/operation/elasticsearch/LoggingOperationKafkaPlugin.java#L62) | 业务操作日志内容及用户字段、Redis 关联、ES/Kafka 投递；gzip、响应 body 截取、队列刷新和关闭 |
| `shenyu-plugin-api-custom`：统一响应 | [CustomShenyuEntity.java](../shenyu-plugin/shenyu-plugin-api-custom/src/main/java/org/apache/shenyu/plugin/api/result/CustomShenyuEntity.java#L26)；[CustomApiConfiguration.java](../shenyu-plugin/shenyu-plugin-api-custom/src/main/java/org/apache/shenyu/plugin/api/config/CustomApiConfiguration.java#L37) | 错误响应的 `code/msg/data/timestamp` 格式、错误码、HTTP 状态和 Bean 注册 |

共 9 项自定义插件能力，加 1 个统一响应模块。网关 bootstrap 另引入了 6 个内部 starter，需随模块一起移植，并保留插件名、执行顺序和选择器 / 规则 handle 的含义。参见 [bootstrap POM](../shenyu-bootstrap/pom.xml#L51) 与 [PluginEnum](../shenyu-common/src/main/java/org/apache/shenyu/common/enums/PluginEnum.java#L65)。

## 4. 开源正式版的主要升级影响

与内部 2.7.0 基线相比，正式版的功能增量还包括 AI Proxy / Prompt / Token Limiter / PII / Sensitive Word / 请求响应转换、MCP Server / Agent Gateway、实例与注册中心管理，以及缓存、重试、HTTP 客户端和 WebSocket 生命周期改进。目标源码确有相应 AI、MCP 和 Agent 模块，release notes 记录了网关修复。这些是升级可获得的上游能力；本次工时不包含将它们接入内部业务、建设 AI 管理页面或新增业务需求。

### 4.1 框架与依赖

| 项目 | 内部当前 | 官方 2.7.2 正式版 | 影响 |
| --- | --- | --- | --- |
| Java | 17 | 17 | 不涉及 Java 主版本跨越 |
| Spring Boot | 3.3.1 | 3.5.16 | WebFlux、自动配置及依赖联动回归 |
| Spring Cloud 组件 | 4.1.2 | 4.3.3，release train 2025.0.3 | 实际使用 Spring Cloud 路由 / 注册时回归 |
| Shiro | 1.13.0 | 2.2.1 | Admin realm、登录、会话与 token 集成重点验证 |
| Lettuce | 6.1.2.RELEASE | 6.6.0.RELEASE | 多个内部插件直接创建 Redis 连接，需要核对连接池、集群 / 哨兵、刷新与关闭 |
| Jackson Databind | 2.15.3 | 2.21.7 | DTO、数值和 JSON 解析兼容，尤其签名与加密报文 |
| Bouncy Castle | 1.78 | 1.85 | 国密及其他加密算法的互操作回归 |
| H2 | 1.4.200 | 2.3.232 | 仅使用持久化 H2 时需导出 / 导入迁移，不能直接用新驱动打开旧文件 |

版本来源为双方根 POM；正式版 [POM](https://github.com/apache/shenyu/blob/0b69b8df886be458e55a9e1794dc8c1cdae85921/pom.xml) 和 RELEASE-NOTES 已核对。本次没有执行 Maven effective-pom 或 dependency tree。

### 4.2 插件接口与公共模块

核心 `ShenyuPlugin.execute/getOrder/named` 及 `PluginDataHandler` 的主要扩展接口延续，独立插件主体有复用基础；但不能将现有 jar 直接复制到新网关后就认定兼容。

- 内部为 `Singleton` 增加了字符串 key 形式的 `single/get/remove`，多个插件 handler 正在调用。目标正式版仅提供 class 形式的接口，直接移植调用代码会缺少方法。见 [内部 Singleton](../shenyu-common/src/main/java/org/apache/shenyu/common/utils/Singleton.java#L54) 和 [正式版 Singleton](https://github.com/apache/shenyu/blob/0b69b8df886be458e55a9e1794dc8c1cdae85921/shenyu-common/src/main/java/org/apache/shenyu/common/utils/Singleton.java)。优先把插件资源状态留在自身 handler / Spring Bean 内；若初次迁移保留兼容补丁，需单独记录。
- 内部增加了 `ShenyuContext.getAppKey/getSign/getTimestamp`；目标对应类没有这些方法，加密插件仍调用 `getAppKey()`。需移植必要兼容接口或改为插件自有上下文访问。见 [内部响应加密](../shenyu-plugin/shenyu-plugin-encrypt/src/main/java/org/apache/shenyu/plugin/encrypt/CustomResponseEncryptPlugin.java#L178)。
- 官方把 Redis 公共设施移至 `shenyu-infra`，原 `plugin.cache.redis.RedisConnectionFactory` 目标路径已不存在；官方 RedisCache 改用 `org.apache.shenyu.infra.redis`。现有缓存 / 连接工厂修复应按新归属适配。
- 官方路由匹配、匹配缓存失效、日志多客户端和资源生命周期已变化。内部 `CommonPluginDataSubscriber` 的异常处理、`AbstractLogCollector` 的刷新关闭及未提交连接释放修复，需要与新实现逐项比对，避免重复或相互抵消。
- 内部 `AbstractShenyuPlugin` 的差异主要是日志代码，不值得机械保留；应保留可证明的行为需求，使用目标框架的主实现。

### 4.3 Admin 与内部平台接口

| 定制点 | 证据 | 工项 |
| --- | --- | --- |
| `/register-rule`、`/remove-rule` | [ShenyuClientHttpRegistryController.java](../shenyu-admin/src/main/java/org/apache/shenyu/admin/controller/ShenyuClientHttpRegistryController.java#L170) | 确认平台调用方；迁移 Controller 及服务方法，按目标注册的一致性与鉴权模型适配 |
| 部分注册接口关闭 namespace 存在性检查 | [同文件](../shenyu-admin/src/main/java/org/apache/shenyu/admin/controller/ShenyuClientHttpRegistryController.java#L89) | 明确缺省 namespace 和注册顺序，不能假设恢复官方校验后旧调用方仍成功 |
| 内部关闭 token clientId 匹配、登录时 clientId 回写 | [ShiroRealm.java](../shenyu-admin/src/main/java/org/apache/shenyu/admin/shiro/config/ShiroRealm.java#L104)；[DashboardUserServiceImpl.java](../shenyu-admin/src/main/java/org/apache/shenyu/admin/service/impl/DashboardUserServiceImpl.java#L293) | 目标恢复 clientId 校验，改用配置的 JWT secret 并增加 token_version 撤销机制；明确并发登录和重新登录行为，适配现有集成 |
| namespace 删除检查 app_auth | [NamespaceServiceImpl.java](../shenyu-admin/src/main/java/org/apache/shenyu/admin/service/impl/NamespaceServiceImpl.java#L159) | 将依赖检查移植到新删除流程，验证关联清理和数据隔离 |
| 反向代理地址、端口和客户端 IP | [IndexController.java](../shenyu-admin/src/main/java/org/apache/shenyu/admin/controller/IndexController.java#L108)；[IpUtils.java](../shenyu-common/src/main/java/org/apache/shenyu/common/utils/IpUtils.java) | 官方已有部分转发头支持；只保留内部额外的端口等行为，实测 Nginx / 多层代理 |
| API 文档自动加载被关闭 / 调整 | [LoadServiceDocEntryImpl.java](../shenyu-admin/src/main/java/org/apache/shenyu/admin/service/manager/impl/LoadServiceDocEntryImpl.java#L91) | 明确是否保持关闭，避免升级后新增自动拉取和覆盖行为 |
| 超时和请求大小默认值 | [UpstreamCheckUtils.java](../shenyu-common/src/main/java/org/apache/shenyu/common/utils/UpstreamCheckUtils.java#L37)；[DivideRuleHandle.java](../shenyu-common/src/main/java/org/apache/shenyu/common/dto/convert/rule/impl/DivideRuleHandle.java#L57) | 内部健康检查默认超时为 30 秒，header / request 默认值为 65535；将实际需求配置化并回归边界 |

`/register-rule` 内部代码的 `.loged(...)` builder 方法在目标中改为 `.logged(...)`，这是明确的源码适配点，不能仅靠解决文本冲突处理。

### 4.4 数据库：已确认实际主键碰撞

内部 `db/unicom/unicom-mysql.sql` 含 9 个插件、92 个 plugin_handle、90 个 resource、100 个 permission、9 个 namespace_plugin_rel 的 INSERT 记录。与正式版 `2.7.0-upgrade-2.7.1-mysql.sql` 比较，发现 **22 个 plugin_handle 主键、4 个 namespace_plugin_rel 主键重叠，共 26 处**。这是脚本级确定事实；生产库是否已存在这些数据尚未查询。

例如 `plugin_handle.id=1722804548510507032`：内部属于 FrequencyLimiter 的 `mode`，官方用于 plugin `19` 的 `handleType`。`namespace_plugin_rel.id=1801816010882822187`：内部指向 license，官方指向 aiProxy。原样执行官方 INSERT 会产生重复主键；简单改成 INSERT IGNORE 会漏掉官方数据。

逐条证据见 [SQL 主键重叠 CSV](upgrade-assessment-2026-11-12-sql-overlaps.csv)。需基于备份库设计 ID 映射，核对关联引用和业务唯一键；尽量保留调用方已使用的内部 plugin / selector / rule ID。

官方升级还包括 selector/rule 等字段改名、registry_config、instance_info、app_auth_request、权限唯一索引等，不能覆盖执行全量 init 脚本。另有一项容易遗漏的发布内容：

**正式 2.7.2 的代码已经使用 `logged`、`token_version` 等字段，但相应迁移仍位于名为 `2.7.2-upgrade-2.7.3-*.sql` 的文件中。** 这是对正式 commit 的代码、mapper 和 SQL 交叉核实的结果。只执行文件名“截至 2.7.2”的前两段脚本，会缺少目标代码需要的结构。

迁移包需要按目标代码汇总这三段脚本中的适用内容，结合内部数据整理并演练：

1. `2.7.0-upgrade-2.7.1-<dialect>.sql`。
2. `2.7.1-upgrade-2.7.2-<dialect>.sql`。
3. 正式提交中 `2.7.2-upgrade-2.7.3-<dialect>.sql` 的所需结构与数据变更，包括 `loged → logged`、实例唯一约束、调试 header 扩容、registration_fencing_target、dashboard_user.token_version 等。

这三段是审查来源，不是可直接执行的内部生产升级指令。MySQL 的 `RENAME COLUMN` 语法要求 MySQL 8；5.7 需等价 CHANGE COLUMN 适配。权限 / 实例去重和索引需检查存量数据。PostgreSQL、openGauss、OceanBase、Oracle 应使用对应方言；多种生产数据库的验证不包含在单库估算内。

来源：[正式版升级指南](https://github.com/apache/shenyu/blob/0b69b8df886be458e55a9e1794dc8c1cdae85921/db/upgrade/upgrade-guide.md)、[第三段 MySQL 迁移](https://github.com/apache/shenyu/blob/0b69b8df886be458e55a9e1794dc8c1cdae85921/db/upgrade/2.7.2-upgrade-2.7.3-mysql.sql)、[正式版 selector mapper](https://github.com/apache/shenyu/blob/0b69b8df886be458e55a9e1794dc8c1cdae85921/shenyu-admin/src/main/resources/mappers/selector-sqlmap.xml)。

### 4.5 同步协议、前端与部署

`loged → logged` 同时涉及数据库、REST DTO/VO 和 Admin 到网关的数据同步。目标 Admin 接受旧 REST 请求字段别名，但响应输出 `logged`；这不保证旧网关能处理新 Admin 的同步内容。当前前端 [Rule.js](../shenyu-dashboard/src/routes/Plugin/Common/Rule.js#L187) 和 [Selector.js](../shenyu-dashboard/src/routes/Plugin/Common/Selector.js#L925) 仍读取 `loged`，需要兼容处理或采用已适配的正式版前端产物。

官方 release notes 指出，网关应先于或与 Admin 一起升级。内部与目标相隔多个数据模型 / 注册变更，滚动混用的兼容性还未实测；估算采用隔离的新旧环境灰度方式，不承诺同一控制面无中断滚动升级。回滚需要匹配的数据库、同步存储快照及旧二进制，不能只回滚 jar。

前端是独立 Git 仓库。当前 React 16 / Ant Design 3 / roadhog 构建及 `httpPath` 取值需要回归，见 [package.json](../shenyu-dashboard/package.json) 和 [api.js](../shenyu-dashboard/src/services/api.js#L22)。正式后端提交已包含 dashboard 静态 JS/CSS 及其许可证材料，可优先评估配套产物；若重新构建前端，应固定对应源码提交。现有本地 dashboard upstream/master 已要求 Node 22，但本次未刷新该分支，也没有把它作为正式 release 的前端基线。

## 5. 工作量拆分

估算单位为 1 人日约 8 小时，包含开发和相应验证；各行边界避免重复计费。默认保留全部 9 项内部插件能力和统一响应，单种生产数据库、HTTP 主链路、现有 Redis / Kafka / ES 无重大替换，测试环境和样本可取得。第三方等待、采购和审批时间不计入人日。

| 工项 | 交付 / 验收物 | 人日 |
| --- | --- | ---: |
| 基线清点及公共框架适配 | 固定已有未提交改动；启用能力 / 调用方清单；正式版构建；Java/Spring/Shiro/Redis 公共设施及内部上下文兼容 | 6–10 |
| 自定义签名、token、license | 保留现有 Redis 数据和协议，覆盖新旧签名、过期 / 缺失凭证、UUID、配置刷新 / 连接释放 | 5–8 |
| 请求 / 响应加解密 | 报文样本互通，算法与序列化兼容，body 复用、gzip、错误响应和大报文边界 | 6–10 |
| 频率 / 时间段限制 | 算法边界、分布式计数、故障策略、规则刷新回归 | 2–4 |
| ES / Kafka 操作日志 | 业务字段和投递链路，响应装饰器、批次 / 队列、关闭与异常场景 | 4–7 |
| Admin、注册与平台接口 | 注册 / 删除规则、namespace、登录行为、反向代理及文档行为兼容 | 3–5 |
| 数据迁移 | 内部 / 官方主键映射、结构 / 业务数据差异脚本、存量备份库演练、回滚核验 | 5–8 |
| 前端与打包 | 配套前端产物或有限适配，logged 等字段、插件配置、登录和代理部署回归 | 3–5 |
| 跨模块集成和性能回归 | 业务调用回放、同步全量 / 增量 / 重连、故障恢复、吞吐和内存 / 连接稳定性 | 7–10 |
| 灰度、切换和观察 | 新旧隔离环境、流量切换、回滚演练、发布后观察 | 2–3 |
| **基础合计** | | **43–70** |
| **加约 20% 风险余量** | 计算约 52–84，预算取整 | **55–85** |

推荐排期为：第 1 周完成基线和编译 / 数据迁移验证；第 2–4 周并行完成插件及 Admin / 数据 / 前端适配；第 5–6 周集成回放、压测与灰度；预留至第 7–8 周处理联调缺陷和切换窗口。人员不是各阶段都满负荷，人日总和不能直接除以人数作为日历承诺。

| 范围选择 | 工作量参考 | 边界 |
| --- | ---: | --- |
| 只证明能编译启动、选取典型链路跑通 | 8–15 人日 | 只作为可行性验证，不含完整插件等价、生产数据与稳定性验收 |
| 保留当前全部内部能力并完成生产迁移 | 55–85 人日预算 | 推荐默认范围 |
| 直接使用纯开源能力，停用内部定制 | 10–20 人日的平台侧验证参考 | 仅当确认这些能力均无业务依赖；不含调用方改造、鉴权替换和业务迁移，不能视为默认低成本升级 |

若第二种生产数据库必须覆盖，建议另计约 3–6 人日 / 种；若存在本仓库之外的分支、SDK / 管理平台私有逻辑、大规模租户数据或复杂 RPC / WebSocket 场景，应在首轮盘点后单列估算。放弃某项插件时，只有确认其调用方与历史数据均不再依赖，才能扣减该行投入。

## 6. 实施顺序与验收标准

1. 固定内部工作树和 dashboard 源码 / 产物，收集启用插件、规则、namespace、数据库版本、Redis 模式、外部调用方和真实报文样本。
2. 从正式提交建立隔离升级分支，先得到干净官方构建，再迁移必要内部模块和少量核心兼容接口。逐项判断内部修复是否已被目标吸收。
3. 在备份数据库设计迁移包，解决 26 处已知主键重叠，核对 logged、token_version 等目标必需结构，验证重复执行保护、计数、权限及引用关系。
4. 验证签名 / token / license / 加密 / 限流 / 日志等单链路及组合顺序，验证旧管理平台和服务注册调用；将已有 18 个未跟踪测试作为测试资产审查后迁移。
5. 新旧控制面、数据库与同步路径隔离部署；在安全可重放的流量样本或测试环境验证，不向有副作用的下游重复发送影子写请求。
6. 灰度放量并演练配置冻结、流量回切、数据库 / 同步存储恢复；确认监控正常后完成切换。

验收至少覆盖：业务协议与错误响应一致；插件名 / 顺序 / handle 可用；配置新增修改删除及全量 / 增量同步正确；重启和断线重连后数据一致；多租户与登录行为符合约定；Redis 故障及插件热更新不会持续增加连接 / 线程；日志不破坏响应内容。性能阈值应取现网指标和业务 SLO，当前未取得这些数据，因此未编造 QPS 或延迟目标。

## 7. 证据与限制

本次完成了 Git 基线 / 祖先核对、正式 release 在线核对、文件 / 行数统计、7 个内部模块缺失核对、临时文件三方预合并、SQL INSERT 主键交集扫描及关键接口 / mapper / DTO 阅读。已有业务文件未修改。

未进行：目标分支实际编译测试、真实数据库查询或执行、启停服务、部署、压测。三方预合并只衡量文本重叠；SQL 交集只证明脚本重叠，不证明生产数据现状；前端小差异不证明 API 兼容。55–85 人日是上述明确范围下的规划区间。

复核关键命令（以本次 refs 和工作树为准）：

```bash
git merge-base v2.7.0 HEAD
git diff --shortstat v2.7.0 -- . ':(exclude).idea'
git diff --numstat v2.7.0 -- . ':(exclude).idea'
git rev-parse refs/assessment/upstream-v2.7.2-20261112^{}
git diff --shortstat v2.7.0 refs/assessment/upstream-v2.7.2-20261112
git show refs/assessment/upstream-v2.7.2-20261112:pom.xml
git show refs/assessment/upstream-v2.7.2-20261112:db/upgrade/upgrade-guide.md
git -C shenyu-dashboard diff --shortstat 2.7.0 HEAD
```
