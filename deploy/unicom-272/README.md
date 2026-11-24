# 内部 ShenYu 2.7.2 单机部署

目标为 `172.16.22.139`，使用 `/data/shenyu-unicom-2.7.2` 下的独立 release 目录及 `current` 链接。
Compose 项目名固定为 `shenyu-unicom272`，对外提供 Admin 9095、Gateway 9195。MySQL、Redis 和验证上游仅在容器网络内访问。

内部分支默认关闭 Admin / Gateway 的 Actuator、公开 Swagger/OpenAPI、Prometheus 导出、Gateway tracing 和 AI/MCP 调用审计；告警接收入口也默认关闭。配置和部署 overlay 均保留这些关闭项，管理端匿名白名单不再放行对应路径。显式的更高优先级环境或启动参数仍需在发布时核对。

Admin / Gateway 的 Compose 健康检查使用容器内 `bash` 的 `/dev/tcp` 检查本机监听端口，不再请求 Actuator。该检查只证明端口可连接，不验证数据库、配置同步或实际业务转发；发布验收仍应单独检查登录和诊断路由。

部署包由本分支 Admin / Bootstrap 的官方 Maven `release` 分发包组成。Java 17 基础镜像及 MySQL 8.0 通过本地下载后传至目标服务器，发布记录保存实际镜像 ID 和分发包校验和。

首次安装使用新建 Docker 数据卷，按顺序载入：

1. 当前 `db/init/mysql/schema.sql`。
2. `db/unicom/unicom-mysql-2.7.2-fresh.sql`。
3. 部署时私下生成的站点配置 SQL，包括管理员 BCrypt 密码和内网 Redis 配置。

Admin 现在也支持对已创建的空 MySQL 数据库自动初始化。当前 `config/admin.yml`
启用 `shenyu.database.init_enable`，并依次执行打包在 Admin JAR 中的当前 schema
和内部 fresh seed。初始化在业务查询前进行，以数据库级命名锁协调多个 Admin；
目标库存在任何表或视图时跳过全部脚本，不会在重启时重建已有数据。原有 MySQL
容器 init-directory 流程仍可使用，数据库已被它初始化后 Admin 会直接跳过。

这不是自动升级机制。新库的 SQL 失败会中止启动，MySQL 已提交的 DDL 不能整体回滚，
失败后保留 `shenyu_mysql_init_in_progress` 标记，阻止容器重启时误把部分表当成正常旧库。
需人工检查并修复后再移除标记。内部 seed 中的示例 Redis/插件设置及初始账户仍需按站点
修改。可设 `init_enable: false` 完全禁用；完整说明见
[MySQL initialization](../../docs/mysql-auto-initialization.md)。此前发布的镜像需要重新构建
才能包含该功能，不能只改旧镜像的配置。

内部 seed 保留 9 个公开 plugin ID，将其余 273 个元数据 ID 映射到独立范围，避免与正式版种子冲突；按旧版 INSERT IGNORE 的首条优先语义去除 8 个重复字段定义，并排除 10 个指向不存在资源的权限记录后，共写入 282 行。映射见 `db/unicom/unicom-mysql-2.7.2-fresh-id-map.csv`。这些文件用于新数据库，不能作为已有内部数据库的原地升级脚本。

部署目录中的 `.env` 和 `mysql-client.cnf` 只在站点生成，权限为 0600，源码不包含凭据。内部业务插件初始在默认 namespace 中保持关闭，业务数据和选择器需要按实际接入配置。

本定制分支的 Admin 将与根 POM 版本一致的 MySQL Connector/J 8.3.0 作为 runtime 依赖，分发包和镜像默认包含 `lib/mysql-connector-j-8.3.0.jar`，不再需要单独准备或挂载 MySQL 驱动。驱动许可证位于分发包的 `licenses/LICENSE-mysql-connector-j.txt`。升级旧站点时移除同一驱动的外挂挂载，避免重复版本。站点初始化 SQL 保持 0600，并由容器内 mysql 用户对应的 UID 持有，供首次初始化读取。

在 `current` 目录查看状态和日志：

```bash
docker-compose -p shenyu-unicom272 ps
docker-compose -p shenyu-unicom272 logs --tail=100 admin gateway
```

数据库备份使用容器内已挂载的客户端配置：

```bash
docker-compose -p shenyu-unicom272 exec -T mysql \
  mysqldump --defaults-extra-file=/run/secrets/mysql-client.cnf \
  --single-transaction --no-tablespaces shenyu > /data/shenyu-unicom-2.7.2/backups/shenyu.sql
```

本次是首次部署，回退到部署前状态时，在该 release 目录执行：

```bash
docker-compose -p shenyu-unicom272 down
```

这只移除本项目容器和网络，数据卷保留。后续版本回退应使用相应 release 的镜像、配置及匹配的数据库备份。
