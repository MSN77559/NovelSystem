package org.example.ainovelplatform.common;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ErrorCode {

    SUCCESS(200, "success"),

    // ==================== 400 参数错误 ====================
    PARAM_VALIDATION_FAILED(400, "参数校验失败"),
    PARAM_INVALID(400, "请求参数无效"),
    OLD_PASSWORD_ERROR(400, "旧密码错误"),
    CATEGORY_NAME_DUPLICATE(400, "同级分类名称已存在"),

    // ==================== 401 认证错误 ====================
    UNAUTHORIZED(401, "未登录，请先登录"),
    TOKEN_EXPIRED(401, "登录已失效，请重新登录"),
    TOKEN_INVALID(401, "登录已过期或无效，请重新登录"),
    LOGIN_FAILED(401, "用户名或密码错误"),

    // ==================== 403 权限错误 ====================
    FORBIDDEN(403, "无权限访问"),
    NO_AUTHOR_PERMISSION(403, "无作者权限"),
    NO_ADMIN_PERMISSION(403, "无管理员权限"),
    NO_MODIFY_PERMISSION(403, "无权修改该小说"),
    NO_OPERATION_PERMISSION(403, "无权操作"),
    NO_MODIFY_OTHER_COMMENT(403, "无权修改他人评论"),
    ACCOUNT_DISABLED(403, "账号已被禁用"),

    // ==================== 404 资源不存在 ====================
    NOT_FOUND(404, "资源不存在"),
    CATEGORY_NOT_FOUND(404, "分类不存在"),
    NOVEL_NOT_FOUND(404, "小说不存在"),
    CHAPTER_NOT_FOUND(404, "章节不存在"),
    COMMENT_NOT_FOUND(404, "评论不存在"),
    AUTHOR_NOT_FOUND(404, "作者不存在或未通过审核"),
    READING_HISTORY_NOT_FOUND(404, "阅读记录不存在"),

    // ==================== 429 限流 ====================
    RATE_LIMITED(429, "请求过于频繁，请稍后再试"),

    // ==================== 500 业务错误 ====================
    INTERNAL_ERROR(500, "系统繁忙，请稍后再试"),
    BUSINESS_ERROR(500, "业务处理失败"),
    AUTHOR_DATA_ERROR(500, "作者数据异常，请联系管理员"),
    SYSTEM_ROLE_NOT_INIT(500, "系统角色未初始化，请联系管理员"),
    SYSTEM_AUTHOR_ROLE_NOT_INIT(500, "系统AUTHOR角色未初始化，请联系管理员"),
    SERVICE_BUSY(500, "服务繁忙，请稍后重试"),
    CREATE_FAILED(500, "创建失败，请稍后重试"),

    // ---------- 分类业务 ----------
    PARENT_CATEGORY_NOT_FOUND(500, "父分类不存在"),
    CATEGORY_CANNOT_MOVE_TO_CHILD(500, "不能将分类移动到其子分类下"),
    STATUS_VALUE_INVALID(500, "状态值无效，只能为0或1"),
    CATEGORY_HAS_CHILDREN(500, "该分类下存在子分类，无法删除"),

    // ---------- 小说业务 ----------
    NOVEL_STATUS_NOT_ALLOW_MODIFY(500, "当前小说状态不允许修改"),
    NOVEL_TITLE_REQUIRED(500, "小说标题不能为空"),
    NOVEL_INTRO_REQUIRED(500, "小说简介不能为空"),
    NOVEL_CATEGORY_REQUIRED(500, "请选择小说分类"),
    NOVEL_SUB_CATEGORY_INVALID(500, "请选择有效的二级分类"),
    AUTHOR_NOT_APPROVED(500, "作者尚未通过审核，不能提交小说"),

    // ---------- 章节业务 ----------
    CHAPTER_NUM_MUST_POSITIVE(500, "章节序号必须大于0"),

    // ---------- 阅读业务 ----------
    READING_PROGRESS_INVALID(500, "阅读进度必须在0-100之间"),
    NOVEL_NOT_READABLE(500, "该小说不可阅读"),
    CHAPTER_NOT_BELONG_NOVEL(500, "章节不属于该小说"),
    CHAPTER_NOT_PUBLISHED(500, "该章节未发布"),

    // ---------- 收藏业务 ----------
    NOVEL_NOT_FAVORABLE(500, "该小说不可收藏"),

    // ---------- 评论业务 ----------
    NOVEL_NOT_COMMENTABLE(500, "该小说不可评论"),
    CHAPTER_NOT_COMMENTABLE(500, "该章节不可评论"),
    COMMENT_MUST_SPECIFY_ROOT(500, "回复评论必须指定根评论"),
    ROOT_COMMENT_NOT_FOUND(500, "根评论不存在"),
    ROOT_COMMENT_INVALID(500, "根评论不合法"),
    CROSS_NOVEL_REPLY(500, "不能跨小说回复"),
    COMMENT_HIDDEN_CANNOT_REPLY(500, "该评论已被隐藏，无法回复"),
    PARENT_COMMENT_NOT_FOUND(500, "父评论不存在"),
    PARENT_ROOT_MISMATCH(500, "父评论与根评论不匹配"),
    CROSS_AREA_REPLY(500, "不能跨评论区域回复"),
    COMMENT_DELETED_CANNOT_REPLY(500, "该评论已删除，无法回复"),
    COMMENT_CONTENT_REQUIRED(500, "评论内容不能为空"),
    COMMENT_CONTENT_TOO_LONG(500, "评论内容不能超过1000字"),
    COMMENT_CONTENT_ILLEGAL(500, "评论内容不合法"),
    COMMENT_USER_DELETED_CANNOT_RECOVER(500, "该评论已被用户删除，无法恢复"),
    NO_DELETE_PERMISSION(500, "无权删除该评论"),

    // ---------- 用户/作者业务 ----------
    USERNAME_EXISTS(500, "用户名已存在"),
    USER_NOT_FOUND(500, "用户不存在"),
    AUTHOR_APPLY_PENDING(500, "您已提交作者申请，请等待审核"),
    ALREADY_AUTHOR(500, "该用户已是作者"),
    PEN_NAME_EXISTS(500, "笔名已存在"),
    ALREADY_AUTHOR_OR_PEN_NAME_EXISTS(500, "该用户已是作者或笔名已存在"),
    CANNOT_MODIFY_SELF_STATUS(500, "不能修改自己的账号状态"),
    CANNOT_REMOVE_SELF_ADMIN(500, "不能移除自己的管理员角色"),
    ROLE_CODE_NOT_FOUND(500, "角色编码不存在"),
    AUTHOR_RECORD_NOT_FOUND(500, "作者记录不存在"),
    APPLICATION_ALREADY_PROCESSED(500, "该申请已处理"),
    REVIEW_STATUS_INVALID(500, "审核状态无效，1=通过，2=拒绝");

    private final int code;
    private final String msg;
}
