# AI 小说平台——项目需求与开发任务书

> 项目定位：以开源小说项目 `novel` 的公开项目说明为需求参考，**不直接复刻原项目代码**，从需求分析、数据库设计、接口设计到后端实现逐步独立完成。
>
> 原项目参考：`https://github.com/201206030/novel`
>
> 本文档只作为自己的项目需求与开发任务书，不包含原项目源码。

---

## 1. 项目概述

### 1.1 项目名称

**AI 智能小说平台**

暂定项目名：

`ai-novel-platform`

### 1.2 项目背景

开发一个前后端分离的在线小说平台，为普通读者、作者和平台管理员提供完整的小说内容服务。

平台基础功能包括：

- 小说浏览
- 小说分类
- 小说搜索
- 小说推荐
- 小说排行榜
- 在线阅读
- 评论
- 收藏
- 会员中心
- 充值
- 小说订阅/购买
- 作者创作与作品管理
- 平台后台管理

在基础系统完成后，进一步加入 AI 能力，形成自己的特色项目。

### 1.3 项目目标

通过本项目综合练习：

- Java
- Spring Boot
- MyBatis / MyBatis-Plus
- MySQL
- Spring Security / JWT
- Redis
- Elasticsearch
- RabbitMQ
- 定时任务
- Docker
- Linux 部署
- AI / 大模型 API

最终形成一个能够用于：

- Java 后端实习简历
- 课程设计
- 项目展示
- 后续竞赛二次开发

的完整项目。

---

# 2. 用户角色

系统暂定包含三类核心角色。

## 2.1 普通用户

主要用于阅读和消费小说。

权限：

- 注册
- 登录
- 浏览小说
- 搜索小说
- 查看小说详情
- 阅读章节
- 收藏小说
- 评论
- 查看阅读历史
- 充值
- 购买/订阅章节
- 修改个人信息

---

## 2.2 作者

作者拥有普通用户的基础能力，并增加作品创作相关权限。

权限：

- 作者认证
- 创建作品
- 编辑作品信息
- 发布章节
- 修改章节
- 删除章节
- 管理自己的作品
- 查看作品数据
- 查看评论
- 管理作品状态

---

## 2.3 管理员

负责平台整体运营。

权限：

- 用户管理
- 作者管理
- 小说管理
- 分类管理
- 评论管理
- 新闻管理
- 推荐管理
- 订单/充值管理
- 数据统计
- 内容审核
- 权限管理
- 系统配置

---

# 3. 系统模块

## 3.1 小说门户

面向普通用户。

### 首页

功能：

- 推荐小说
- 热门小说
- 最新小说
- 最新章节
- 小说排行榜
- 小说分类入口

---

## 3.2 小说分类

用户可以按照分类浏览小说。

例如：

- 玄幻
- 都市
- 言情
- 科幻
- 历史
- 武侠
- 游戏
- 悬疑

具体分类由系统管理员维护。

功能：

- 分类列表
- 分类小说列表
- 分页
- 排序
- 条件筛选

---

## 3.3 小说搜索

用户可以搜索小说。

基础要求：

- 根据小说名称搜索
- 根据作者搜索
- 根据分类筛选
- 分页
- 排序

进阶要求：

- Elasticsearch
- 搜索关键词高亮
- 多条件组合搜索
- 搜索结果排序

---

## 3.4 小说详情

展示：

- 小说名称
- 作者
- 封面
- 简介
- 分类
- 状态
- 字数
- 阅读量
- 收藏量
- 最新章节

操作：

- 开始阅读
- 收藏
- 取消收藏
- 评论
- 购买/订阅

---

# 4. 阅读系统

## 4.1 章节目录

用户进入小说后可以查看：

- 第一章
- 第二章
- 第三章
- ...

支持：

- 上一章
- 下一章
- 跳转章节
- 已读章节标记

---

## 4.2 阅读权限

章节可以分为：

- 免费章节
- 付费章节

