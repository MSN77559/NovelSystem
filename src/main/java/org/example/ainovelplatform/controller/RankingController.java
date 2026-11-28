package org.example.ainovelplatform.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.example.ainovelplatform.DTO.NovelDTO;
import org.example.ainovelplatform.common.RankingType;
import org.example.ainovelplatform.common.Result;
import org.example.ainovelplatform.service.RankingCacheService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/rankings")
@Tag(name = "排行榜", description = "小说排行榜，无需登录")
public class RankingController {

    @Autowired
    private RankingCacheService rankingCacheService;

    @GetMapping
    @Operation(summary = "排行榜", description = "type: HOT-热门, NEW-新书, UPDATE-更新")
    public Result<List<NovelDTO>> ranking(
            @Parameter(description = "排行榜类型(HOT/NEW/UPDATE)") @RequestParam RankingType type,
            @Parameter(description = "返回数量") @RequestParam(defaultValue = "50") int limit) {
        return Result.success(rankingCacheService.ranking(type, limit));
    }
}