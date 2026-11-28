package org.example.ainovelplatform.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.example.ainovelplatform.DTO.HomeDTO;
import org.example.ainovelplatform.common.Result;
import org.example.ainovelplatform.service.HomeService;
import org.example.ainovelplatform.service.NovelService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "首页", description = "首页数据，无需登录")
public class HomeController {

    @Autowired
    private HomeService homeService;

    @GetMapping("/home")
    @Operation(summary = "首页数据")
    public Result<HomeDTO> home() {
        return Result.success(homeService.home());
    }
}