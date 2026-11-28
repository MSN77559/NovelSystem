package org.example.ainovelplatform.entity;

import lombok.Data;
import org.example.ainovelplatform.DTO.NovelDTO;

import java.time.LocalDateTime;

@Data
public class NovelDetailCacheData {
    private NovelDTO data;
    private LocalDateTime expireTime;

    // 是否为不存在的小说
    private boolean notFound;
}