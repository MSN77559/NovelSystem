package org.example.ainovelplatform.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.example.ainovelplatform.DTO.AuthorDTO;
import org.example.ainovelplatform.DTO.ChapterDTO;
import org.example.ainovelplatform.DTO.NovelDTO;
import org.example.ainovelplatform.common.Result;
import org.example.ainovelplatform.entity.Author;
import org.example.ainovelplatform.service.AuthorService;
import org.example.ainovelplatform.service.ChapterService;
import org.example.ainovelplatform.service.NovelService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/author")
@Tag(name = "作者", description = "作者注册/信息/小说管理/章节管理")
public class AuthorController {

    @Autowired
    private AuthorService authorService;
    @Autowired
    private NovelService novelService;
    @Autowired
    private ChapterService chapterService;

    @PostMapping("/register")
    @Operation(summary = "作者注册申请")
    public Result<String> register(@RequestBody AuthorDTO authorDTO, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        authorDTO.setUserId(userId);
        authorService.register(authorDTO);
        return Result.success();
    }

    @GetMapping("/profile")
    @Operation(summary = "获取作者信息")
    public Result<AuthorDTO> getProfile(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        Author author = authorService.getProfile(userId);
        if (author == null) {
            return Result.success(null);
        }
        AuthorDTO dto = new AuthorDTO();
        dto.setId(author.getId());
        dto.setPenName(author.getPenName());
        dto.setIntroduction(author.getIntroduction());
        dto.setStatus(author.getStatus());
        dto.setCreatedAt(author.getCreatedAt());
        return Result.success(dto);
    }

    @PutMapping("/profile")
    @Operation(summary = "更新作者信息")
    public Result<String> updateProfile(@RequestBody AuthorDTO authorDTO, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        authorService.updateProfile(userId, authorDTO);
        return Result.success();
    }

    @PostMapping("/novels")
    @Operation(summary = "创建小说", description = "submit=true 时同时提交审核")
    public Result<Long> createNovel(
            @RequestBody NovelDTO novelDTO,
            @Parameter(description = "是否同时提交审核") @RequestParam(defaultValue = "false") boolean submit,
            HttpServletRequest request) {
        Long authorId = (Long) request.getAttribute("authorId");
        return Result.success(novelService.create(authorId, novelDTO, submit));
    }

    @PutMapping("/novels/{id}")
    @Operation(summary = "更新小说")
    public Result<String> updateNovel(@Parameter(description = "小说ID") @PathVariable Long id,
                                     @RequestBody NovelDTO novelDTO, HttpServletRequest request) {
        Long authorId = (Long) request.getAttribute("authorId");
        novelService.update(authorId, id, novelDTO);
        return Result.success();
    }

    @GetMapping("/novels")
    @Operation(summary = "我的小说列表")
    public Result<IPage<NovelDTO>> listMyNovels(HttpServletRequest request,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页数量") @RequestParam(defaultValue = "10") int size) {
        Long authorId = (Long) request.getAttribute("authorId");
        return Result.success(novelService.listByAuthor(authorId, page, size));
    }

    @PostMapping("/novels/{novelId}/chapters")
    @Operation(summary = "创建章节", description = "submit=true 时同时提交审核")
    public Result<Long> createChapter(
            @Parameter(description = "小说ID") @PathVariable Long novelId,
            @RequestBody ChapterDTO chapterDTO,
            @Parameter(description = "是否同时提交审核") @RequestParam(defaultValue = "false") boolean submit,
            HttpServletRequest request) {
        Long authorId =(Long) request.getAttribute("authorId");
        return Result.success(chapterService.create(authorId, novelId, chapterDTO, submit));
    }

    @PutMapping("/novels/{novelId}/chapters/{chapterId}")
    @Operation(summary = "更新章节")
    public Result<String> updateChapter(
            @Parameter(description = "小说ID") @PathVariable Long novelId,
            @Parameter(description = "章节ID") @PathVariable Long chapterId,
            @RequestBody ChapterDTO chapterDTO,
            HttpServletRequest request) {
        Long authorId = (Long) request.getAttribute("authorId");
        chapterService.update(authorId, novelId, chapterId, chapterDTO);
        return Result.success();
    }

    @PutMapping("/novels/{novelId}/chapters/{chapterId}/submit")
    @Operation(summary = "提交章节审核")
    public Result<String> submitChapter(
            @Parameter(description = "小说ID") @PathVariable Long novelId,
            @Parameter(description = "章节ID") @PathVariable Long chapterId,
            HttpServletRequest request) {
        Long authorId = (Long) request.getAttribute("authorId");
        chapterService.submit(authorId, novelId, chapterId);
        return Result.success();
    }

    @DeleteMapping("/novels/{novelId}/chapters/{chapterId}")
    @Operation(summary = "删除章节")
    public Result<String> deleteChapter(
            @Parameter(description = "小说ID") @PathVariable Long novelId,
            @Parameter(description = "章节ID") @PathVariable Long chapterId,
            HttpServletRequest request) {
        Long authorId = (Long) request.getAttribute("authorId");
        chapterService.delete(authorId, novelId, chapterId);
        return Result.success();
    }

    @GetMapping("/novels/{novelId}/chapters")
    @Operation(summary = "章节列表(作者)")
    public Result<IPage<ChapterDTO>> listChapters(
            @Parameter(description = "小说ID") @PathVariable Long novelId,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页数量") @RequestParam(defaultValue = "50") int size,
            HttpServletRequest request) {
        Long authorId = (Long) request.getAttribute("authorId");
        return Result.success(chapterService.listByAuthor(authorId, novelId, page, size));
    }

    @PutMapping("/novels/{novelId}/chapters/{chapterId}/order")
    @Operation(summary = "调整章节顺序")
    public Result<String> reorderChapter(
            @Parameter(description = "小说ID") @PathVariable Long novelId,
            @Parameter(description = "章节ID") @PathVariable Long chapterId,
            @RequestBody java.util.Map<String, Integer> body,
            HttpServletRequest request) {
        Long authorId = (Long) request.getAttribute("authorId");
        chapterService.reorder(authorId, novelId, chapterId, body.get("targetNo"));
        return Result.success();
    }

}