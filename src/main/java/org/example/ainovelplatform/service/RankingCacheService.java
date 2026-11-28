package org.example.ainovelplatform.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.ainovelplatform.DTO.NovelDTO;
import org.example.ainovelplatform.common.CacheEnum;
import org.example.ainovelplatform.common.caffeineCacheRegistry;
import org.example.ainovelplatform.common.RankingType;
import org.example.ainovelplatform.entity.Author;
import org.example.ainovelplatform.entity.Category;
import org.example.ainovelplatform.entity.Novel;
import org.example.ainovelplatform.mapper.AuthorMapper;
import org.example.ainovelplatform.mapper.CategoryMapper;
import org.example.ainovelplatform.mapper.NovelMapper;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RankingCacheService {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final caffeineCacheRegistry caffeineCacheRegistry;
    private final NovelMapper novelMapper;
    private final CategoryMapper categoryMapper;
    private final AuthorMapper authorMapper;

    private static final String REDIS_KEY_PREFIX = "novel:rank:";

    public List<NovelDTO> ranking(RankingType type, int limit) {
        if (limit <= 0 || limit > 100) {
            limit = 50;
        }

        switch (type) {
            case HOT:
                return fromRedis(type, limit);
            case NEW:
                return fromCaffeine(CacheEnum.RANK_NEW, type, limit);
            case UPDATE:
                return fromCaffeine(CacheEnum.RANK_UPDATE, type, limit);
            default:
                return queryRanking(type, limit);
        }
    }

    private List<NovelDTO> fromRedis(RankingType type, int limit) {
        String key = REDIS_KEY_PREFIX + type.name() + ":" + limit;

        try {
            String json = redisTemplate.opsForValue().get(key);
            if (json != null) {
                return objectMapper.readValue(json, new TypeReference<List<NovelDTO>>() {});
            }
        } catch (Exception e) {
            log.warn("排行榜Redis缓存读取失败，key={}", key, e);
        }

        List<NovelDTO> result = queryRanking(type, limit);

        try {
            String json = objectMapper.writeValueAsString(result);
            redisTemplate.opsForValue().set(
                    key, json,
                    Duration.ofMinutes(CacheEnum.NOVEL_RANK.getTtl())
            );
        } catch (Exception e) {
            log.warn("排行榜Redis缓存写入失败，key={}", key, e);
        }

        return result;
    }

    public void evictRedisCache() {
        try {
            var keys = redisTemplate.keys(REDIS_KEY_PREFIX + "*");
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
            }
        } catch (Exception e) {
            log.warn("排行榜Redis缓存清除失败", e);
        }
    }

    public void evictLocalCaches() {
        try {
            caffeineCacheRegistry.getCache(CacheEnum.RANK_NEW).invalidateAll();
            caffeineCacheRegistry.getCache(CacheEnum.RANK_UPDATE).invalidateAll();
            log.info("排行榜Caffeine本地缓存清除成功");
        } catch (Exception e) {
            log.warn("排行榜Caffeine缓存清除失败", e);
        }
    }

    @SuppressWarnings("unchecked")
    private List<NovelDTO> fromCaffeine(CacheEnum cacheEnum, RankingType type, int limit) {
        String key = type.name() + ":" + limit;
        Cache<Object, Object> cache = caffeineCacheRegistry.getCache(cacheEnum);
        return (List<NovelDTO>) cache.get(key, k -> queryRanking(type, limit));
    }

    private List<NovelDTO> queryRanking(RankingType type, int limit) {
        LambdaQueryWrapper<Novel> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(Novel::getStatus, Novel.PUBLISHED, Novel.COMPLETED);
        switch (type) {
            case HOT:
                wrapper.orderByDesc(Novel::getViewCount);
                break;
            case NEW:
                wrapper.orderByDesc(Novel::getCreatedAt);
                break;
            case UPDATE:
                wrapper.orderByDesc(Novel::getUpdatedAt);
                break;
            default:
                wrapper.orderByDesc(Novel::getViewCount);
                break;
        }
        wrapper.last("LIMIT " + limit);
        List<Novel> novels = novelMapper.selectList(wrapper);
        return toVOList(novels);
    }

    private List<NovelDTO> toVOList(List<Novel> novels) {
        if (novels == null || novels.isEmpty()) {
            return List.of();
        }
        Set<Long> categoryIds = novels.stream()
                .map(Novel::getCategoryId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Long> authorIds = novels.stream()
                .map(Novel::getAuthorId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, Category> categoryMap = categoryIds.isEmpty()
                ? Collections.emptyMap()
                : categoryMapper.selectBatchIds(categoryIds).stream()
                  .collect(Collectors.toMap(Category::getId, Function.identity()));
        Map<Long, Author> authorMap = authorIds.isEmpty()
                ? Collections.emptyMap()
                : authorMapper.selectBatchIds(authorIds).stream()
                  .collect(Collectors.toMap(Author::getId, Function.identity()));
        return novels.stream()
                .map(novel -> {
                    NovelDTO vo = new NovelDTO();
                    vo.setId(novel.getId());
                    vo.setAuthorId(novel.getAuthorId());
                    vo.setTitle(novel.getTitle());
                    vo.setCover(novel.getCover());
                    vo.setIntroduction(novel.getIntroduction());
                    vo.setCategoryId(novel.getCategoryId());
                    vo.setWordCount(novel.getWordCount());
                    vo.setChapterCount(novel.getChapterCount());
                    vo.setViewCount(novel.getViewCount());
                    vo.setFavoriteCount(novel.getFavoriteCount());
                    vo.setCommentCount(novel.getCommentCount());
                    vo.setScore(novel.getScore());
                    vo.setStatus(novel.getStatus());
                    vo.setRejectedReason(novel.getRejectedReason());
                    vo.setUpdatedAt(novel.getUpdatedAt());
                    vo.setCreatedAt(novel.getCreatedAt());
                    Category c = categoryMap.get(novel.getCategoryId());
                    if (c != null) vo.setCategoryName(c.getName());
                    Author a = authorMap.get(novel.getAuthorId());
                    if (a != null) vo.setAuthorName(a.getPenName());
                    return vo;
                })
                .toList();
    }
}