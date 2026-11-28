# 阶段1：启动与数据库核对记录

## 已确认的项目配置

- Java：`pom.xml` 指定 Java 17；Spring Boot：4.0.8；MyBatis-Plus：3.5.17；根包：`org.example.ainovelplatform`。
- 数据库：MySQL，默认库 `novel_system`，默认 JDBC 地址为 `jdbc:mysql://localhost:3306/novel_system?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai`。通过 `DB_URL`、`DB_USERNAME`、`DB_PASSWORD` 配置。
- Redis：默认 `127.0.0.1:6379`；主机、端口和密码由 `REDIS_HOST`、`REDIS_PORT`、`REDIS_PASSWORD` 配置，Spring Data Redis 与 Redisson 共用配置。
- JWT：密钥从 `JWT_SECRET` 读取。运行认证接口时配置足够强的随机密钥。
- 持久化实体：`User`、`Role`、`UserRole`、`Author`、`Category`、`Novel`、`Chapter`、`Favorite`、`ReadingHistory`、`Comment`。表结构由 Flyway 管理，迁移脚本位于 `src/main/resources/db/migration/`：
  - **V1\_\_create_core_schema.sql** — 建立全部核心表。
  - **V2\_\_align_status_and_seed_roles.sql** — 将旧数据库小说状态值对齐到当前枚举编码（1→3 PUBLISHED、2→4 COMPLETED、3→5 TAKEN_DOWN），并初始化 `USER`、`AUTHOR`、`ADMIN` 三个角色。
- Flyway 配置：`application.yml` 中 `flyway.enabled: true`、`baseline-on-migrate: true`、`baseline-version: 1`。新空数据库首次启动自动从 V1 执行全部迁移；已有数据库以 baseline 模式跳过 V1，仅执行 V2 及后续迁移。
- ⚠️ **已有数据库风险提示**：
  - `baseline-on-migrate` 仅将 V1 记入版本历史，**不校验旧库表结构是否与 V1 一致**。若旧库结构与 V1 不同，后续迁移或应用可能出错，启动前须人工核验。
  - V2 会对 `novel` 表执行 UPDATE 修改现有状态数据，此操作不可逆，**已有数据库启动前务必备份 `novel` 表**。

## 启动与验证状态

| 检查项 | 结果 |
|---|---|
| Java 可用 | 当前终端 Java 26；Maven 按 `--release 17` 编译成功，未能在本次环境确认 JDK 17 运行 |
| MySQL TCP `localhost:3306` | 端口可连接；未核验数据库认证、`novel_system` 表结构或业务数据 |
| Redis TCP `localhost:6379` | 不可连接 |
| Maven Wrapper | 已修复空 `Target[0]` 处理；`./mvnw.cmd -DskipTests package` 构建成功 |
| Flyway 迁移 | 已引入 flyway-core + flyway-mysql；V1 建表，V2 对齐小说状态并初始化角色；`baseline-on-migrate: true` 兼容已有数据库 |
| Redisson 与 Spring Boot 兼容 | 原 Redisson 3.19.1 引用 Spring Boot 3 的 RedisProperties，启动时报类缺失；更新为 Redisson 4.0.0（官方发布说明包含 Spring Boot 4.0 集成） |
| 服务启动/HTTP 成功响应 | 未完成；当前 Redis 6379 拒绝连接，应用启动在创建 Redisson 客户端时退出；因此无真实 HTTP 响应 |
| Git 基线提交 | 已完成：`f7ffd7f Initialize AI novel platform baseline` |

在 Redis 可用、应用启动成功并实际请求接口前，不把启动、数据库结构核对或 HTTP 响应标为通过，也不伪造成功响应。MySQL 当前仅确认 TCP 端口可连接，未核验认证、库表元数据或业务数据。

## 阶段1接口请求示例

下面请求可用于应用启动并确认数据库可查询后进行联调。请求及响应格式以控制器实际实现为准。

### 查询分类

```http
GET http://localhost:8080/categories
Accept: application/json
```

### 查询公开小说（分页，可选分类和排序）

```http
GET http://localhost:8080/novels?page=1&size=10&sortBy=score
Accept: application/json
```

排序值支持 `score`、`favoriteCount`、`wordCount`；不传或传入其他值时按更新时间倒序。该接口只返回已发布或已完结作品。

### 查询小说详情

```http
GET http://localhost:8080/novels/{novelId}
Accept: application/json
```

详情接口只接受已发布或已完结小说；不存在或未公开的小说返回业务 404。

## 成功响应记录

```text
尚无实际成功响应：当前环境未能启动应用。启动成功后，将此处替换为真实请求、HTTP 状态码及完整响应体（移除凭据和个人数据）。
```