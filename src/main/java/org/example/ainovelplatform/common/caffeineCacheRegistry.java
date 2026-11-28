package org.example.ainovelplatform.common;

import com.github.benmanes.caffeine.cache.Cache;
import java.util.Map;

public class caffeineCacheRegistry {

    private final Map<CacheEnum, Cache<Object, Object>> caches;

    public caffeineCacheRegistry(
            Map<CacheEnum, Cache<Object, Object>> caches) {
        this.caches = caches;
    }

    public Cache<Object, Object> getCache(CacheEnum cacheEnum) {
        Cache<Object, Object> cache = caches.get(cacheEnum);

        if (cache == null) {
            throw new IllegalArgumentException(
                    "该缓存未配置为 Caffeine 类型：" + cacheEnum
            );
        }

        return cache;
    }
}