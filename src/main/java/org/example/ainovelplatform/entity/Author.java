package org.example.ainovelplatform.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Author {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String penName;
    private String introduction;
    private Integer status;//0=待审核, 1=已通过, 2=已拒绝
    private Long followerCount;
    private LocalDateTime createdAt;
}