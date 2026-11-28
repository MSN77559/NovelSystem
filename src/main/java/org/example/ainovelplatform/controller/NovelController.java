package org.example.ainovelplatform.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.example.ainovelplatform.DTO.NovelDTO;
import org.example.ainovelplatform.common.Result;
import org.example.ainovelplatform.service.NovelService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/novels")
@Tag(name = "小说(公开)", description = "小说列表和详情，无需登录")
public class NovelController {

    @Autowired
    private NovelService novelService;

    @GetMapping
    @Operation(summary = "小说列表")
    public Result<IPage<NovelDTO>> list(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页数量") @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "分类ID") @RequestParam(required = false) Long categoryId,
            @Parameter(description = "搜索关键词") @RequestParam(required = false) String keyword,
            @Parameter(description = "排序字段") @RequestParam(required = false) String sortBy) {
        return Result.success(novelService.list(page, size, categoryId, keyword, sortBy));
    }

    @GetMapping("/{id}")
    @Operation(summary = "小说详情")
    public Result<NovelDTO> detail(@Parameter(description = "小说ID") @PathVariable Long id) {
        return Result.success(novelService.detail(id));
    }
}