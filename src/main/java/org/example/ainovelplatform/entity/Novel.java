package org.example.ainovelplatform.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Novel {
    public static final int DRAFT = 0;
    public static final int PENDING_REVIEW = 1;
    public static final int REJECTED = 2;
    public static final int PUBLISHED = 3;
    public static final int COMPLETED = 4;
    public static final int TAKEN_DOWN = 5;

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long authorId;
    private Long categoryId;
    private String title;
    private String cover;
    private String introduction;
    private Integer status;
    private String rejectedReason;
    private Integer wordCount;
    private Integer chapterCount;
    private Long viewCount;
    private Long favoriteCount;
    private Long commentCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private float score;
}