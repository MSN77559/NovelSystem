package org.example.ainovelplatform.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.example.ainovelplatform.DTO.AdminOverviewDTO;
import org.example.ainovelplatform.DTO.AuthorDTO;
import org.example.ainovelplatform.DTO.CategoryDTO;
import org.example.ainovelplatform.DTO.ChapterDTO;
import org.example.ainovelplatform.DTO.CommentDTO;
import org.example.ainovelplatform.DTO.NovelDTO;
import org.example.ainovelplatform.DTO.UserDTO;
import org.example.ainovelplatform.common.Result;
import org.example.ainovelplatform.entity.Category;
import org.example.ainovelplatform.entity.Novel;
import org.example.ainovelplatform.service.AdminService;
import org.example.ainovelplatform.service.CategoryService;
import org.example.ainovelplatform.service.ChapterService;
import org.example.ainovelplatform.service.CommentService;
import org.example.ainovelplatform.service.NovelService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin")
@Tag(name = "管理员", description = "管理员后台管理接口")
public class AdminController {

    @Autowired
    private AdminService adminService;
    @Autowired
    private CategoryService categoryService;
    @Autowired
    private NovelService novelService;
    @Autowired
    private ChapterService chapterService;
    @Autowired
    private CommentService commentService;

    @GetMapping("/overview")
    @Operation(summary = "管理概览与待审数量")
    public Result<AdminOverviewDTO> overview() {
        return Result.success(adminService.overview());
    }

    @GetMapping("/users")
    @Operation(summary = "用户列表")
    public Result<IPage<UserDTO>> listUsers(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页数量") @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "搜索关键词") @RequestParam(required = false) String keyword) {
        return Result.success(adminService.listUsers(page, size, keyword));
    }

    @PutMapping("/users/{id}/status")
    @Operation(summary = "修改用户状态", description = "0-禁用 1-正常")
    public Result<String> updateUserStatus(
            HttpServletRequest request,
            @Parameter(description = "用户ID") @PathVariable Long id,
            @Parameter(description = "状态(0-禁用 1-正常)") @RequestParam Integer status) {
        Long operatorId = (Long) request.getAttribute("userId");
        adminService.updateUserStatus(operatorId, id, status);
        return Result.success();
    }

    @PutMapping("/users/{id}/roles")
    @Operation(summary = "修改用户角色")
    public Result<String> updateUserRoles(
            HttpServletRequest request,
            @Parameter(description = "用户ID") @PathVariable Long id,
            @RequestBody java.util.List<String> roleCodes) {
        Long operatorId = (Long) request.getAttribute("userId");
        adminService.updateUserRoles(operatorId, id, roleCodes);
        return Result.success();
    }

    @GetMapping("/authors/applications")
    @Operation(summary = "作者申请列表")
    public Result<IPage<AuthorDTO>> listAuthorApplications(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页数量") @RequestParam(defaultValue = "10") int size) {
        return Result.success(adminService.listAuthorApplications(page, size));
    }

    @PutMapping("/authors/{id}/review")
    @Operation(summary = "审核作者申请", description = "1-通过 2-拒绝")
    public Result<String> reviewAuthor(
            HttpServletRequest request,
            @Parameter(description = "作者ID") @PathVariable Long id,
            @Parameter(description = "审核状态(1-通过 2-拒绝)") @RequestParam Integer status) {
        Long operatorId = (Long) request.getAttribute("userId");
        adminService.reviewAuthor(operatorId, id, status);
        return Result.success();
    }

    @GetMapping("/categories")
    @Operation(summary = "分类列表(管理员)")
    public Result<List<Category>> listCategories() {
        return Result.success(categoryService.listAllForAdmin());
    }

    @PostMapping("/categories")
    @Operation(summary = "创建分类")
    public Result<String> createCategory(@Valid @RequestBody CategoryDTO dto) {
        categoryService.create(dto);
        return Result.success();
    }

    @PutMapping("/categories/{id}")
    @Operation(summary = "更新分类")
    public Result<String> updateCategory(@Parameter(description = "分类ID") @PathVariable Long id,
                                        @Valid @RequestBody CategoryDTO dto) {
        categoryService.update(id, dto);
        return Result.success();
    }

