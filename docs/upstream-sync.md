# 内部分支同步开源 master

内部整合分支为 `upgrade/unicom-2.7.3-SNAPSHOT`，按当前上游 POM 版本 `2.7.3-SNAPSHOT` 命名（原名 `upgrade/unicom-master`）。本仓库的 `origin` 指向 `apache/shenyu`，`unicom` 指向内网仓库；同步开源代码使用 `origin/master`。

最新同步到开源 master `4a42de5ced4a730fc6985d7a237d7af7f476aa53`，新增 1 个 Swagger 文档地址优先级回归测试，生产 Java 代码和前端资源均未变化。28 项 Admin 测试及其 37 模块构建通过，验证见 [本轮记录](upstream-sync-4a42de5ce.json)。此前前端同步见 [ce2f1cd1e 记录](upstream-sync-ce2f1cd1e.json)，完整同步见 [2026-11-18 同步记录](upstream-sync-2026-11-18.md)。

本轮已更新 139 的 Admin，见 [部署记录](deployment-master-4a42de5ce.md)。

## 日常同步

先提交或妥善保存工作区中的改动，然后执行：

```bash
git switch upgrade/unicom-2.7.3-SNAPSHOT
git fetch origin master
git log --oneline HEAD..origin/master
git merge --no-ff origin/master
```

没有冲突时 Git 会自动完成合并。有冲突时用 `git status` 查看文件，保留内部定制和上游修复，解决后对相应文件执行 `git add`，再运行 `git merge --continue`。决定放弃尚未完成的合并时，可运行 `git merge --abort`。

每次合并都保留上游提交作为祖先，下一次会从新的共同祖先继续比较，已经合入的提交不会重新应用。双方后续修改同一段代码、删除与修改同一文件、重命名或改变接口时，仍可能出现新的冲突。依赖、SQL、认证、插件接口和 CI 的变化也可能自动合并成功，但行为不兼容，仍需编译和回归。

分支名按所跟踪上游的 POM 版本使用 `upgrade/unicom-<version>`，例如 `upgrade/unicom-2.7.3-SNAPSHOT`；上游版本变化时用 `git branch -m <新名称>` 改名并延续原分支历史。

继续使用同一内部分支定期同步，可以减少一次需要处理的差异。版本号、依赖管理、内部模块列表和 SQL 增量需在每次同步后核对。

## 本次同步

- 起点：内部 `a7e6da63198df3a8584c21ec83f575cf4ae44e07`，上次开源基线 `a16746cded4bb29e6dce2391fff3c4f69b4448fc`。
- 新开源基线：`23dc1bd221fa600df1473fdf92f648efe9f9e37d`，新增 12 个提交。
- 文本冲突为 `.github/workflows/ci.yml` 和 `.github/scripts/restore-shenyu-local-repo.sh`。保留发布任务关联 ID、发行产物校验、Maven wrapper 恢复及源码发布任务的 wrapper 预检。
- 根 POM 保持内部版本和依赖基线：`2.7.3-unicom-SNAPSHOT`、Boot `3.5.16`、Shiro `2.2.1`、Jackson `2.21.7`、H2 `2.3.232`、Fastjson `2.0.66`。
- 为 Java 17/21 测试矩阵补齐内部插件分组，将新增插件契约示例的父版本改为内部版本。
- 规则更新测试补齐持久化 selector 信息；配置导出集成测试补齐新增写权限检查需要的授权主体。保留上游权限和跨插件校验。

181 个模块的构建通过；加上独立插件契约示例，共报告 921 项 Java 测试，失败和错误均为 0，3 项因既有禁用标记或缺少外部 JDBC 配置跳过。55 项工作流测试、9 项相关 Python 测试、工作流静态检查及四个核心模块的 Checkstyle 通过。

根 RAT 检查仍被本次未改动的 `db/unicom/unicom-mysql-2.7.2-fresh-id-map.csv` 缺少许可证声明阻断；独立插件契约示例的 RAT 通过。本轮没有运行全仓测试集、Java 21 的 Maven 测试或远程部署。具体结果与执行命令记录在 [同步验证记录](upstream-sync-verification.json)。
