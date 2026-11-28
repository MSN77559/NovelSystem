
package org.example.ainovelplatform.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.example.ainovelplatform.DTO.NovelDTO;
import org.example.ainovelplatform.entity.NovelDetailCacheData;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class NovelDetailCacheService {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    private static final String KEY_PREFIX = "novel:detail:";

    // 空值缓存有效期：2分钟
    private static final Duration NEGATIVE_TTL = Duration.ofMinutes(2);

    /**
     * 缓存不存在的小说
     */
    public void setNotFound(Long novelId) {
        try {
            NovelDetailCacheData cacheData = new NovelDetailCacheData();
            cacheData.setNotFound(true);
            cacheData.setExpireTime(
                    LocalDateTime.now().plus(NEGATIVE_TTL)
            );

            String json = objectMapper.writeValueAsString(cacheData);

            redisTemplate.opsForValue().set(
                    KEY_PREFIX + novelId,
                    json,
                    NEGATIVE_TTL
            );

        } catch (Exception e) {
            throw new RuntimeException("空值缓存写入失败", e);
        }
    }

    /**
     * 查询 Redis 缓存
     */
    public NovelDetailCacheData getCacheData(Long novelId) {
        String json = redisTemplate.opsForValue().get(KEY_PREFIX + novelId);

        if (json == null) {
            return null;
        }

        try {
            return objectMapper.readValue(
                    json,
                    NovelDetailCacheData.class
            );
        } catch (Exception e) {
            delete(novelId);
            return null;
        }
    }

    /**
     * 写入小说详情缓存
     */
    public void set(Long novelId, NovelDTO data) {
        try {
            // 随机逻辑过期时间：25～35分钟
            long logicalMinutes =
                    ThreadLocalRandom.current().nextLong(25, 36);

            // 随机物理过期时间：24～26小时
            long physicalHours =
                    ThreadLocalRandom.current().nextLong(24, 27);

            NovelDetailCacheData cacheData = new NovelDetailCacheData();
            cacheData.setData(data);
            cacheData.setExpireTime(
                    LocalDateTime.now().plusMinutes(logicalMinutes)
            );

            String json = objectMapper.writeValueAsString(cacheData);

            redisTemplate.opsForValue().set(
                    KEY_PREFIX + novelId,
                    json,
                    Duration.ofHours(physicalHours)
            );

        } catch (Exception e) {
            throw new RuntimeException("小说详情缓存写入失败", e);
        }
    }

    /**
     * 删除 Redis 缓存
     */
    public void delete(Long novelId) {
        redisTemplate.delete(KEY_PREFIX + novelId);
    }
}