    @PutMapping("/categories/{id}/status")
    @Operation(summary = "修改分类状态", description = "0-启用 1-停用")
    public Result<String> updateCategoryStatus(@Parameter(description = "分类ID") @PathVariable Long id,
                                              @Parameter(description = "状态(0-启用 1-停用)") @RequestParam Integer status) {
        categoryService.updateStatus(id, status);
        return Result.success();
    }

    @DeleteMapping("/categories/{id}")
    @Operation(summary = "删除分类")
    public Result<String> deleteCategory(@Parameter(description = "分类ID") @PathVariable Long id) {
        categoryService.delete(id);
        return Result.success();
    }

    @GetMapping("/novels")
    @Operation(summary = "小说列表(管理员)")
    public Result<IPage<NovelDTO>> listNovels(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页数量") @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "小说状态") @RequestParam(required = false) Integer status,
            @Parameter(description = "搜索关键词") @RequestParam(required = false) String keyword) {
        return Result.success(novelService.listForAdmin(page, size, status, keyword));
    }

    @PutMapping("/novels/{id}/review")
    @Operation(summary = "审核小说")
    public Result<String> reviewNovel(
            @Parameter(description = "小说ID") @PathVariable Long id,
            @Parameter(description = "审核状态") @RequestParam Integer status,
            @Parameter(description = "审核原因") @RequestParam(required = false) String reason) {
        novelService.changeStatusByAdmin(id, status, reason);
        return Result.success();
    }

    @PutMapping("/novels/{id}/take-down")
    @Operation(summary = "下架小说")
    public Result<String> takeDownNovel(@Parameter(description = "小说ID") @PathVariable Long id) {
        novelService.changeStatusByAdmin(id, Novel.TAKEN_DOWN, null);
        return Result.success();
    }

    @PutMapping("/novels/{id}/republish")
    @Operation(summary = "重新发布小说")
    public Result<String> republishNovel(@Parameter(description = "小说ID") @PathVariable Long id) {
        novelService.changeStatusByAdmin(id, Novel.PUBLISHED, null);
        return Result.success();
    }

    @GetMapping("/novels/{novelId}/chapters/pending")
    @Operation(summary = "待审核章节列表")
    public Result<IPage<ChapterDTO>> listPendingChapters(
            @Parameter(description = "小说ID") @PathVariable Long novelId,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页数量") @RequestParam(defaultValue = "10") int size) {
        return Result.success(chapterService.listPending(novelId, page, size));
    }

    @GetMapping("/chapters/pending")
    @Operation(summary = "全站待审核章节")
    public Result<IPage<ChapterDTO>> listAllPendingChapters(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.success(chapterService.listPending(null, Math.max(1, page), Math.max(1, Math.min(size, 50))));
    }

    @PutMapping("/chapters/{chapterId}/review")
    @Operation(summary = "审核章节")
    public Result<String> reviewChapter(
            @Parameter(description = "章节ID") @PathVariable Long chapterId,
            @Parameter(description = "审核状态") @RequestParam Integer status,
            @Parameter(description = "审核原因") @RequestParam(required = false) String reason) {
        chapterService.reviewByAdmin(chapterId, status, reason);
        return Result.success();
    }

    @PutMapping("/chapters/{chapterId}/take-down")
    @Operation(summary = "下架章节")
    public Result<String> takeDownChapter(@Parameter(description = "章节ID") @PathVariable Long chapterId) {
        chapterService.reviewByAdmin(chapterId, org.example.ainovelplatform.entity.Chapter.TAKEN_DOWN, null);
        return Result.success();
    }

    @GetMapping("/comments")
    @Operation(summary = "评论列表(管理员)")
    public Result<IPage<CommentDTO>> listComments(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页数量") @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "评论状态") @RequestParam(required = false) Integer status) {
        return Result.success(commentService.listForAdmin(page, size, status));
    }

    @PutMapping("/comments/{id}/hide")
    @Operation(summary = "隐藏评论")
    public Result<String> hideComment(@Parameter(description = "评论ID") @PathVariable Long id) {
        commentService.hide(id);
        return Result.success();
    }

    @PutMapping("/comments/{id}/show")
    @Operation(summary = "显示评论")
    public Result<String> showComment(@Parameter(description = "评论ID") @PathVariable Long id) {
        commentService.show(id);
        return Result.success();
    }
}
