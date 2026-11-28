package org.example.ainovelplatform.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.ainovelplatform.DTO.ChapterDTO;
import org.example.ainovelplatform.common.CacheEnum;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NovelChapterCacheService {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    private static final String KEY_PREFIX = "novel:chapter:list:v2:";

    /**
     * 获取章节目录缓存
     */
    public List<ChapterDTO> get(Long novelId) {
        String key = KEY_PREFIX + novelId;

        try {
            String json = redisTemplate.opsForValue().get(key);

            if (json == null) {
                return null;
            }

            return objectMapper.readValue(
                    json,
                    new TypeReference<List<ChapterDTO>>() {}
            );

        } catch (Exception e) {
            log.error("读取章节目录缓存失败，novelId={}", novelId, e);

            try {
                redisTemplate.delete(key);
            } catch (Exception deleteException) {
                log.warn("清理异常章节目录缓存失败，novelId={}",
                        novelId, deleteException);
            }

            return null;
        }
    }

    /**
     * 写入章节目录缓存
     */
    public void set(Long novelId, List<ChapterDTO> chapters) {
        try {
            String json = objectMapper.writeValueAsString(chapters);

            redisTemplate.opsForValue().set(
                    KEY_PREFIX + novelId,
                    json,
                    Duration.ofMinutes(
                            CacheEnum.NOVEL_CHAPTER_LIST.getTtl()
                    )
            );

        } catch (Exception e) {
            log.error("写入章节目录缓存失败，novelId={}", novelId, e);
        }
    }

    /**
     * 删除章节目录缓存
     */
    public void delete(Long novelId) {
        try {
            redisTemplate.delete(KEY_PREFIX + novelId);
            log.info("章节目录缓存删除成功，novelId={}", novelId);
        } catch (Exception e) {
            log.error("删除章节目录缓存失败，novelId={}", novelId, e);
        }
    }

    /**
     * 事务提交后删除缓存
     */
    public void deleteAfterCommit(Long novelId) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            delete(novelId);
                        }
                    }
            );
        } else {
            delete(novelId);
        }
    }
}
