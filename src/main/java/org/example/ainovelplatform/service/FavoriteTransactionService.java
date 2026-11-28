package org.example.ainovelplatform.service;

import org.example.ainovelplatform.mapper.FavoriteMapper;
import org.example.ainovelplatform.mapper.NovelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class FavoriteTransactionService {

    private final FavoriteMapper favoriteMapper;
    private final NovelMapper novelMapper;
    private final NovelCacheInvalidationService cacheInvalidationService;

    /**
     * 新增收藏：添加记录并增加收藏数
     */
    @Transactional(rollbackFor = Exception.class)
    public void insertFavorite(Long userId, Long novelId) {
        favoriteMapper.insert(userId, novelId);
        novelMapper.incrementFavoriteCount(novelId);

        cacheInvalidationService.evictAfterCommit(novelId);
    }

    /**
     * 取消收藏：删除记录并减少收藏数
     */
    @Transactional(rollbackFor = Exception.class)
    public void removeFavorite(Long userId, Long novelId) {

        // 1. 删除收藏记录
        int rows = favoriteMapper.deleteByUserAndNovel(userId, novelId);

        // 2. 只有真正删除成功，才减少收藏数
        if (rows == 1) {
            novelMapper.decrementFavoriteCount(novelId);
        }

        cacheInvalidationService.evictAfterCommit(novelId);
    }
}