package org.example.ainovelplatform.common;


import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum CacheEnum {

    // Caffeine 本地缓存
    CATEGORY_LIST("category:list", 0, 30, 100),
    RANK_NEW("novel:rank:new", 0, 5, 100),
    RANK_UPDATE("novel:rank:update", 0, 5, 100),

    // Redis 分布式缓存
    NOVEL_DETAIL("novel:detail:", 2, 0, 0),
    NOVEL_CHAPTER_LIST("novel:chapter:list:", 2, 360, 0),
    NOVEL_CHAPTER_CONTENT("novel:chapter:content:", 2, 360, 0),
    USER_INFO("user:info:", 2, 30, 0),
    AUTHOR_INFO("author:info:", 2, 60, 0),
    NOVEL_RANK("novel:rank:", 2, 5, 0);

    private final String cacheName;

    /**
     * 0：Caffeine
     * 1：Caffeine + Redis
     * 2：Redis
     */
    private final int type;

    /**
     * 默认过期时间，单位分钟
     */
    private final long ttl;

    /**
     * Caffeine 最大缓存数量
     */
    private final long maxSize;
}