package org.example.ainovelplatform.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.example.ainovelplatform.DTO.FavoriteDTO;
import org.example.ainovelplatform.common.BusinessException;
import org.example.ainovelplatform.common.Constant;
import org.example.ainovelplatform.common.ErrorCode;
import org.example.ainovelplatform.entity.Author;
import org.example.ainovelplatform.entity.Category;
import org.example.ainovelplatform.entity.Favorite;
import org.example.ainovelplatform.entity.Novel;
import org.example.ainovelplatform.mapper.AuthorMapper;
import org.example.ainovelplatform.mapper.CategoryMapper;
import org.example.ainovelplatform.mapper.FavoriteMapper;
import org.example.ainovelplatform.mapper.NovelMapper;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
public class FavoriteService {

    @Autowired
    private FavoriteMapper favoriteMapper;
    @Autowired
    private NovelMapper novelMapper;
    @Autowired
    private FavoriteTransactionService favoriteTransactionService;



    public void addFavorite(Long userId, Long novelId) {
        Novel novel = novelMapper.selectById(novelId);
        if (novel == null) {
            throw new BusinessException(ErrorCode.NOVEL_NOT_FOUND);
        }
        if (novel.getStatus() != Novel.PUBLISHED && novel.getStatus() != Novel.COMPLETED) {
            throw new BusinessException(ErrorCode.NOVEL_NOT_FAVORABLE);
        }

        try {
            favoriteTransactionService.insertFavorite(userId, novelId);
        } catch (DuplicateKeyException e) {
            // 已经收藏，视为幂等操作
            log.info("用户 userId={} 已收藏小说 novelId={}", userId, novelId);
        }

    }



    @Transactional
    public void removeFavorite(Long userId, Long novelId) {
        Novel novel = novelMapper.selectById(novelId);
        if (novel == null) {
            throw new BusinessException(ErrorCode.NOVEL_NOT_FOUND);
        }

        favoriteTransactionService.removeFavorite(userId, novelId);

    }

    public IPage<FavoriteDTO> listFavorites(Long userId, int page, int size, Long categoryId) {
        Page<FavoriteDTO> pageParam = new Page<>(page, size);

        return favoriteMapper.selectFavoritePage(
                pageParam,
                userId,
                categoryId
        );
}


    public boolean isFavorited(Long userId, Long novelId) {
    Favorite existing = favoriteMapper.selectOne(
            new LambdaQueryWrapper<Favorite>()
                    .eq(Favorite::getUserId, userId)
                    .eq(Favorite::getNovelId, novelId));
    return existing != null;
}
}