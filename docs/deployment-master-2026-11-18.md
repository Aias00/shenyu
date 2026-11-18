# 2026-11-18 内部 master 整合版部署

`172.16.22.139` 的 Admin 和 Gateway 已更新至内部提交 `48f432bcb611be30cf505903db039c0830345754`，包含开源 master `3a7e3ceb36dce4ec81cf883b6f9d41cd34a7002b`。应用版本仍为 `2.7.3-unicom-SNAPSHOT`。

| 服务 | 地址 | 验证 |
| --- | --- | --- |
| 管理后台 | http://172.16.22.139:9095/ | healthy / UP，118 个前端资源与源码 SHA-256 一致 |
| 网关 | http://172.16.22.139:9195/ | healthy / UP |
| 转发验证 | http://172.16.22.139:9195/__upgrade/smoke | HTTP 200，诊断上游 JSON 和响应头正确 |

发布目录为 `/data/shenyu-unicom-2.7.2/releases/20261118-48f432bcb-master`，`current` 已切到该目录。Compose 项目仍为 `shenyu-unicom272`。

## 更新与数据保留

- 使用 Maven wrapper 从合并后的源码构建完整 Admin / Bootstrap 分发包；核验内部插件、密码适配器、前端内容及许可证资源后上传，校验 SHA-256，再构建服务器应用镜像。
- 服务器原先的 Admin 已单独叠加新版前端、密码传输、资源幂等及 AppAuth 修复。这些改动均已进入目标上游。新镜像直接加载完整新 JAR，移除旧密码补丁 JAR 和前端目录的 classpath 优先项。
- 保留原有只读密码密钥挂载、configtree 配置导入、应用环境、9095/9195 端口、内存/CPU 限制及其他挂载。部署前后的公钥 keyId 相同，未重置密码。
- 新包准备好后停止两个应用并备份数据库，再启动新应用。MySQL、Redis、诊断上游和监控容器均未重新创建。
- 本次没有必需的数据迁移；上游 MySQL 差异仅为实例状态字段注释。没有执行全量初始化、旧升级脚本或重写历史状态值。
- 13 张业务/账号相关表的完整行 JSON 指纹在部署前后相同，包括 plugin、resource、permission、dashboard_user、namespace、namespace_plugin_rel、app_auth、auth_path、auth_param、app_auth_request、selector、rule、meta_data。仍有 48 项插件、585 项资源、585 条权限、2 条 selector 和 1 条 rule。

## 验证和限制

Admin、Gateway 健康检查均为 UP，新应用容器的自动重启计数为 0。持久化的诊断路由在新 Gateway 启动后恢复，实际 HTTP 转发成功。全部 118 个公开前端资源与合并后源码一致。

使用原公钥和新的随机 AES 密钥构造有效密码信封，以不存在的合成账号验证请求正常解密并进入凭据校验，返回预期的用户名/密码错误。匿名访问受保护 API 均返回 401。

当前管理员密码曾在其他操作中变更，临时凭据已删除，因此本次没有执行真实管理员账号的成功登录测试。账号及密码所在表的指纹保持不变。没有开展真实业务签名/加解密、ES/Kafka 投递、完整测试集或压测。源码定向回归和既有规范限制见 [同步记录](upstream-sync-2026-11-18.md)。

实际镜像 ID、分发包和备份校验和、表数量及验证时间见 [部署证据](../deploy/unicom-272/deployed-139-2026-11-18.json)。

## 回退

数据库备份为 `/data/shenyu-unicom-2.7.2/backups/pre-20261118-48f432bcb-master.sql`，已核验 dump 完成标记，权限为 0600。

部署前的 release 和镜像均保留。应用回退命令为：

```bash
cd /data/shenyu-unicom-2.7.2/releases/20261118T100645Z-ui-3060035e-appauth-9f97d2a
docker-compose -p shenyu-unicom272 up -d --no-deps --no-build --pull never admin gateway
docker-compose -p shenyu-unicom272 ps
```

确认应用健康后，将 `current` 切回该目录。本次未改数据库结构，应用回退不需要整库恢复；整库恢复会覆盖备份之后的数据写入。
