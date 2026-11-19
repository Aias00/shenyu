# 上游 4a42de5ce 同步与部署

本地 `upgrade/unicom-2.7.3-SNAPSHOT` 已合入开源 master `4a42de5ced4a730fc6985d7a237d7af7f476aa53`，代码提交为 `722dfa82aeb4af51f2e16e573f5c75ec7f47700f`。

上游新增一项 Swagger 回归测试：当 context path 和根路径均返回 HTTP 200 时，优先导入 context path 文档，不再请求根路径。生产 Java 代码和前端资源相对上次本地同步未变。

## 验证与发布

- 37 个模块完成 Admin 定向回归构建，28 项测试通过，无失败、错误或跳过；Checkstyle 未跳过并通过。
- Maven wrapper 构建完整 Admin 分发包，核对全部 119 个内置静态文件和密码适配器，并通过 294 个第三方 JAR 的附带许可资源检查。
- 139 此前单独部署的控制台 overlay 与当前上游构建产物一致。本次更新完整 Admin 镜像，将前端改为新 JAR 内置资源，沿用现有配置、公钥密钥挂载和 configtree 导入。
- 新 Admin 镜像为 `shenyu-unicom-admin:20261119-722dfa82a-master`。`current` 已指向 `/data/shenyu-unicom-2.7.2/releases/20261119-722dfa82a-master`。
- 网关运行代码相对已部署的 `48f432bcb` 未变化，本次保留 Gateway、MySQL、Redis、诊断上游及监控容器，验证其容器 ID 未变。

| 入口 | 验证 |
| --- | --- |
| http://172.16.22.139:9095/ | Admin healthy / UP；118 个公开静态资源与源码 SHA-256 一致 |
| http://172.16.22.139:9195/actuator/health | Gateway UP |
| http://172.16.22.139:9195/__upgrade/smoke | HTTP 200，诊断上游 JSON 和响应头正确 |

部署前后 13 张业务及账号表的完整行 JSON 指纹一致。原公钥 keyId 保留，正确加密的合成账号请求进入凭据校验并按预期拒绝；匿名访问受保护 API 返回 401。未重置密码，也未执行数据库迁移。

当前管理员密码不可用，因此未执行真实账号的成功登录测试。本轮只执行定向 Admin 测试，未重跑全仓回归或压测；根 RAT 的既有 CSV 许可证问题仍见之前的记录。源码验证与打包命令见 [同步记录](upstream-sync-4a42de5ce.json)，服务器镜像 ID、校验和及验证时间见 [发布证据](../deploy/unicom-272/deployed-139-4a42de5ce.json)。

## 备份和回退

切换前数据库备份为 `/data/shenyu-unicom-2.7.2/backups/pre-20261119-722dfa82a-master.sql`，权限 0600，dump 完成标记与 SHA-256 均已核验。

应用回退时执行：

```bash
cd /data/shenyu-unicom-2.7.2/releases/20261119T012606Z-ui-66c3f0be-relogin
docker-compose -p shenyu-unicom272 up -d --no-deps --no-build --pull never admin
docker-compose -p shenyu-unicom272 ps
```

确认 Admin 健康后将 `current` 切回该目录。本次没有修改数据库结构，应用回退不需要整库恢复。
