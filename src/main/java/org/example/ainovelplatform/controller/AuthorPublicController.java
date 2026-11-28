package org.example.ainovelplatform.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.example.ainovelplatform.DTO.AuthorFollowerDTO;
import org.example.ainovelplatform.DTO.AuthorPublicDTO;
import org.example.ainovelplatform.DTO.NovelDTO;
import org.example.ainovelplatform.common.Result;
import org.example.ainovelplatform.service.AuthorFollowService;
import org.example.ainovelplatform.service.AuthorService;
import org.example.ainovelplatform.service.NovelService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/authors")
@Tag(name = "作者(公开)", description = "作者资料、作品和粉丝列表")
public class AuthorPublicController {

    @Autowired
    private AuthorFollowService authorFollowService;

    @Autowired
    private AuthorService authorService;

    @Autowired
    private NovelService novelService;

    @GetMapping("/{authorId}")
    @Operation(summary = "作者公开资料")
    public Result<AuthorPublicDTO> getProfile(@PathVariable Long authorId) {
        return Result.success(authorService.getPublicProfile(authorId));
    }

    @GetMapping("/{authorId}/novels")
    @Operation(summary = "作者已发布作品")
    public Result<IPage<NovelDTO>> listNovels(
            @PathVariable Long authorId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "8") int size) {
        authorService.getPublicProfile(authorId);
        return Result.success(novelService.listPublishedByAuthor(authorId, Math.max(1, page), Math.max(1, Math.min(size, 50))));
    }
    @GetMapping("/{authorId}/followers")
    @Operation(summary = "作者粉丝列表")
    public Result<IPage<AuthorFollowerDTO>> listFollowers(
            @Parameter(description = "作者ID") @PathVariable Long authorId,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页数量") @RequestParam(defaultValue = "10") int size) {
        return Result.success(authorFollowService.listFollowers(authorId, page, size));
    }
}
