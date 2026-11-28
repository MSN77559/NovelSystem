package org.example.ainovelplatform.DTO;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class FavoriteDTO {
    private Long id;
    private Long novelId;
    private String title;
    private String cover;
    private String introduction;
    private Long categoryId;
    private String categoryName;
    private String authorName;
    private Integer wordCount;
    private Integer chapterCount;
    private Long favoriteCount;
    private Integer status;
    private LocalDateTime createdAt;
}
