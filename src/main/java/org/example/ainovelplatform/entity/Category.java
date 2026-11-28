package org.example.ainovelplatform.entity;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;

@Data
public class Category{
        public static final int STATUS_ENABLED = 0;
        public static final int STATUS_DISABLED = 1;

        @TableId(type = IdType.AUTO)
        private Long id;
        private String name;
        private String description;
        private Long parentId;
        private Integer sortOrder;
        private Integer status;
        private Integer level;
}
