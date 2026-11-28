package org.example.ainovelplatform.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.example.ainovelplatform.DTO.ChapterDTO;
import org.example.ainovelplatform.DTO.NavigationDTO;
import org.example.ainovelplatform.common.Result;
import org.example.ainovelplatform.service.ChapterService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/novels/{novelId}/chapters")
@Tag(name = "章节(公开)", description = "章节目录/阅读/导航，无需登录")
public class ChapterController {

    @Autowired
    private ChapterService chapterService;

    @GetMapping
    @Operation(summary = "章节目录")
    public Result<List<ChapterDTO>> catalog(@Parameter(description = "小说ID") @PathVariable Long novelId) {
        return Result.success(chapterService.listCatalog(novelId));
    }

    @GetMapping("/{chapterId}")
    @Operation(summary = "阅读章节")
    public Result<ChapterDTO> read(@Parameter(description = "小说ID") @PathVariable Long novelId,
                                 @Parameter(description = "章节ID") @PathVariable Long chapterId) {
        return Result.success(chapterService.readChapter(novelId, chapterId));
    }

    @GetMapping("/{chapterId}/navigation")
    @Operation(summary = "章节导航(上/下一章)")
    public Result<NavigationDTO> navigate(@Parameter(description = "小说ID") @PathVariable Long novelId,
                                         @Parameter(description = "章节ID") @PathVariable Long chapterId) {
        return Result.success(chapterService.navigate(novelId, chapterId));
    }
}