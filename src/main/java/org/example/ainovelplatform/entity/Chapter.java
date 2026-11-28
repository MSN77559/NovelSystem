package org.example.ainovelplatform.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class Chapter {
    public static final int DRAFT = 0;
    public static final int PENDING_REVIEW = 1;
    public static final int REJECTED = 2;
    public static final int PUBLISHED = 3;
    public static final int TAKEN_DOWN = 4;

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long novelId;
    private Integer chapterNo;
    private String title;
    private String content;
    private Integer wordCount;
    private Integer isFree;
    private BigDecimal price;//0为付费
    private Integer status;
    private String rejectedReason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}