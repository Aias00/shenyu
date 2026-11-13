# 内部 ShenYu 2.7.2 升级进度

本地分支：`upgrade/unicom-2.7.2`。

原开发基线：`2.7.0-dev` / `131e9f0117f88fed6dfaa79b4e3fa05c0af77a97`。
内部未提交业务改动、18 个测试文件及评估文档已保存为检查点 `562654aa3`。
正式上游：`0b69b8df886be458e55a9e1794dc8c1cdae85921`，对应远端正式 `v2.7.2`；本地旧同名 tag 未覆盖。
升级版本坐标：`2.7.2-unicom-SNAPSHOT`。

## 第一阶段：源码基线与兼容适配

- [x] 新建本地分支，保存原有业务改动；本机 IDE 配置另有备份。
- [x] 合入正式上游，解决 312 个冲突路径，采用新版 reactor / infra / registry 结构。
- [x] 保留 7 个内部模块、6 个 starter、9 项内部插件能力及统一响应。
- [x] 保留内部规则注册 / 删除接口，并适配 `RegistrationProtocol` 与 `logged` DTO。
- [x] 保留 `Singleton` 命名资源接口和内部 `ShenyuContext` 访问方法，兼容插件现有调用。
- [x] Redis 公共包迁移到 `shenyu-infra-redis`，保留内部限流插件的并发刷新、禁用和连接释放处理。
- [x] 移除 license / token 对旧 Lettuce 的局部覆盖，按新版连接池 API 修正 6 个内部工厂的连接泛型。
- [x] 内存缓存采用新版 Caffeine，迁移已有订阅时读取、过期和关闭测试。
- [x] 加密模块采用上游管理的 Fastjson、Lettuce、Bouncy Castle；限流不再强制 SLF4J 1.7；操作日志 LZ4 改用 `at.yawk.lz4` 坐标。
- [x] 补齐 encrypt / frequencylimiter 的 Boot 3 `AutoConfiguration.imports`，加入内部 starter 发现及插件 Bean 创建测试。
- [x] ES / Kafka 操作日志客户端适配新版初始化成败返回值；Kafka 按上游方式查询 topic 元数据，初始化不再发送探测消息，失败时释放 producer。
- [x] 添加 MySQL 只读预检脚本，覆盖目标字段 / 表、26 处已知种子主键重叠及权限重复记录。

## 验证记录

- 根 POM `validate` 通过。
- Admin、Bootstrap、内部统一响应及依赖组成的 176 个模块已完成干净重编译；兼容修复后整个 reactor 的测试构建通过。
- 26 个测试类、100 项关键回归全部通过，失败 / 错误 / 跳过均为 0。覆盖内部插件配置与 Redis 生命周期、签名及原始 body、缓存订阅时读取、日志队列、操作 Kafka 初始化、WebSocket 同步、Admin 登录 / 注册接口、6 个 starter 创建 9 项插件，以及统一错误响应与上游默认实现的兼容。
- Checkstyle：shenyu-common、shenyu-admin、shenyu-bootstrap、shenyu-plugin-api-custom 均为 0。其余内部插件共 345 项存量问题：custom-sign 26、encrypt 34、frequencylimiter 14、license 19、token-info 16、operation logging 236；逐条核对失败所在代码行，345 行均已存在于检查点 `562654aa3`。业务日志的大写字段 / getter 命名涉及序列化契约，未为满足命名规则而修改。
- 相对正式上游的 `git diff --check` 通过。
- SQL 文件仅做了只读语句及已知主键覆盖的静态核对，未连接或修改数据库。

编译命令：

```bash
./mvnw -B -ntp \
  -pl shenyu-admin,shenyu-bootstrap,shenyu-plugin/shenyu-plugin-api-custom -am clean compile \
  -DskipTests -Dcheckstyle.skip=true \
  -Dmaven.javadoc.skip=true -Drat.skip=true -Djacoco.skip=true
```

本次构建跳过 Checkstyle 门禁，另行执行规范检查以记录内部存量问题；没有全局关闭项目的检查配置。

测试构建使用相同的 `-pl ... -am`，执行 `test`，增加 `-Dsurefire.failIfNoSpecifiedTests=false` 并通过 `-Dtest` 指定上述关键测试。测试类、用例数量和规范检查的机器可读结果见 [验证记录](upgrade-verification.json)。本轮没有运行完整测试集、RAT、真实 ES/Kafka 联调或压测。

## 后续阶段

- [ ] 在备份库运行 [MySQL 只读预检](../db/unicom/upgrade/2.7.0-to-2.7.2-preflight-mysql.sql)，核实实际 schema、数据和数据库版本。
- [ ] 根据实际数据整理增量迁移与回滚包，处理已知主键碰撞及正式版中命名为 `2.7.2-upgrade-2.7.3` 的必要结构变更；尚未交付可直接执行的生产迁移脚本。
- [ ] 验证管理平台实际登录 / 会话与服务注册调用。当前保留新版禁用用户检查、JWT secret / token_version、clientId 校验与注册 fencing；旧版关闭 clientId 校验的修改未覆盖新版认证实现。
- [ ] 验证新健康检查 / 注册行为。当前采用新版 UpstreamCheckService，含 local probe 模式和失败节点处理；旧版改变失败注册返回值的修改未直接覆盖新版流程。
- [ ] 以真实样本验证签名、加解密、token、license、限流、日志等单链路和组合行为；单元测试不替代报文互操作验证。
- [ ] 验证正式前端产物与内部平台；独立 `shenyu-dashboard` 源码仓库没有在本轮切换分支或升级。
- [ ] 构建分发包和镜像，核对内部镜像仓库、版本标签、启动脚本及发布流水线；当前仅验证 Java 源码和单元测试。
- [ ] 处理内部插件 Checkstyle 和许可证门禁；运行完整测试及 RAT。
- [ ] 数据全量 / 增量同步、重连、跨版本边界验证；性能与稳定性回归。
- [ ] 隔离环境灰度、数据库 / 同步存储回滚演练及切换。

旧库迁移、完整回归和生产验收仍待完成。后续单机部署使用独立新库，情况见下节。

完整差异与工时范围见 [升级评估](upgrade-assessment-2026-11-12.md)。

## 单机部署验证

已按后续指令部署到 `172.16.22.139` 的独立 Docker 项目，使用新建数据库。Admin、Gateway、MySQL、Redis 均健康，管理员登录、9 个内部插件注册、实际 HTTP 转发及 Gateway 重启后的配置恢复均已验证。

部署准备额外修复了 MyBatis 重复映射、新库种子重复字段 / 悬空权限，以及 MySQL provided 驱动的运行时挂载。既有内部数据库的原地迁移不包含在本次新库部署中。具体版本、入口、备份及运行验证见 [部署记录](deployment-172.16.22.139.md)。
