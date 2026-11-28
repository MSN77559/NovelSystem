package org.example.ainovelplatform.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AuthorFollow {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long authorId;
    private LocalDateTime createdAt;
}