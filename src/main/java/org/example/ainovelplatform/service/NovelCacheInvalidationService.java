package org.example.ainovelplatform.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Slf4j
@Service
@RequiredArgsConstructor
public class NovelCacheInvalidationService {

    private final NovelDetailCacheService cacheService;

    private final RankingCacheService rankingCacheService;

    /**
     * 小说相关数据修改后，事务提交成功再删除有关小说缓存
     */
    public void evictAfterCommit(Long novelId) {

        Runnable evict = () -> {

            // 1. 删除 Redis 小说详情缓存
            try {
                cacheService.delete(novelId);
                log.info("小说 Redis 缓存删除成功，novelId={}", novelId);
            } catch (Exception e) {
                log.error("删除小说详情缓存失败，novelId={}", novelId, e);
            }

            // 2. 删除排行榜缓存
            try {
                rankingCacheService.evictRedisCache();
                rankingCacheService.evictLocalCaches();
            } catch (Exception e) {
                log.error("删除排行榜缓存失败", e);
            }
        };

        // 如果当前存在事务，等事务提交成功后再删除缓存
        if (TransactionSynchronizationManager.isSynchronizationActive()) {

            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            evict.run();
                        }
                    }
            );

        } else {
            // 没有事务时，直接删除缓存
            evict.run();
        }
    }

}