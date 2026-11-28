package org.example.ainovelplatform.DTO;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class ChapterDTO {
    private Long id;
    private Long novelId;
    private Integer chapterNo;
    private String title;
    private String content;
    private Integer wordCount;
    private Integer isFree;
    private BigDecimal price;
    private Integer status;
    private String rejectedReason;
    private String paidHint;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}