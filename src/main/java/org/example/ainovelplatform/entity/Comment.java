package org.example.ainovelplatform.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Comment {
    public static final int STATUS_NORMAL = 1;
    public static final int STATUS_HIDDEN = 0;
    public static final int DELETED = 1;
    public static final int NOT_DELETED = 0;

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long userId;
    private Long novelId;
    private Long chapterId;
    private Long rootId;
    private Long parentId;
    private Long replyToUserId;
    private String content;
    private Integer status;
    @TableField("deleted")
    private Integer deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}