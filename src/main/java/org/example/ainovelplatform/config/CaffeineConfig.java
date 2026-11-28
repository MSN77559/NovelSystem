package org.example.ainovelplatform.config;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.example.ainovelplatform.common.CacheEnum;
import org.example.ainovelplatform.common.caffeineCacheRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Configuration
public class CaffeineConfig {

    @Bean
    public caffeineCacheRegistry localCacheRegistry() {

        Map<CacheEnum, Cache<Object, Object>> caches =
                new EnumMap<>(CacheEnum.class);

        for (CacheEnum cacheEnum : CacheEnum.values()) {

            // 只创建 Caffeine 类型的缓存
            if (cacheEnum.getType() != 0) {
                continue;
            }

            Caffeine<Object, Object> builder = Caffeine.newBuilder()
                    .maximumSize(cacheEnum.getMaxSize())
                    .recordStats();

            // TTL 大于 0 才设置过期时间
            if (cacheEnum.getTtl() > 0) {
                builder.expireAfterWrite(
                        cacheEnum.getTtl(),
                        TimeUnit.MINUTES
                );
            }

            caches.put(cacheEnum, builder.build());
        }

        return new caffeineCacheRegistry(caches);
    }
}