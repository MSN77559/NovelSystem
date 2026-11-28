package org.example.ainovelplatform.service;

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

@Service
@RequiredArgsConstructor
@Slf4j
public class ChapterContentCacheService {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    private static final String KEY_PREFIX =
            "novel:chapter:content:";

    public ChapterDTO get(Long novelId, Long chapterId) {
        String key = buildKey(novelId, chapterId);

        try {
            String json = redisTemplate.opsForValue().get(key);

            if (json == null) {
                return null;
            }

            return objectMapper.readValue(json, ChapterDTO.class);

        } catch (Exception e) {
            log.error("读取章节正文缓存失败，chapterId={}", chapterId, e);

            // 缓存异常不能影响正常数据库查询
            try {
                redisTemplate.delete(key);
            } catch (Exception ex) {
                log.error("清理异常章节缓存失败，chapterId={}", chapterId, ex);
            }

            return null;
        }
    }

    public void set(Long novelId, Long chapterId, ChapterDTO dto) {
        String key = buildKey(novelId, chapterId);

        try {
            String json = objectMapper.writeValueAsString(dto);

            redisTemplate.opsForValue().set(
                    key,
                    json,
                    Duration.ofMinutes(
                            CacheEnum.NOVEL_CHAPTER_CONTENT.getTtl()
                    )
            );

        } catch (Exception e) {
            log.error("写入章节正文缓存失败，chapterId={}", chapterId, e);
        }
    }

    public void delete(Long novelId, Long chapterId) {
        try {
            redisTemplate.delete(buildKey(novelId, chapterId));
        } catch (Exception e) {
            log.error("删除章节正文缓存失败，chapterId={}", chapterId, e);
        }
    }

    public void deleteAfterCommit(Long novelId, Long chapterId) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            delete(novelId, chapterId);
                        }
                    }
            );
        } else {
            delete(novelId, chapterId);
        }
    }

    private String buildKey(Long novelId, Long chapterId) {
        return KEY_PREFIX + novelId + ":" + chapterId;
    }
}