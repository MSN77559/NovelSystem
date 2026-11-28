# AI Novel Platform · AI 智能小说平台

基于 Spring Boot 的在线小说平台后端，覆盖读者阅读、作者创作与管理员审核发布流程。

`Java 17` · `Spring Boot 4.0.8` · `MyBatis-Plus 3.5.17` · `MySQL 8` · `Flyway` · `Redis` · `Redisson` · `Caffeine` · `JWT`

## 功能清单

| 模块 | 已实现功能 |
| --- | --- |
| 阅读与发现 | 首页、分类浏览、小说标题搜索、分页与排序、热门／新书／更新榜、章节阅读与前后章导航 |
| 读者互动 | 注册登录、个人资料、收藏、阅读历史、关注作者、书评与楼中楼回复 |
| 作者创作 | 申请成为作者、维护作品与章节、调整章节顺序、提交审核 |
| 管理后台 | 审核作者申请、小说与章节，管理用户角色、分类、作品上架状态和评论显示状态 |

## 后端架构

```mermaid
flowchart TD
    Clients["读者 / 作者 / 管理员"] --> MVC["Spring MVC 拦截器<br/>限流、JWT 校验与角色检查"]
    MVC --> API["REST 控制器<br/>参数校验与统一响应"]
    API --> Services["业务服务<br/>阅读、互动、创作与审核"]
    API --> Errors["全局异常处理"]
    Services --> Mapper["MyBatis-Plus Mapper"]
    Mapper --> MySQL[("MySQL")]
    Services --> Local["Caffeine 本地缓存"]
    Services --> Redis[("Redis")]
    MVC --> Redis
    Redis --> Task["浏览量定时回写"]
    Task --> Mapper
    Flyway["Flyway 启动迁移"] --> MySQL
```

- **权限与会话**　按读者、作者、管理员划分访问权限。密码使用 BCrypt 哈希，登出时将 JWT 会话标记写入 Redis 黑名单。
- **缓存与并发**　分类、新书榜和更新榜使用 Caffeine。小说详情、章节目录与正文、热门榜使用 Redis。小说详情缓存加载与刷新使用 Redisson 分布式锁。
- **数据一致性**　收藏、评论、关注等操作通过事务维护关系与计数。作品变更后在事务提交时失效相关缓存，浏览量先在 Redis 累加，再定时写回 MySQL。

## 环境要求

| 依赖 | 要求 |
| --- | --- |
| Java | JDK 17，启动前可运行 `java -version` 检查 |
| MySQL | 8.x，本地默认 `3306`。应用账号需要目标库的迁移和读写权限 |
| Redis | 启动前确保可连接，本地默认 `127.0.0.1:6379` |
| Maven | 仓库自带 Maven Wrapper。首次使用需要下载 Maven 与依赖 |

## 快速部署

### 1. 准备 MySQL 和 Redis

启动 MySQL 和 Redis，在 MySQL 中创建空数据库。

```sql
CREATE DATABASE novel_system CHARACTER SET utf8mb4;
```

应用启动时会执行 [Flyway 迁移](src/main/resources/db/migration)，创建表结构并初始化角色。新环境直接使用空数据库。接入旧库前请备份并核对表结构，现有配置会将无迁移记录的非空库基线设为 V1，后续迁移会更新小说状态并修改部分表结构。

### 2. 配置当前终端

以下为 PowerShell 示例。请将数据库密码替换为本机账号的实际密码，并按需要调整 MySQL 和 Redis 连接参数。环境变量清单见 [.env.example](.env.example)。

```powershell
$env:DB_URL = 'jdbc:mysql://localhost:3306/novel_system?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai'
$env:DB_USERNAME = 'root'
$env:DB_PASSWORD = '<本地 MySQL 密码>'
$env:REDIS_HOST = '127.0.0.1'
$env:REDIS_PORT = '6379'
$env:REDIS_PASSWORD = ''  # Redis 配置了密码时填写实际值
$jwtBytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($jwtBytes)
$rng.Dispose()
$env:JWT_SECRET = [Convert]::ToBase64String($jwtBytes)
```

在 Linux 或 macOS 上可用 `export` 设置同名环境变量。配置信息保存在当前终端会话中。

### 3. 启动服务

在项目根目录运行对应命令。

| 系统 | 启动命令 |
| --- | --- |
| Windows PowerShell | `.\mvnw.cmd spring-boot:run` |
| Linux / macOS | `sh ./mvnw spring-boot:run` |

默认地址为 `http://localhost:8080`。服务启动后，可用下一节的 `GET /novels` 检查 HTTP 接口和数据库查询。

## 接口演示

### 公开查询

```powershell
$baseUrl = 'http://localhost:8080'
Invoke-RestMethod "$baseUrl/novels?page=1&size=5" | ConvertTo-Json -Depth 6
```

成功时业务码为 `200`，`data.records` 是当前页的小说列表。初始化后的空库返回空列表。导入已发布或已完结的作品后，即可演示小说详情和章节阅读。

### 注册、登录与访问个人资料

在本地演示库中运行下列请求。每次运行会创建一个新的演示账号。

```powershell
$baseUrl = 'http://localhost:8080'
$account = @{
    username = 'demo_' + [Guid]::NewGuid().ToString('N').Substring(0, 10)
    password = [Guid]::NewGuid().ToString('N')
} | ConvertTo-Json

$registered = Invoke-RestMethod "$baseUrl/auth/register" -Method Post -ContentType 'application/json' -Body $account
if ($registered.code -ne 200) { throw $registered.msg }

$login = Invoke-RestMethod "$baseUrl/auth/login" -Method Post -ContentType 'application/json' -Body $account
if ($login.code -ne 200) { throw $login.msg }

Invoke-RestMethod "$baseUrl/users/me" -Headers @{
    Authorization = "Bearer $($login.data.token)"
} | ConvertTo-Json -Depth 4
```

`GET /users/me` 成功时，`data.username` 为刚注册的用户名，`data.roles` 包含 `USER`。应用接口统一使用 `code`、`msg`、`data` 返回业务结果。

更多路由与请求样例见 [接口基线](docs/api-document.md) 和 [HTTP 请求集](src/test/test.http)。项目配置了 `/swagger-ui.html` 和 `/v3/api-docs`。当前 springdoc 2.8.8 与 Spring Boot 4 的官方兼容版本不匹配，演示以本节 REST 请求为准。 [springdoc 兼容矩阵](https://springdoc.org/v2/faq.html#what-is-the-compatibility-matrix-of-springdoc-openapi-with-spring-boot)

## 后续迭代计划

1. **部署与演示**　补齐容器化启动配置和独立演示数据，并验证 OpenAPI 文档生成。
2. **核心链路测试**　覆盖登录鉴权、审核发布、收藏与评论事务、Flyway 空库迁移和缓存失效。
3. **AI 创作与阅读辅助**　优先实现小说简介生成，再探索创作建议与章节摘要。生成内容由作者确认后保存。

[分阶段开发任务书](docs/AI智能小说平台_分阶段开发任务书%20%281%29%20.md) · [启动核对记录](docs/stage-1-startup.md)