用户阅读付费章节前需要满足：

- 已购买
- 或拥有相应会员/订阅权限

---

## 4.3 阅读历史

记录用户：

- 阅读过的小说
- 最近阅读章节
- 最近阅读时间

用户可以从个人中心继续阅读。

---

# 5. 用户系统

## 5.1 注册

用户可以使用账号注册。

要求：

- 用户名唯一
- 密码加密存储
- 基本参数校验
- 防止重复注册

---

## 5.2 登录

登录成功后：

- 返回认证 Token
- 前端保存 Token
- 后续请求携带 Token

需要实现：

- 身份认证
- 登录状态校验
- Token 过期处理

---

## 5.3 用户中心

包括：

- 基本资料
- 修改密码
- 收藏列表
- 阅读历史
- 充值记录
- 购买记录
- 评论记录

---

# 6. 收藏系统

用户可以：

- 收藏小说
- 取消收藏
- 查看收藏列表

要求：

- 同一本小说不能重复收藏
- 支持分页
- 记录收藏时间

---

# 7. 评论系统

用户可以对小说发表评论。

功能：

- 发布评论
- 查看评论
- 删除自己的评论
- 管理员删除违规评论

进阶：

- 评论点赞
- 评论分页
- 评论审核
- 敏感词过滤

---

# 8. 充值与订阅

## 8.1 用户余额

用户拥有账户余额。

功能：

- 查看余额
- 充值
- 查看充值记录

> 学习阶段不要求接入真实支付平台，可以使用模拟支付。

---

## 8.2 章节购买

用户可以使用余额购买付费章节。

业务流程：

```text
用户进入付费章节
        ↓
判断是否已经购买
        ↓
已购买 → 直接阅读
        ↓
未购买
        ↓
判断余额
        ↓
余额不足 → 提示充值
        ↓
余额充足
        ↓
扣除余额
        ↓
创建购买记录
        ↓
允许阅读
```

要求考虑：

- 事务
- 重复购买
- 并发扣款
- 订单状态

进阶阶段可以使用 Redis / Redisson 等技术解决并发问题。

---

# 9. 作者系统

## 9.1 作者认证

普通用户可以申请成为作者。

流程：

```text
用户申请
 ↓
填写作者信息
 ↓
管理员审核
 ↓
通过
 ↓
获得作者权限
```

---

## 9.2 作品管理

作者可以：

- 创建小说
- 修改小说信息
- 上传封面
- 修改简介
- 设置分类
- 发布/下架小说

---

## 9.3 章节管理

作者可以：

- 创建章节
- 编辑章节
- 删除章节
- 发布章节
- 修改章节

章节状态：

- 草稿
- 待审核
- 已发布
- 已下架

---

## 9.4 作者数据

作者可以查看：

- 阅读量
- 收藏量
- 评论量
- 作品数量
- 章节数量
- 订阅数据

---

# 10. 管理后台

## 10.1 用户管理

管理员可以：

- 查看用户
- 搜索用户
- 禁用用户
- 解禁用户
- 修改用户角色

---

## 10.2 作者管理

功能：

- 查看作者
- 审核作者申请
- 禁用作者
- 查看作者作品

---

## 10.3 小说管理

功能：

- 查看小说
- 搜索小说
- 修改小说
- 下架小说
- 删除小说
- 审核小说

---

## 10.4 分类管理

管理员可以：

- 创建分类
- 修改分类
- 删除分类
- 调整分类状态

---

## 10.5 评论管理

管理员可以：

- 查看评论
- 删除评论
- 审核评论
- 处理违规内容

---

## 10.6 推荐管理

管理员可以设置：

- 首页推荐
- 热门小说
- 榜单
- 推荐排序

后续可以升级为：

**AI 个性化推荐。**

---

## 10.7 新闻管理

平台可以发布新闻/公告。

功能：

- 创建新闻
- 修改新闻
- 发布新闻
- 下架新闻
- 删除新闻

