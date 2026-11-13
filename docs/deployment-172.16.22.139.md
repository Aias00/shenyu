# 内部 ShenYu 2.7.2 部署记录

当前服务已更新至内部 master 整合版 `2.7.3-unicom-SNAPSHOT` / `36f7b514f`，见 [最新部署记录](deployment-master-172.16.22.139.md)。以下保留首次 2.7.2 部署的历史信息。

已在 `172.16.22.139` 完成独立单机部署，Admin、Gateway、MySQL、Redis 均健康运行。

| 入口 | 地址 | 验证 |
| --- | --- | --- |
| 管理后台 | http://172.16.22.139:9095/ | 页面、JS/CSS、管理员登录均成功 |
| 网关 | http://172.16.22.139:9195/ | Actuator health 为 UP |
| 转发验证 | http://172.16.22.139:9195/__upgrade/smoke | 返回测试上游 JSON，HTTP 200 |

管理员账号为 `admin`。密码为站点单独生成，保存在执行机器仓库本地 `.git/deploy-139/admin-access.txt`，权限 0600，未写入 Git。JWT 密钥、WebSocket 同步 token、数据库及 Redis 密码同样单独生成。

部署目录为 `/data/shenyu-unicom-2.7.2`，`current` 指向已验证的 release。Compose 项目名为 `shenyu-unicom272`；MySQL 3306、Redis 6379、诊断上游 80 仅在容器网络内开放。既有 `beszel-agent` 持续运行。

## 版本与构建

- 应用版本：`2.7.2-unicom-SNAPSHOT`；应用分发包源码提交为 `f23dcde45`。
- 部署配置及新库 seed 修正提交：`38841ea60`。
- Docker 26.1.0，Docker Compose 2.26.1，Temurin Java 17.0.15。
- MySQL 8.0.46、MySQL Connector/J 8.3.0、Redis 8.2.2。
- Admin / Gateway 镜像均以 release 标识 `20261112-f23dcde45` 标记。完整镜像 ID、分发包 SHA-256、备份位置及验证时间见 [机器可读部署记录](../deploy/unicom-272/deployed-139.json)。

远程无法直接访问 Docker Hub，基础镜像从本地下载后离线传入。应用采用本分支的 Maven `release` 分发包构建镜像，未推送镜像仓库或 Git 远端。

## 已完成验证

1. Admin 和 Gateway 的 `/actuator/health` 从执行机器访问均返回 HTTP 200 / UP。
2. 新管理员密码登录成功并取得 token；后台 HTML、JavaScript 和 CSS 返回 HTTP 200。
3. namespace 插件接口返回 48 项插件，包含全部 9 项内部插件。
4. 通过注册接口创建诊断服务的 metadata 和 upstream，网关实际转发到容器内 Nginx，响应包含 `X-Shenyu-Smoke: upstream`。
5. 重启 Gateway 后诊断路由自动恢复，验证 MySQL 持久化、Admin 全量同步和网关缓存重建链路。
6. 新库内部 seed 共 282 行：9 个 plugin、84 个 plugin_handle、90 个 resource、90 个 permission、9 个 namespace_plugin_rel。元数据 ID 映射 273 条，配置 JSON 合法，权限和插件关系无悬空引用。
7. 已创建站点数据库备份并激活 `current` 链接。备份文件及凭据均位于受限目录。

## 部署中修复的兼容问题

- 移除合并产生的重复 MyBatis `AppAuthMapper.findByNamespaceIds` 映射，已有 `ExistenceProbeDialectTest` 的两个方言用例通过，并验证所有 mapper 内 statement ID 唯一。
- 新库 seed 按旧版 INSERT IGNORE 的首条优先语义处理 8 个重复字段定义，并排除 10 个指向不存在资源的权限记录；保留 9 个公开 plugin ID，其余元数据使用独立 ID 范围。
- 上游分发包将 MySQL 驱动作为 provided 依赖，运行 MySQL profile 时需要额外驱动。本部署以只读文件挂载驱动到 Admin 的 `ext-lib`，已验证数据库连接和服务启动。

本次为新建数据库部署。内部业务插件已注册，默认 namespace 中保持初始关闭状态；真实签名应用、token 用户数据、许可证、加解密配置和 ES/Kafka 目标需按业务接入配置。既有内部数据库的原地迁移、完整测试集、存量 Checkstyle 问题、真实 ES/Kafka 投递和压测仍属于后续升级工作。

运维、备份和回退命令见 [部署说明](../deploy/unicom-272/README.md)。详细应用日志位于 Admin 容器 `/opt/shenyu/logs/`。
