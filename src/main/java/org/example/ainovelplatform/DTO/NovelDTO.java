package org.example.ainovelplatform.DTO;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class NovelDTO {
    private Long id;
    private Long authorId;
    private String authorName;
    private String title;
    private String cover;
    private String introduction;
    private Long categoryId;
    private String categoryName;
    private Integer wordCount;
    private Integer chapterCount;
    private Long viewCount;
    private Long favoriteCount;
    private Long commentCount;
    private Float score;
    private Integer status;
    private String rejectedReason;
    private LocalDateTime updatedAt;
    private LocalDateTime createdAt;
}