package org.example.ainovelplatform.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.example.ainovelplatform.common.Result;
import org.example.ainovelplatform.entity.Category;
import org.example.ainovelplatform.service.CategoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/categories")
@Tag(name = "分类(公开)", description = "小说分类，无需登录")
public class CategoryController {

    @Autowired
    private CategoryService categoryService;

    @GetMapping
    @Operation(summary = "分类列表")
    public Result<List<Category>> list() {
        return Result.success(categoryService.listAll());
    }

    @GetMapping("/{id}")
    @Operation(summary = "分类详情")
    public Result<Category> detail(@Parameter(description = "分类ID") @PathVariable Long id) {
        return Result.success(categoryService.getById(id));
    }
}