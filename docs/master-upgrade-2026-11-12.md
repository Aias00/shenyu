# 从内部 2.7.2 整合版合入 master

本地分支：`upgrade/unicom-master`，版本：`2.7.3-unicom-SNAPSHOT`。

合入固定的官方 master `a16746cded4bb29e6dce2391fff3c4f69b4448fc`。起点为内部已验证部署分支的 `0c3e996e3`；保留正式 2.7.2 `0b69b8df886be458e55a9e1794dc8c1cdae85921` 的发行修复和内部业务定制。

本轮仅修改本地分支。`172.16.22.139` 仍运行此前的 2.7.2 整合版，未更新容器或数据库。

## 分支关系与“55 个提交”的含义

正式版和 master 的共同祖先为 `bac845f23e0814b09e20c78ba6cb8c0c03c13846`。
按提交可达性比较，正式版侧独有 55 条提交、master 侧独有 43 条提交；排除补丁等价提交后为 50 / 38。
这些是 Git 历史统计，不是缺失功能或漏洞修复的数量。不同提交号可以包含相同改动；其中也包含版本坐标、文档、许可证和 CI 改动。

实际代码仍需逐项核对。例如：

| 依赖 | 正式 2.7.2 | 固定 master | 本地合并结果 |
| --- | --- | --- | --- |
| Spring Boot | 3.5.16 | 3.3.1 | 3.5.16 |
| Shiro | 2.2.1 | 1.13.0 | 2.2.1 |
| Jackson Databind | 2.21.7 | 2.15.3 | 2.21.7 |
| H2 | 2.3.232 | 1.4.200 | 2.3.232 |

采用三方合并保留两边改动，不能直接以 master 的文件树覆盖已有内部整合版。本次自动合并没有文本冲突；项目坐标统一为 2.7.3-unicom-SNAPSHOT。

## 本地验证

- Admin、Bootstrap、内部统一响应及依赖组成的 176 个模块完成 clean 重建。
- 45 个测试类、261 项测试通过，失败 / 错误 / 跳过均为 0；覆盖原有内部插件回归，以及新增的匹配观测、旧插件契约、配置契约、AI 请求视图 / 缓存、连接池分组、负载均衡、OpenAPI import mapper 和插件资源事务等。
- shenyu-common、shenyu-admin、shenyu-bootstrap、shenyu-plugin-api-custom 的 Checkstyle 均通过。内部插件原有规范问题未在本轮清理。
- SQL 验证使用隔离的本地 MySQL 8.0，从部署时的 2.7.2 schema 初始化后执行增量脚本两次，验证重复执行、已有内容保留、三个大字段各保存 100,000 字节，以及导入记录 rule_id 唯一约束。
- MySQL 验证容器已移除。没有读取或修改 139 的真实数据库来执行此验证。

机器可读证据见 [master 验证记录](master-upgrade-verification.json)。测试构建使用 Maven wrapper、`-pl shenyu-admin,shenyu-bootstrap,shenyu-plugin/shenyu-plugin-api-custom -am clean test` 和证据文件内列出的测试类；跳过全仓 Checkstyle 门禁后单独运行上述四个模块的规范检查。未运行完整测试集、RAT 或 master 版本的远程部署烟测。

## 数据库增量

相对当前已部署的整合版，只需补齐：

1. `agent_gateway_import` 表和 `rule_id` 唯一约束。
2. `rule.handle` 扩为 MEDIUMTEXT。
3. `operation_record_log.context` 扩为 MEDIUMTEXT。

见 [MySQL 增量脚本](../db/unicom/upgrade/2.7.2-integrated-to-master-a16746c-mysql.sql)。正式 2.7.2 的当前部署已具备 `logged`、`token_version`、registration fencing 和实例唯一约束等结构，不能重跑完整的 `2.7.2-upgrade-2.7.3` 脚本。实际部署时仍需先备份、停 Admin 写入并核对目标 schema。

## PR #8292 与 #8347 的核对

截至本次 GitHub 查询，两者都以 master 为目标，且均未合并：

| PR | 固定 head | 用途 | GitHub 状态 | Checks |
| --- | --- | --- | --- | --- |
| [#8292](https://github.com/apache/shenyu/pull/8292) | `8c866da780393596cbf5d414af8c074e8127d2ae` | 依赖升级、发布修复及许可材料修正 | OPEN / BLOCKED / CHANGES_REQUESTED | 91 success、2 skipped |
| [#8347](https://github.com/apache/shenyu/pull/8347) | `493b2df100b6d411ceec0e6e5a8777e313c8531c` | 手动 RC 构建、验证、签名、Nexus / SVN 暂存与候选 tag 自动化 | OPEN / BLOCKED / CHANGES_REQUESTED | 88 success、2 skipped |

#8292 的根 POM 已采用 Boot 3.5.16、Shiro 2.2.1、Cloud 2025.0.3 等版本，与正式 2.7.2 的主要依赖基线一致；该 PR 仍未进入 master，解释了当前 master 为何保留旧依赖。它不是正式 tag 的整分支 ancestry 合并，不能用提交号数量直接衡量代码是否存在。对比正式 tag 和该 PR，主代码 Java 文件只有 WebConfiguration 的尾斜杠匹配兼容补充存在差异。

#8347 的主要增量是发布流程，PR 本身的依赖基线仍为 Boot 3.3.1 / Shiro 1.13.0。它不负责补齐运行时依赖升级，也不代表正式发布已经完成。

内部适配注意：#8292 当前根 POM 不再管理 `com.alibaba:fastjson` 兼容坐标，而内部 encrypt 模块仍使用该依赖。本地整合继续保留正式版中的兼容依赖管理；不能用 PR 根 POM 覆盖内部根 POM。

以上核对覆盖当前 head、分支关系、依赖、部分相关代码、Checks 和 GitHub review 状态。Checks 成功不代表 PR 已合并或审查已批准；历史 review 评论也不能直接作为当前 head 的已证实缺陷。

未给出两个 PR 的完整 APPROVE 裁决。独立 code-reviewer / architect 两 lane 均因配置的 gpt-5.5 模型不可用而失败；[code-review 技能](/Users/aias/.codex/skills/code-review/SKILL.md)要求“任一 lane 不可用/失败 → 报 independent review unavailable 并阻断批准”，本次不以作者自审代替独立批准。