用户可以查看新闻列表和详情。

---

# 11. 排行榜

提供：

- 热门榜
- 阅读榜
- 收藏榜
- 新书榜
- 推荐榜

排序依据可以包括：

- 阅读量
- 收藏量
- 评论量
- 最近增长量

第一阶段可以直接使用 MySQL 查询。

后续可以使用 Redis 缓存排行榜。

---

# 12. 推荐系统

## 第一阶段：规则推荐

根据：

- 热门程度
- 阅读量
- 收藏量
- 分类
- 最新发布

生成推荐结果。

## 第二阶段：用户个性化推荐

记录用户：

- 阅读历史
- 收藏
- 搜索
- 购买

根据用户行为推荐小说。

## 第三阶段：AI 推荐

使用 AI 对用户兴趣进行分析，生成推荐理由。

示例：

> 根据你最近阅读的玄幻、修仙类小说，为你推荐……

---

# 13. AI 功能

AI 功能作为本项目的核心特色，在基础系统完成后再开发。

## 13.1 AI 小说简介生成

作者输入：

- 小说名称
- 类型
- 人物设定
- 故事概要

AI 自动生成：

- 小说简介
- 推荐标签

---

## 13.2 AI 写作助手

作者输入已有剧情：

```text
主角进入宗门后发现了一块神秘玉佩……
```

AI 可以辅助生成：

- 剧情发展建议
- 人物设定建议
- 章节标题
- 写作提示

---

## 13.3 AI 阅读助手

用户阅读小说时可以：

- 总结当前章节
- 解释人物关系
- 总结前文
- 回答小说内容问题

---

## 13.4 AI 智能客服

用户可以询问：

- 如何充值
- 如何购买章节
- 如何成为作者
- 会员有什么权益

AI 根据平台知识库回答。

后续可以升级为 RAG。

---

# 14. 数据库初步设计

以下仅作为设计任务，不直接复制原项目数据库。

建议自行设计以下表：

```text
user
role
user_role

author
author_apply

novel
novel_category
category

chapter

comment
favorite
reading_history

wallet
recharge_record

order
order_item
chapter_purchase

news

recommendation

operation_log
```

AI 功能后续可以增加：

```text
ai_chat_session
ai_chat_message
ai_generation_record
```

---

# 15. 核心表关系

初步关系：

```text
User
 │
 ├──── Author
 │
 ├──── Favorite ──── Novel
 │
 ├──── ReadingHistory ──── Novel
 │
 ├──── Comment ──── Novel
 │
 ├──── Order
 │
 └──── ChapterPurchase ──── Chapter


Novel
 │
 ├──── Category
 │
 └──── Chapter
```

作者：

```text
User
 ↓
Author
 ↓
Novel
 ↓
Chapter
```

---

# 16. 后端接口规划

接口不要求与原项目保持一致，自己设计。

## 用户

```http
POST /api/auth/register
POST /api/auth/login
POST /api/auth/logout

GET  /api/user/profile
PUT  /api/user/profile
PUT  /api/user/password
```

## 小说

```http
GET    /api/novels
GET    /api/novels/{id}
POST   /api/novels
PUT    /api/novels/{id}
DELETE /api/novels/{id}
```

## 章节

```http
GET    /api/novels/{id}/chapters
GET    /api/chapters/{id}
POST   /api/novels/{id}/chapters
PUT    /api/chapters/{id}
DELETE /api/chapters/{id}
```

## 收藏

```http
POST   /api/favorites
DELETE /api/favorites/{novelId}
GET    /api/favorites
```

## 评论

```http
POST /api/comments
GET  /api/novels/{novelId}/comments
DELETE /api/comments/{id}
```

## 阅读历史

```http
GET  /api/reading-history
POST /api/reading-history
DELETE /api/reading-history/{id}
```

## 订单/充值

```http
POST /api/recharge
GET  /api/recharge/records

POST /api/orders
GET  /api/orders
GET  /api/orders/{id}
```

