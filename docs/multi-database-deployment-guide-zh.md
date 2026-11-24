# Admin 三数据库部署与自动建表使用指南

本文适用于当前定制分支的 Admin，支持 MySQL、PostgreSQL 和达梦（Dameng）。数据库相关配置只需提供 JDBC URL、用户名和密码，程序会识别数据库类型，并在目标库或 schema 为空时自动创建表和导入初始数据。

对应代码提交：`595ee0c6ea8cb61eae6d27d6dfdeb1699a0623be`。镜像发布及验证记录日期：2026-11-24。

## 1. 镜像与部署关系

| 服务 | 镜像 | 服务端口 | 是否连接数据库 |
| --- | --- | --- | --- |
| Admin 管理服务 | `harbor.dap.local/middleware/shenyu-admin:2.7.3` | 9095 | 是，选择下述三种数据库之一 |
| Gateway 网关 | `harbor.dap.local/middleware/shenyu-gateway:2.7.3` | 9195 | 否，通过 Admin 同步配置并保存在内存中 |

Admin 和 Gateway 是两个独立镜像。本文的数据库配置、自动建表和启动命令均针对 **Admin**；本次数据库适配未更新 Gateway 镜像。

Admin 的 `2.7.3` 标签包含 `linux/amd64` 和 `linux/arm64` 两个平台。Docker 会根据宿主机架构自动选择镜像，无需为 ARM 机器改启动命令。三个 JDBC 驱动已打入两种架构镜像，无需挂载驱动 JAR。

| 数据库 | JDBC 前缀 | 内置驱动版本 | 本次原生数据库验证版本 |
| --- | --- | --- | --- |
| MySQL | `jdbc:mysql:` | Connector/J 8.3.0 | MySQL 8 |
| PostgreSQL | `jdbc:postgresql:` | PostgreSQL JDBC 42.7.11 | PostgreSQL 16 |
| 达梦 | `jdbc:dm:` | DmJdbcDriver18 8.1.3.140 | DM 8.1.3.26 |

拉取和查看多架构索引：

```bash
docker login harbor.dap.local
docker pull harbor.dap.local/middleware/shenyu-admin:2.7.3
docker manifest inspect harbor.dap.local/middleware/shenyu-admin:2.7.3
```

需要明确指定平台时，可使用 `docker pull --platform linux/arm64` 或 `docker pull --platform linux/amd64`，后接同一镜像地址。

`2.7.3` 是可更新的标签。需要固定到本文已验证的镜像时，将镜像引用替换为下列多架构索引摘要，两种架构仍可自动选择：

```text
harbor.dap.local/middleware/shenyu-admin@sha256:c493e51b4acf21ed483f9b97c6e369ef0b9d1e266a75d4fdc9125c988f06fd92
```

## 2. 启动前准备

本指南使用已有的数据库实例，不在 Compose 中启动数据库。先满足以下条件：

1. 运行 Docker 的服务器能够访问 Harbor 和数据库端口，容器内也能解析数据库地址。
2. 提前创建数据库、应用账号及目标 schema，并授予初始化 SQL 所需的权限。
3. 首次安装选择专用空库或空 schema，避免放入其他系统的表、视图或序列。
4. 准备 Admin JWT 签名密钥，以及与 Gateway 一致的 WebSocket 同步 token。

自动建表不会创建数据库实例、数据库或用户，也不会把已有 MySQL 数据自动迁移到 PostgreSQL 或达梦。

以下 SQL 仅为**新建应用库/账号**的准备示例，由具有相应权限的数据库管理员执行。已有库使用已有账号和经确认的权限即可。示例中的密码占位符必须替换为实际密码；不要重复在已有安装上执行创建语句。

### 2.1 MySQL

```sql
CREATE DATABASE shenyu CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'shenyu'@'%' IDENTIFIED BY 'REPLACE_WITH_DATABASE_PASSWORD';
GRANT ALL PRIVILEGES ON shenyu.* TO 'shenyu'@'%';
```

授权范围为 `shenyu` 数据库。`%` 是示例连接来源，实际部署可按容器访问数据库时使用的来源地址设置账号。

### 2.2 PostgreSQL

在管理连接中创建账号和数据库：

```sql
CREATE USER shenyu WITH PASSWORD 'REPLACE_WITH_DATABASE_PASSWORD';
CREATE DATABASE shenyu OWNER shenyu;
```

随后切换连接到新建的 `shenyu` 数据库，确认 `public` schema 已存在，并授予应用账号使用和创建对象的权限：

