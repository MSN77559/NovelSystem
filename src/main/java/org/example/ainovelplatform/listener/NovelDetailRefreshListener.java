package org.example.ainovelplatform.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.ainovelplatform.DTO.NovelDTO;
import org.example.ainovelplatform.entity.NovelDetailCacheData;
import org.example.ainovelplatform.event.NovelDetailRefreshEvent;
import org.example.ainovelplatform.service.NovelDetailCacheService;
import org.example.ainovelplatform.service.NovelService;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.scheduling.annotation.Async;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

///处理逻辑过期缓存的异步刷新任务///

@Slf4j
@Component
@RequiredArgsConstructor
public class NovelDetailRefreshListener {

    private final NovelDetailCacheService cacheService;
    private final NovelService novelService;
    private final RedissonClient redissonClient;

    // 同一个 JVM 内避免重复提交刷新任务
    private final Set<Long> refreshing = ConcurrentHashMap.newKeySet();

    @Async("cacheRefreshExecutor")
    @EventListener
    public void refresh(NovelDetailRefreshEvent event) {

        Long novelId = event.novelId();

        if (!refreshing.add(novelId)) {
            return;
        }

        RLock lock = redissonClient.getLock(
                "lock:novel:detail:refresh:" + novelId
        );

        try {
            // 获取分布式锁，不等待其他刷新任务
            if (!lock.tryLock(0, TimeUnit.SECONDS)) {
                return;
            }

            try {
                // 再次检查缓存，避免重复刷新
                NovelDetailCacheData current =
                        cacheService.getCacheData(novelId);

                if (current != null &&
                        current.getExpireTime().isAfter(
                                java.time.LocalDateTime.now())) {
                    return;
                }

                // 查询数据库，重建缓存
                NovelDTO freshData =
                        novelService.findDetailFromDb(novelId);
                // 数据库中小说已经不存在或已下架
                if (freshData == null) {
                    cacheService.setNotFound(novelId);
                    return;
                }

                cacheService.set(novelId, freshData);

                log.info("小说详情缓存刷新成功，novelId={}", novelId);

            } finally {
                if (lock.isHeldByCurrentThread()) {
                    lock.unlock();
                }
            }

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("小说详情缓存刷新线程被中断，novelId={}", novelId);
        } catch (Exception e) {
            log.error("小说详情缓存刷新失败，novelId={}", novelId, e);
        } finally {
            refreshing.remove(novelId);
        }
    }
}