# 上游 037d6f10b 同步与部署

本地分支 `upgrade/unicom-2.7.3-SNAPSHOT` 已合入开源 master `037d6f10b2394ff8cdbf928dfc4e0bf6d5cb71bb`，代码提交为 `17d62b28e02267c9281e1174092703c16c9e9e13`，应用版本保持 `2.7.3-unicom-SNAPSHOT`。

本轮新增 3 个上游优化：CURRENT 重试模板复用、默认 Reactor Netty 响应的原生响应头复制，以及插件结束时的计时键复用。根 POM、内部插件配置和数据库脚本未变化，合并无冲突。

## 验证与发布

- 179 个模块完成定向回归构建，462 项测试通过；独立插件契约另有 24 项测试及 RAT 通过，总计 486 项，无失败、错误或跳过。
- 7 个相关模块的 Checkstyle 通过，覆盖插件 API、HTTP 客户端、web、common、admin、bootstrap 和内部统一响应。
- Admin / Bootstrap 分发包构建成功，附带许可资源检查通过。核对 Gateway 包中的三个修改类与当前编译输出一致，并确认内部插件齐全；Admin 的 119 个内置静态文件与源码一致。
- 上传分发包并校验 SHA-256 后构建两份服务器镜像。应用停止后备份数据库，随后依次启动新 Admin 和 Gateway。
- 镜像标记为 `20261119-17d62b28e-master`，两个应用容器的 revision 均为完整代码提交。`current` 已切到 `/data/shenyu-unicom-2.7.2/releases/20261119-17d62b28e-master`。
- MySQL、Redis、诊断上游和监控容器未重新创建。应用环境、端口、资源限制、配置挂载和持久密码密钥均保留。

| 服务 | 验证 |
| --- | --- |
| http://172.16.22.139:9095/ | Admin healthy / UP；118 个公开静态资源与源码 SHA-256 一致 |
| http://172.16.22.139:9195/actuator/health | Gateway healthy / UP |
| http://172.16.22.139:9195/__upgrade/smoke | HTTP 200，诊断上游 JSON 和响应头正确 |

部署前后 13 张业务及账号表的完整行 JSON 指纹一致。没有执行数据库迁移或密码重置。原公钥 keyId 保持不变，正确加密的合成账号请求按预期进入凭据校验后拒绝，匿名受保护 API 返回 401。

当前管理员密码不可用，未测试真实账号成功登录。没有运行全仓测试、Java 21 矩阵或生产压测，不据此声称具体性能提升幅度。根 RAT 的既有 CSV 许可证问题仍保留。命令和测试结果见 [同步验证](upstream-sync-037d6f10b.json)，镜像 ID、包校验和及验证时间见 [发布证据](../deploy/unicom-272/deployed-139-037d6f10b.json)。

## 备份与回退

切换前数据库备份为 `/data/shenyu-unicom-2.7.2/backups/pre-20261119-17d62b28e-master.sql`，权限 0600，dump 完成标记和 SHA-256 已核验。

应用回退命令：

```bash
cd /data/shenyu-unicom-2.7.2/releases/20261119-722dfa82a-master
docker-compose -p shenyu-unicom272 up -d --no-deps --no-build --pull never admin gateway
docker-compose -p shenyu-unicom272 ps
```

确认健康后将 `current` 切回该目录。本次无数据库结构变化，应用回退不需要整库恢复。
