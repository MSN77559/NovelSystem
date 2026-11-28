package org.example.ainovelplatform.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.example.ainovelplatform.DTO.CommentDTO;
import org.example.ainovelplatform.DTO.CreateCommentDTO;
import org.example.ainovelplatform.DTO.UpdateCommentDTO;
import org.example.ainovelplatform.common.Result;
import org.example.ainovelplatform.service.CommentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "评论", description = "评论创建/查询/删除")
public class CommentController {

    @Autowired
    private CommentService commentService;

    @PostMapping("/comments")
    @Operation(summary = "创建评论")
    public Result<CommentDTO> create(HttpServletRequest request, @RequestBody @Valid CreateCommentDTO dto) {
        Long userId = (Long) request.getAttribute("userId");
        return Result.success(commentService.create(userId, dto));
    }

    @GetMapping("/novels/{novelId}/comments")
    @Operation(summary = "小说评论列表")
    public Result<IPage<CommentDTO>> listNovelComments(
            @Parameter(description = "小说ID") @PathVariable Long novelId,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页数量") @RequestParam(defaultValue = "10") int size) {
        return Result.success(commentService.listNovelComments(novelId, page, size));
    }

    @GetMapping("/novels/{novelId}/chapters/{chapterId}/comments")
    @Operation(summary = "章节评论列表")
    public Result<IPage<CommentDTO>> listChapterComments(
            @Parameter(description = "小说ID") @PathVariable Long novelId,
            @Parameter(description = "章节ID") @PathVariable Long chapterId,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页数量") @RequestParam(defaultValue = "10") int size) {
        return Result.success(commentService.listChapterComments(novelId, chapterId, page, size));
    }

    /*@PutMapping("/comments/{id}")
    public Result<CommentDTO> update(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestBody @Valid UpdateCommentDTO dto) {
        Long userId = (Long) request.getAttribute("userId");
        return Result.success(commentService.update(userId, id, dto));
    }*/

    @DeleteMapping("/comments/{id}")
    @Operation(summary = "删除评论")
    public Result<String> delete(HttpServletRequest request,
                                @Parameter(description = "评论ID") @PathVariable Long id) {
        Long userId = (Long) request.getAttribute("userId");
        commentService.deleteComment(userId, id);
        return Result.success();
    }
}