## 作者

```http
POST /api/author/apply
GET  /api/author/profile

GET  /api/author/novels
POST /api/author/novels
PUT  /api/author/novels/{id}

POST /api/author/chapters
PUT  /api/author/chapters/{id}
```

## 管理后台

```http
GET    /api/admin/users
PUT    /api/admin/users/{id}/status

GET    /api/admin/novels
PUT    /api/admin/novels/{id}/audit

GET    /api/admin/comments
DELETE /api/admin/comments/{id}

GET    /api/admin/statistics
```

---

# 17. 技术路线

## 第一阶段：基础版本

目标：

```text
Spring Boot
MyBatis / MyBatis-Plus
MySQL
JWT
Vue 3
Axios
```

完成：

- 用户
- 小说
- 分类
- 章节
- 阅读
- 评论
- 收藏
- 作者
- 管理员

---

## 第二阶段：Redis

学习并加入：

```text
Redis
Caffeine
Redisson
```

应用：

- 登录状态
- 热门小说缓存
- 小说详情缓存
- 排行榜缓存
- 验证码
- 分布式锁

---

## 第三阶段：搜索

加入：

```text
Elasticsearch
```

完成：

- 小说搜索
- 作者搜索
- 分类筛选
- 搜索关键词高亮

---

## 第四阶段：消息队列

加入：

```text
RabbitMQ
```

用于：

- 异步任务
- 订单相关处理
- 消息通知
- 数据同步

---

## 第五阶段：定时任务

加入：

```text
XXL-JOB
```

例如：

- 定时更新排行榜
- 定时统计数据
- 定时清理过期数据
- 定时同步搜索数据

---

## 第六阶段：Docker

完成：

```text
Spring Boot
MySQL
Redis
Elasticsearch
RabbitMQ
Vue
```

的容器化部署。

---

## 第七阶段：AI

加入：

```text
Spring AI
LLM API
RAG
```

实现：

- AI 简介生成
- AI 写作助手
- AI 阅读助手
- AI 智能客服
- AI 推荐

---

# 18. 开发顺序

**不要一次开发所有模块。**

推荐顺序：

```text
01. 创建 Spring Boot 项目
        ↓
02. 配置 MySQL
        ↓
03. 用户注册
        ↓
04. 用户登录 + JWT
        ↓
05. 小说 CRUD
        ↓
06. 分类
        ↓
07. 章节
        ↓
08. 小说阅读
        ↓
09. 收藏
        ↓
10. 评论
        ↓
11. 阅读历史
        ↓
12. 作者系统
        ↓
13. 管理后台
        ↓
14. 充值/订单/订阅
        ↓
15. Redis
        ↓
16. Elasticsearch
        ↓
17. RabbitMQ
        ↓
18. AI
        ↓
19. Docker
        ↓
20. Linux 部署
```

---

# 19. 第一阶段 MVP

为了避免项目一开始过大，第一版只做：

### 用户

- 注册
- 登录
- JWT
- 个人信息

### 小说

- 小说列表
- 小说详情
- 分类
- 搜索
- 章节
- 阅读

### 互动

- 收藏
- 评论
- 阅读历史

### 作者

- 创建小说
- 发布章节
- 修改作品

### 管理员

- 用户管理
- 小说审核
- 评论管理

完成以上功能后，才进入 Redis / ES / MQ / AI。

---

# 20. 项目质量要求

## 后端

采用：

```text
Controller
    ↓
Service
    ↓
Manager（需要时使用）
    ↓
Mapper
    ↓
MySQL
```

要求：

- 统一返回格式
- 全局异常处理
- 参数校验
- 日志
- JWT 认证
- 权限控制
- DTO / VO
- 分页
- 事务控制

---

## 数据库

要求：

- 合理主键
- 必要索引
- 唯一约束
- 合理字段类型
- 创建时间
- 更新时间
- 状态字段
- 避免明显冗余

---

## Git

建议：

