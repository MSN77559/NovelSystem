package org.example.ainovelplatform.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;

@Data
public class UserRole {
    @TableId(type = IdType.INPUT)
    private Long userId;
    private Long roleId;
}