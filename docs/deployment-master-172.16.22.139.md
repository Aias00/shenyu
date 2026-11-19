# 内部 master 整合版部署记录

最新 Admin / Gateway 部署为 `17d62b28e`，包含上游 `037d6f10b`，见 [最新部署记录](deployment-master-037d6f10b.md)。此前部署见 [4a42de5ce 记录](deployment-master-4a42de5ce.md)和 [2026-11-18 记录](deployment-master-2026-11-18.md)。以下保留 2026-11-13 的部署历史。

`172.16.22.139` 已更新并重启至 `2.7.3-unicom-SNAPSHOT`，应用源码提交为 `36f7b514fef9ad92bde25e71a6ac33d193228606`，包含开源 master `23dc1bd221fa600df1473fdf92f648efe9f9e37d`。

| 服务 | 入口 | 结果 |
| --- | --- | --- |
| 管理后台 | http://172.16.22.139:9095/ | 健康检查 UP，管理员登录和页面引用的 JS/CSS 均验证成功 |
| 网关 | http://172.16.22.139:9195/ | 健康检查 UP |
| 转发验证 | http://172.16.22.139:9195/__upgrade/smoke | HTTP 200，返回诊断上游 JSON 和 `X-Shenyu-Smoke: upstream` |

发布目录为 `/data/shenyu-unicom-2.7.2/releases/20261113-36f7b514f-master`，`current` 已切换到该目录。继续使用 Compose 项目 `shenyu-unicom272` 及其既有 MySQL / Redis 数据卷。

## 更新内容和验证

- 从已完成回归的源码构建 Admin / Bootstrap 的 Maven `release` 分发包，核验 SHA-256 后离线传入服务器。镜像标记为 `20261113-36f7b514f-master`，两个应用容器的源码标签均为 `36f7b514fef9ad92bde25e71a6ac33d193228606`。
- 新镜像准备完成后停止旧应用，备份数据库，再运行已验证的 [MySQL 增量](../db/unicom/upgrade/2.7.2-integrated-to-master-a16746c-mysql.sql)：新增 `agent_gateway_import` 及 `rule_id` 唯一索引，将 `rule.handle` 和 `operation_record_log.context` 扩为 MEDIUMTEXT。
- 既有 2 条 selector、1 条 rule 均保留。新 Gateway 容器启动后，持久化的诊断路由自动恢复并转发成功。
- Admin、Gateway、MySQL、Redis 均为 healthy；新应用容器的重启计数均为 0。后台仍返回 48 项插件，原有插件全部保留。
- 本轮重新创建 Admin / Gateway；MySQL、Redis 和监控 agent 持续运行。站点配置与凭据沿用既有受限文件，不写入源码或发布记录。

部署前源码回归结果见 [同步验证](upstream-sync-verification.json)。打包阶段跳过测试和既有规范门禁；实际运行验证覆盖健康、登录、页面资源、插件查询及 HTTP 转发，没有进行真实业务报文、ES/Kafka 投递或压测。

分发包校验和、镜像 ID、备份校验和及验证时间见 [机器可读部署记录](../deploy/unicom-272/deployed-master-139.json)。

## 备份与回退

切换前数据库备份为 `/data/shenyu-unicom-2.7.2/backups/pre-master-20261113-36f7b514f-master.sql`，已检查 dump 完成标记，文件权限为 0600。

旧 release `/data/shenyu-unicom-2.7.2/releases/20261112-f23dcde45` 及其镜像仍保留。需要应用回退时，在旧 release 目录执行：

```bash
cd /data/shenyu-unicom-2.7.2/releases/20261112-f23dcde45
docker-compose -p shenyu-unicom272 up -d --no-deps admin gateway
docker-compose -p shenyu-unicom272 ps
```

确认旧应用健康后，将 `current` 切回旧 release。本次增量是新增表和字段扩容，应用回退可保留这些结构；整库恢复会覆盖备份之后的写入，需要单独安排。
