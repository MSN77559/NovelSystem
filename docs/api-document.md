# 接口基线（阶段 0）

接口来源：当前 `src/main/java/org/example/ainovelplatform/controller`。所有接口返回 `Result<T>`：`code` 为业务码，`msg` 为提示，`data` 为结果。成功时 `code=200`、`msg=success`。登录接口返回的 token 用于需认证接口的 `Authorization: Bearer <token>` 请求头。分页参数通常为 `page`（默认 1）、`size`（按接口默认值）。

## 作者接口

| 方法 | 路径 | 认证 | 说明 |
|---|---|---|---|
| POST | `/author/register` | 登录 | 提交作者注册资料 |
| GET | `/author/profile` | 登录 | 查询当前用户作者资料 |
| PUT | `/author/profile` | 登录 | 更新作者资料 |
| POST | `/author/novels` | 作者 | 创建小说；`submit` 默认为 `false` |
| PUT | `/author/novels/{id}` | 作者 | 更新自己的小说 |
| GET | `/author/novels` | 作者 | 分页查询自己的小说 |
| POST | `/author/novels/{novelId}/chapters` | 作者 | 创建章节；`submit` 默认为 `false` |
| PUT | `/author/novels/{novelId}/chapters/{chapterId}` | 作者 | 更新章节 |
| PUT | `/author/novels/{novelId}/chapters/{chapterId}/submit` | 作者 | 提交章节审核 |
| DELETE | `/author/novels/{novelId}/chapters/{chapterId}` | 作者 | 删除章节 |
| GET | `/author/novels/{novelId}/chapters` | 作者 | 分页查询小说章节 |
| PUT | `/author/novels/{novelId}/chapters/{chapterId}/order` | 作者 | 调整章节顺序 |

认证要求依据 `WebConfig` 拦截器配置；作者权限接口由作者拦截器检查。

## 其他已实现接口分组

- 认证与个人资料：`UserController`（注册、登录、退出、当前用户资料、密码修改）。
- 收藏与阅读记录：`UserController`（收藏增删查、收藏状态、阅读进度与历史）。
- 小说和分类浏览：`NovelController`、`CategoryController`。
- 章节目录、正文和导航：`ChapterController`。
- 评论：`CommentController`。
- 管理端：`AdminController`，统一前缀 `/admin`。

完整 DTO 字段、分页返回和业务错误细节以控制器与 DTO 当前实现为准；后续阶段按功能补充详细接口文档。