```text
main
dev
feature/user
feature/novel
feature/comment
feature/author
feature/admin
feature/redis
feature/ai
```

每完成一个模块就提交：

```text
feat: 完成用户注册登录
feat: 完成小说模块
feat: 完成评论模块
feat: 增加Redis缓存
feat: 增加AI简介生成
```

---

# 21. 简历项目目标

最终项目名称可以写：

> **AI 智能小说平台**

项目描述：

> 基于 Spring Boot + MyBatis + MySQL 构建前后端分离的在线小说平台，实现用户、作者、管理员三类角色体系，提供小说检索、阅读、评论、收藏、章节订阅、作者创作及后台管理等功能；使用 Redis、Elasticsearch、RabbitMQ 等技术优化缓存、搜索和异步处理，并接入大模型实现 AI 写作助手、智能阅读和客服等功能。

---

# 22. 项目完成标准

达到以下条件，才认为项目真正完成：

### 基础能力

- [ ] 能独立启动后端
- [ ] 能独立启动前端
- [ ] 能独立配置 MySQL
- [ ] 能独立设计数据库
- [ ] 能独立设计 REST API
- [ ] 能解释 Controller / Service / Mapper 分层

### 后端能力

- [ ] JWT 登录
- [ ] 权限控制
- [ ] 参数校验
- [ ] 全局异常处理
- [ ] 事务
- [ ] 分页
- [ ] Redis
- [ ] Elasticsearch
- [ ] RabbitMQ

### 工程能力

- [ ] Git
- [ ] Linux
- [ ] Maven
- [ ] Docker
- [ ] 项目部署
- [ ] API 文档

### AI 能力

- [ ] LLM API 调用
- [ ] Prompt 设计
- [ ] AI 写作助手
- [ ] AI 阅读助手
- [ ] AI 客服
- [ ] RAG（进阶）

---

# 23. 特别说明：本项目的开发原则

**1. 不直接复制原项目源码。**

原项目只作为：

- 需求参考
- 功能参考
- 技术学习参考
- 遇到问题后的参考答案

**2. 优先自己设计。**

先思考：

```text
需求是什么？
 ↓
数据库怎么设计？
 ↓
接口怎么设计？
 ↓
代码怎么写？
```

不会以后再查资料。

**3. 不追求一次完成全部技术。**

先完成：

```text
Spring Boot + MySQL + MyBatis
```

再逐步加入：

```text
JWT
 ↓
Redis
 ↓
ES
 ↓
RabbitMQ
 ↓
AI
 ↓
Docker
```

**4. 最终项目必须能够自己解释。**

面试时至少能够解释：

- 为什么这样设计数据库？
- 为什么使用 Redis？
- Redis 缓存什么？
- 为什么需要 Elasticsearch？
- RabbitMQ 解决什么问题？
- JWT 如何认证？
- 如何保证订单/充值数据的一致性？
- 如何处理并发？
- AI 功能具体如何实现？

---

# 24. 第一项任务

现在不要急着写代码。

第一阶段任务：

```text
需求分析
    ↓
数据库设计
    ↓
确定技术栈
    ↓
创建项目
```

**第一个实际开发任务：自己设计数据库。**

建议先设计：

```text
user
role
novel
category
chapter
comment
favorite
reading_history
author
```

暂时不要设计 Redis、ES、RabbitMQ、AI 相关表。

先把核心业务跑通，再逐步增加复杂技术。




-------------数据库1.0-------------------

                    ┌──────────┐
                    │   user   │
                    └────┬─────┘
                         │
                 ┌───────┴───────┐
                 ↓               ↓
             user_role        author
                 ↓               │
               role              │
                                 ↓
                              novel
                           ┌────┼────┐
                           │    │    │
                           ↓    ↓    ↓
                       chapter  │  favorite
                           │    │
                           │    ↓
                           │  comment
                           │
                           ↓
                    reading_history

novel
│
↓
novel_category
│
↓
category
----------------------------------------