```sql
GRANT USAGE, CREATE ON SCHEMA public TO shenyu;
```

当前内置 PostgreSQL 建表脚本明确使用 `public`。首次安装的 JDBC URL 应指定 `currentSchema=public`，且该 schema 中没有已有表、视图或序列。选择其他空 schema 会在执行 DDL 前报错。已有非空自定义 schema 会跳过初始化，但不会因此自动迁移或适配其表结构。

PostgreSQL 的 schema 和权限语义可参阅[官方 schema 文档](https://www.postgresql.org/docs/16/ddl-schemas.html)。

### 2.3 达梦

连接到已经运行的达梦实例，创建专用应用用户。以下授权组合已用于本次原生数据库测试：

```sql
CREATE USER SHENYU IDENTIFIED BY "REPLACE_WITH_DATABASE_PASSWORD";
GRANT RESOURCE TO SHENYU;
GRANT EXECUTE ON SYS.DBMS_LOCK TO SHENYU;
```

使用该用户所属的 `SHENYU` schema。Admin 初始化拒绝使用 `SYS`、`SYSDBA`、`SYSAUDITOR`、`SYSSSO` 和 `SYSTEM` 等系统 schema。

达梦初始化使用 `SYS.DBMS_LOCK` 序列化同一 schema 上的并发初始化。管理员可检查该系统包是否已启用：

```sql
SELECT SF_CHECK_SYSTEM_PACKAGE('DBMS_LOCK') FROM DUAL;
```

返回 `1` 表示已启用，返回 `0` 表示未启用。仅在确认缺少该包时，由 DBA 按数据库运维流程创建：

```sql
SP_CREATE_SYSTEM_PACKAGES(1, 'DBMS_LOCK');
```

系统包创建方式和状态返回值见[达梦官方系统包文档](https://eco.dameng.com/document/dm/zh-cn/pm/package-overview.html)。Admin 不会自动创建系统包或给自身授权。

本次验证未要求添加 JDBC 参数 `compatibleMode=oracle`，程序也不会强制添加该参数。

## 3. 准备本地部署文件

以下命令适用于 Linux/macOS shell。部署目录放在代码仓库之外，配置和日志保存在宿主机：

```bash
mkdir -p ~/deploy/shenyu-admin/config ~/deploy/shenyu-admin/logs
cd ~/deploy/shenyu-admin
umask 077
touch admin.env
chmod 600 admin.env
```

目录结构：

```text
shenyu-admin/
├── admin.env
├── compose.yaml
├── config/
│   └── application-deploy.yml
└── logs/
```

### 3.1 环境变量文件

创建 `admin.env`。下面先以 MySQL 为例，第 3.2 节给出 PostgreSQL 和达梦的替换值：

```dotenv
DB_JDBC_URL=jdbc:mysql://db.example.internal:3306/shenyu?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai
DB_USERNAME=shenyu
DB_PASSWORD=REPLACE_WITH_DATABASE_PASSWORD
SHENYU_JWT_SECRETKEY=REPLACE_WITH_RANDOM_JWT_SIGNING_KEY
SHENYU_SYNC_WEBSOCKET_TOKEN=REPLACE_WITH_SHARED_GATEWAY_SYNC_TOKEN
```

`db.example.internal` 是占位地址，替换成容器可访问的数据库 IP 或域名。容器中的 `localhost` 指向容器自身；数据库在另一台机器上时不能填写 `localhost`。

MySQL 示例 URL 沿用当前验证参数；数据库要求 TLS 时，应按站点证书和连接要求调整 JDBC 参数。

JWT 密钥和同步 token 是两项不同用途的配置，可分别运行一次以下命令生成随机值，再填入文件。多个 Admin 实例应使用相同 JWT 密钥；Admin 和 Gateway 应使用相同同步 token。

```bash
openssl rand -hex 32
```

`admin.env` 不需要执行 `source admin.env`。使用 Compose 时，密码包含 `$`、`#` 或空格等字符可按 dotenv 规则使用单引号，例如 `DB_PASSWORD='your$literal#password'`。使用第 4.2 节的 `docker run --env-file` 时，值按字面读取，应填写不带外围引号的原始值。本文的占位值不需要引号；不要把真实凭据提交到 Git。

### 3.2 三种数据库的替换项

选择其中一组替换 `admin.env` 的前三项，其余配置共用。

MySQL：

```dotenv
DB_JDBC_URL=jdbc:mysql://db.example.internal:3306/shenyu?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai
DB_USERNAME=shenyu
DB_PASSWORD=REPLACE_WITH_DATABASE_PASSWORD
```

PostgreSQL：

```dotenv
DB_JDBC_URL=jdbc:postgresql://db.example.internal:5432/shenyu?currentSchema=public
DB_USERNAME=shenyu
DB_PASSWORD=REPLACE_WITH_DATABASE_PASSWORD
```

达梦：

```dotenv
DB_JDBC_URL=jdbc:dm://db.example.internal:5236
DB_USERNAME=SHENYU
DB_PASSWORD=REPLACE_WITH_DATABASE_PASSWORD
```

达梦示例不额外指定 schema，使用登录用户所属的 schema。

### 3.3 Admin 配置文件

创建 `config/application-deploy.yml`：

```yaml
spring:
  datasource:
    url: ${DB_JDBC_URL}
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}
    hikari:
      minimum-idle: 2
      maximum-pool-size: 10

shenyu:
  jwt:
    secret-key: ${SHENYU_JWT_SECRETKEY}
  sync:
    websocket:
      enabled: true
      token: ${SHENYU_SYNC_WEBSOCKET_TOKEN}
```

无需填写 `driver-class-name`、`shenyu.database.dialect`、`init_enable: true` 或 `init_script`。当前镜像会自动选择驱动、方言和初始化脚本。Hikari 连接池参数是本示例的运行配置，不影响数据库类型识别。

如果沿用已有外部配置，切换数据库时应去掉旧的显式驱动/方言和 MySQL 专用连接 SQL（例如 `SET NAMES`）。显式配置的 `init_enable: false` 会继续生效，不会被新镜像覆盖。

这里仅覆盖数据库、JWT 和同步凭据，镜像中默认关闭的观测接口配置会继续生效。若已有 Gateway 使用自定义 WebSocket Origin，沿用与 Gateway `shenyu.sync.websocket.allowOrigin` 一致的 Admin `allowOrigins` 配置；可参照仓库的 [Admin 配置](../deploy/unicom-272/config/admin.yml)和 [Gateway 配置](../deploy/unicom-272/config/gateway.yml)。

## 4. 启动 Admin

以下两种方式选择一种。它们使用同一份 `admin.env`、配置目录和日志目录；首次部署前确认没有同名容器或其他服务占用 9095 端口。

### 4.1 Docker Compose

在部署目录创建 `compose.yaml`：

```yaml
services:
  admin:
    image: harbor.dap.local/middleware/shenyu-admin:2.7.3
    container_name: shenyu-admin
    restart: unless-stopped
    ports:
      - "9095:9095"
    env_file:
      - ./admin.env
    environment:
      SPRING_PROFILES_ACTIVE: mysql,deploy
      SPRING_CONFIG_ADDITIONAL_LOCATION: file:/config/
    volumes:
      - ./config:/config:ro
      - ./logs:/opt/shenyu/logs
    mem_limit: 1280m
    cpus: 2
```

```bash
docker compose config --quiet
docker compose pull admin
docker compose up -d admin
docker compose ps
```

`mysql,deploy` 中的 `mysql` 是镜像默认配置 profile，并不强制数据库类型。`deploy` 中的 JDBC 配置会覆盖默认连接，程序仍会按 JDBC URL 识别 PostgreSQL 或达梦。

### 4.2 Docker Run

在同一部署目录执行：

```bash
docker run -d \
  --name shenyu-admin \
  --restart unless-stopped \
  --memory 1280m \
  --cpus 2 \
  -p 9095:9095 \
  --env-file ./admin.env \
  -e SPRING_PROFILES_ACTIVE=mysql,deploy \
  -e SPRING_CONFIG_ADDITIONAL_LOCATION=file:/config/ \
  --mount "type=bind,source=$(pwd)/config,target=/config,readonly" \
  --mount "type=bind,source=$(pwd)/logs,target=/opt/shenyu/logs" \
  harbor.dap.local/middleware/shenyu-admin:2.7.3
```

上述端口映射应按实际管理网络使用；Admin 是管理入口。Gateway 仍使用其自己的镜像和启动配置，不需要添加任何数据库连接。

## 5. 首次启动和重复启动的行为

| 目标状态 | 程序行为 |
| --- | --- |
| 已创建且为空的应用库/schema | 获取初始化锁，执行建表与初始数据脚本 |
| 已有表、视图等对象，且没有失败标记 | 跳过初始化，保留原有数据 |
| 保留上次初始化失败标记 | 启动失败，阻止自动重试 |
| 配置 `init_enable: false` | 不执行此初始化流程，也不为初始化获取数据库连接；业务运行仍需要数据库 |
| 数据库或用户不存在，或缺少权限 | 连接/初始化失败，需要先完成数据库准备 |

“为空”的检查范围：MySQL 检查表和视图；PostgreSQL 还检查物化视图、外部表和序列；达梦还检查序列、同义词和物化视图。放入测试表或序列也会导致程序跳过首次建表。

程序会先获得对应数据库的会话锁，再检查目标是否为空，锁获取最多等待 60 秒。多个配套 Admin 实例同时启动时会通过此锁协调初始化。

默认脚本已包含在 Admin JAR 内，执行顺序如下，无需在宿主机手工导入：

| 数据库 | 建表脚本 | 初始数据脚本 |
| --- | --- | --- |
| MySQL | `sql-script/mysql/schema.sql` | `sql-script/mysql/unicom-mysql-2.7.2-fresh.sql` |
| PostgreSQL | `sql-script/pg/create-table.sql` | `sql-script/pg/unicom-postgresql-fresh.sql` |
| 达梦 | `sql-script/dm/schema.sql` | `sql-script/dm/unicom-dm-fresh.sql` |

初始数据包含管理账号、插件、菜单、权限及命名空间相关元数据。初始命名空间的插件开关保持关闭；启用业务插件前应配置本站所需的地址和凭据。

使用本文默认脚本全新初始化时，管理页面初始用户名为 `admin`，密码为 `123456`（已与当前三库脚本的 BCrypt 哈希核对）。首次登录后修改该密码；站点自定义脚本或已有库可能使用不同凭据，应以站点设置为准。该密码与数据库账号密码、JWT 密钥和同步 token 无关。

跳过初始化只表示没有执行首次安装脚本，**不表示已有库的表结构已升级到当前代码版本**。从旧版本升级或更换数据库引擎时，需要另行核对、执行对应迁移和数据转换。

### 5.1 显式关闭自动建表

在已有配置的 `shenyu` 节点中添加以下配置，不要在同一 YAML 文件中重复定义 `shenyu`：

```yaml
shenyu:
  database:
    init_enable: false
```

重新创建容器后生效。恢复默认自动建表可删除该设置，或者改为 `true`；已有对象仍会使初始化跳过。

### 5.2 初始化失败标记

| 数据库 | 保留的失败标记表 |
| --- | --- |
| MySQL | `shenyu_mysql_init_in_progress` |
| PostgreSQL / 达梦 | `shenyu_schema_init_in_progress` |

执行 SQL 前创建标记表，全部脚本执行和连接状态恢复成功后才删除。DDL 或进程中断可能留下部分对象，程序不会自动清空这些对象，也不会仅因已有表就把带标记的半成品库当作成功安装。

出现该标记时，先检查错误日志和数据库状态。确认并修复该次初始化涉及的对象后，由维护人员决定何时移除标记；若确认是可废弃的全新安装，可以重新准备专用空库/schema。不要仅为了继续启动直接删除标记。

## 6. 检查启动结果

首先检查容器和管理页面：

```bash
docker ps --filter name=shenyu-admin
curl -fsS -o /dev/null -w '%{http_code}\n' http://127.0.0.1:9095/
```

页面应返回 HTTP 200。再访问 `http://服务器地址:9095/`，登录后检查插件列表、命名空间等页面，确认数据库读取正常。容器显示 `Up` 或静态页面可访问，不能单独证明所有业务读写均正常。

应用日志优先查看宿主机挂载目录：

```bash
tail -n 100 logs/shenyu-admin.log
tail -n 100 logs/shenyu-admin-error.log
```

容器内对应 `/opt/shenyu/logs/shenyu-admin.log` 和 `/opt/shenyu/logs/shenyu-admin-error.log`。当前发行配置将业务日志写入文件，`docker logs shenyu-admin` 可用于补充检查容器启动输出。日志文件使用普通文本格式，无彩色控制码。

首次空库初始化成功时，普通日志包含对应内容：

```text
MySQL empty-catalog initialization completed.
PostgreSQL empty-schema initialization completed.
Dameng empty-schema initialization completed.
```

重复启动时应出现 `automatic schema initialization skipped.`，不会再次导入初始账号或重置插件配置。

也可以使用应用账号连接目标库/schema，执行只读检查：

```sql
SELECT COUNT(*) FROM plugin;
SELECT COUNT(*) FROM plugin WHERE name = 'license';
SELECT COUNT(*) FROM namespace;
```

本文对应版本验证时插件总数为 48，`license` 插件为 1 条；后续版本或自行增删插件后数量可能变化。数据库检查应与实际版本和页面结果一起判断。

当前默认关闭 Admin Actuator、Swagger、Prometheus 和详细 health，不应使用 `/actuator/health` 或 Prometheus 端点作为本文部署的必需就绪条件。

## 7. 更新镜像与重启

已使用本文 Compose 部署的 Admin，可在保留配置和数据库的情况下更新容器：

```bash
docker compose pull admin
docker compose up -d --no-deps --force-recreate admin
```

修改 `admin.env` 后也需要重新创建容器，使新的环境变量生效。只执行 `docker restart` 不会重新读取该文件；如果仅修改挂载的 YAML 文件，可重启同一个容器加载配置：

```bash
docker compose restart admin
```

已有版本升级前应核对数据库迁移要求并保留可恢复备份。自动建表不会执行升级脚本；仅回退应用镜像也不会回退数据库结构或业务数据。

本次镜像发布未重启已有服务器上的 Admin 或 Gateway。运行中的容器需要按自身部署方式更新，才能使用新镜像中的适配代码。

## 8. 常见问题

| 现象 | 排查与处理 |
| --- | --- |
| JDBC 已配置，但连接被拒绝或超时 | 检查容器到数据库的地址、端口、DNS 和访问授权；不要把远端数据库写成 `localhost` |
| 提示驱动类不存在 | 确认拉取并重新创建的是本文对应新镜像；移除旧的显式驱动配置和过期驱动挂载 |
| 达梦提示需要专用 schema | 换成应用账号及其 schema，不能使用系统 schema 初始化 |
| 达梦提示需要 `SYS.DBMS_LOCK` 和 EXECUTE 权限 | DBA 检查系统包状态，并授予应用账号相应执行权限 |
| 达梦出现 `Unable to detect database type`，栈涉及 Spring Integration 初始化器 | 当前代码默认关闭达梦的 Spring Integration 独立建表；检查是否仍运行旧镜像，或外部配置显式开启了 `spring.integration.jdbc.initialize-schema` |
| PostgreSQL 提示只支持 `public` 初始化 | 首次安装选择空的 `public`，并在 JDBC URL 指定 `currentSchema=public` |
| 没有建表，日志显示初始化已跳过 | 检查选定库/schema 是否已有任一表、视图、序列等对象，以及是否连接了错误目标 |
| 提示上次初始化未完成 | 按第 5.2 节检查失败标记和部分对象，修复后处理，不直接绕过保护 |
| 启动提示 JWT 密钥未配置 | 在配置文件中引用有效的 `SHENYU_JWT_SECRETKEY`，并在容器环境中提供该值 |
| 已换镜像但仍不自动建表 | 检查旧外部配置是否保留 `init_enable: false`、错误方言或错误脚本列表 |
| Gateway 无法同步配置 | 检查 Gateway 的 Admin WebSocket 地址、双方 token 和 Origin 配置；Gateway 不需要数据库驱动 |

## 9. 本地交付物与验证依据

本次交付在仓库根目录下保留以下本地镜像归档，可使用 `docker load -i 归档路径` 导入；它们各自对应一个架构，多架构索引保存在 Harbor：

```text
target/multidb-images/595ee0c6ea/amd64/shenyu-admin-2.7.3-amd64.tar
target/multidb-images/595ee0c6ea/arm64/shenyu-admin-2.7.3-arm64.tar
```

发行包位于：

```text
shenyu-dist/shenyu-admin-dist/target/apache-shenyu-2.7.3-unicom-SNAPSHOT-admin-bin.tar.gz
```

这些构建产物位于本机 `target` 目录，不属于 Git 文档交付；重新克隆仓库不会带上这些大文件。可从 Harbor 拉取镜像。

本次适配通过了 93 项定向测试，并完成三种原生数据库上的完整 Admin 首次启动、鉴权查询、分页、命名空间写入、操作日志读写和重启数据保留验证。达梦数据库验证使用 AMD64 实例仿真运行，Admin 业务启动验证使用原生 ARM64；两种架构的镜像均核对了 Java 17 架构及驱动/JAR 哈希。

详细依据：

- [三数据库自动初始化说明（英文）](multi-database-auto-initialization.md)
- [测试、发行包、镜像摘要及源码哈希记录](multi-database-bootstrap-verification.json)
- [三数据库初始化行为规范](../issue-spec/specs/multi-database-bootstrap/spec.md)
