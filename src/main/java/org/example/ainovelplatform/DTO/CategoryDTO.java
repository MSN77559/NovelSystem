package org.example.ainovelplatform.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CategoryDTO {
    @NotBlank(message = "分类名称不能为空")
    @Size(max = 50, message = "分类名称最长50个字符")
    private String name;

    @Size(max = 200, message = "分类描述最长200个字符")
    private String description;

    private Long parentId;

    private Integer sort;
}