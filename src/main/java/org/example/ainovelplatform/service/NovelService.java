package org.example.ainovelplatform.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.example.ainovelplatform.DTO.NovelDTO;
import org.example.ainovelplatform.common.BusinessException;
import org.example.ainovelplatform.common.ErrorCode;
import org.example.ainovelplatform.common.RankingType;
import org.example.ainovelplatform.entity.Author;
import org.example.ainovelplatform.entity.Category;
import org.example.ainovelplatform.entity.Novel;
import org.example.ainovelplatform.entity.NovelDetailCacheData;
import org.example.ainovelplatform.event.NovelDetailRefreshEvent;
import org.example.ainovelplatform.mapper.AuthorMapper;
import org.example.ainovelplatform.mapper.CategoryMapper;
import org.example.ainovelplatform.mapper.NovelMapper;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
public class NovelService {

    @Autowired
    private NovelMapper novelMapper;
    @Autowired
    private CategoryMapper categoryMapper;
    @Autowired
    private AuthorMapper authorMapper;
    @Autowired
    private NovelDetailCacheService novelDetailCacheService;
    @Autowired
    private ApplicationEventPublisher eventPublisher;
    @Autowired
    private NovelCacheInvalidationService cacheInvalidationService;
    @Autowired
    private RedissonClient redissonClient;

    private static final Map<Integer, Set<Integer>> AUTHOR_TRANSITIONS = Map.of(
            Novel.DRAFT, Set.of(Novel.PENDING_REVIEW),
            Novel.REJECTED, Set.of(Novel.PENDING_REVIEW),
            Novel.PUBLISHED, Set.of(Novel.COMPLETED)
    );

    private static final Map<Integer, Set<Integer>> ADMIN_TRANSITIONS = Map.of(
            Novel.PENDING_REVIEW, Set.of(Novel.PUBLISHED, Novel.REJECTED),
            Novel.PUBLISHED, Set.of(Novel.TAKEN_DOWN),
            Novel.COMPLETED, Set.of(Novel.TAKEN_DOWN),
            Novel.TAKEN_DOWN, Set.of(Novel.PUBLISHED)
    );


    public IPage<NovelDTO> list(int page, int size, Long categoryId, String keyword, String sortBy) {
        Page<Novel> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<Novel> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(Novel::getStatus, Novel.PUBLISHED, Novel.COMPLETED);
        if (categoryId != null) {
            Category category = categoryMapper.selectById(categoryId);
            if (category != null && category.getLevel() == 1) {
                List<Long> categoryIds = new ArrayList<>();
                categoryIds.add(categoryId);
                categoryMapper.selectList(
                        new LambdaQueryWrapper<Category>()
                                .eq(Category::getParentId, categoryId)
                                .eq(Category::getStatus, Category.STATUS_ENABLED)
                                .select(Category::getId))
                        .forEach(sub -> categoryIds.add(sub.getId()));
                wrapper.in(Novel::getCategoryId, categoryIds);
            } else {
                wrapper.eq(Novel::getCategoryId, categoryId);
            }
        }
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like(Novel::getTitle, keyword);
        }
        applySort(wrapper, sortBy);
        wrapper.orderByDesc(Novel::getId);
        return toPageDTO(novelMapper.selectPage(pageParam, wrapper));
    }

    public IPage<NovelDTO> listPublishedByAuthor(Long authorId, int page, int size) {
        Page<Novel> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<Novel> wrapper = new LambdaQueryWrapper<Novel>()
                .eq(Novel::getAuthorId, authorId)
                .in(Novel::getStatus, Novel.PUBLISHED, Novel.COMPLETED)
                .orderByDesc(Novel::getUpdatedAt, Novel::getId);
        return toPageDTO(novelMapper.selectPage(pageParam, wrapper));
    }

    private IPage<NovelDTO> toPageDTO(IPage<Novel> novelPage) {
        Page<NovelDTO> dtoPage = new Page<>(
                novelPage.getCurrent(),
                novelPage.getSize(),
                novelPage.getTotal()
        );
        dtoPage.setRecords(toVOList(novelPage.getRecords()));
        return dtoPage;
    }

    //小说详情页
    public NovelDTO detail(Long id) {

        // 1. 查询 Redis
        NovelDetailCacheData cacheData =
                novelDetailCacheService.getCacheData(id);

        // 2. 缓存命中
        if (cacheData != null) {

            // 命中空值缓存
            if (cacheData.isNotFound()) {
                throw new BusinessException(ErrorCode.NOVEL_NOT_FOUND);
            }

            // 逻辑过期，异步刷新
            if (cacheData.getExpireTime().isBefore(LocalDateTime.now())) {
                eventPublisher.publishEvent(new NovelDetailRefreshEvent(id));
            }

            return cacheData.getData();
        }

        return loadWithMutex(id);
    }

    private NovelDTO loadWithMutex(Long id) {
        NovelDTO result = findDetailFromDb(id);
        if (result == null) {
            novelDetailCacheService.setNotFound(id);
            throw new BusinessException(ErrorCode.NOVEL_NOT_FOUND);
        }

        RLock lock = redissonClient.getLock("lock:novel:detail:load:" + id);
        try {
            if (lock.tryLock(3, TimeUnit.SECONDS)) {
                try {
                    // 双重检查：拿到锁后再查一次缓存，
                    // 排在前面的线程可能已经重建好了
                    NovelDetailCacheData again = novelDetailCacheService.getCacheData(id);
                    if (again != null) {
                        if (again.isNotFound()) {
                            throw new BusinessException(ErrorCode.NOVEL_NOT_FOUND);
                        }
                        return again.getData();
                    }
                    // 真的没缓存：本线程查库并重建
                    result = findDetailFromDb(id);
                    if (result == null) {
                        novelDetailCacheService.setNotFound(id);
                        throw new BusinessException(ErrorCode.NOVEL_NOT_FOUND);
                    }
                    novelDetailCacheService.set(id, result);
                    return result;
                } finally {
                    if (lock.isHeldByCurrentThread()) {
                        lock.unlock();
                    }
                }
            }
            // 没抢到锁：说明别的线程正在重建。短暂等待后直接读缓存结果
            Thread.sleep(50);
            NovelDetailCacheData retry = novelDetailCacheService.getCacheData(id);
            if (retry != null && !retry.isNotFound()) {
                return retry.getData();
            }
            // 兜底：重建线程可能挂了，宁可自己查库慢一次，不可报错
            result = findDetailFromDb(id);
            if (result == null) {
                throw new BusinessException(ErrorCode.NOVEL_NOT_FOUND);
            }
            return result;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException(ErrorCode.INTERNAL_ERROR);
        }
    }

    //// 从数据库加载详情，不经过 Redis
    public NovelDTO findDetailFromDb(Long id) {
        Novel novel = novelMapper.selectById(id);

        if (novel == null ||
                (novel.getStatus() != Novel.PUBLISHED &&
                        novel.getStatus() != Novel.COMPLETED)) {
            return null;//处理缓存穿透
        }

        Category category = novel.getCategoryId() == null
                ? null : categoryMapper.selectById(novel.getCategoryId());

        Author author = novel.getAuthorId() == null
                ? null : authorMapper.selectById(novel.getAuthorId());

        return toVO(novel, category, author);
    }


    @Transactional(rollbackFor = Exception.class)
    public Long create(Long authorId, NovelDTO dto, boolean submitNow) {
        Novel novel = new Novel();
        novel.setAuthorId(authorId);
        novel.setTitle(dto.getTitle());
        novel.setCover(dto.getCover());
        novel.setIntroduction(dto.getIntroduction());
        novel.setCategoryId(dto.getCategoryId());

        // 创建时始终先保存为草稿
        novel.setStatus(Novel.DRAFT);
        novel.setWordCount(0);
        novel.setChapterCount(0);
        novel.setViewCount(0L);
        novel.setFavoriteCount(0L);
        novel.setCommentCount(0L);
        novel.setScore(0f);

        novelMapper.insert(novel);

        // 如果要求立即提交，则走统一校验逻辑
        if (submitNow) {
            validateForSubmission(novel);
            novel.setStatus(Novel.PENDING_REVIEW);
            novelMapper.updateById(novel);
        }

        log.info("作者authorId={}创建小说id={}，状态={}",
                authorId, novel.getId(), novel.getStatus());

        return novel.getId();
    }


    @Transactional(rollbackFor = Exception.class)
    public void changeStatusByAdmin(
            Long novelId,
            int targetStatus,
            String rejectedReason) {

        Novel novel = novelMapper.selectById(novelId);

        if (novel == null) {
            throw new BusinessException(ErrorCode.NOVEL_NOT_FOUND);
        }

        // 保存修改前的状态
        Integer oldStatus = novel.getStatus();

        // 检查状态流转是否合法
        Set<Integer> allowed = ADMIN_TRANSITIONS.get(oldStatus);

        if (allowed == null || !allowed.contains(targetStatus)) {
            throw new BusinessException(ErrorCode.NOVEL_STATUS_NOT_ALLOW_MODIFY,
                    "当前状态不允许变更为" + targetStatus);
        }

        // 只有审核拒绝时才保存拒绝原因
        String reason = targetStatus == Novel.REJECTED
                ? rejectedReason
                : null;

        // 使用带旧状态条件的 SQL，防止并发覆盖
        int rows = novelMapper.updateStatusIfCurrent(
                novelId,
                oldStatus,
                targetStatus,
                reason
        );

        if (rows == 0) {
            throw new BusinessException(ErrorCode.BUSINESS_ERROR,
                    "小说状态已发生变化，请刷新后重试");
        }
        cacheInvalidationService.evictAfterCommit(novelId);

        log.info("管理员将小说id={}状态从{}变更为{}",
                novelId, oldStatus, targetStatus);
    }


    @Transactional(rollbackFor = Exception.class)
    public void update(Long authorId, Long novelId, NovelDTO dto) {

        // 1. 查询小说
        Novel novel = novelMapper.selectById(novelId);

        if (novel == null) {
            throw new BusinessException(ErrorCode.NOVEL_NOT_FOUND);
        }

        // 2. 校验小说归属
        if (!Objects.equals(novel.getAuthorId(), authorId)) {
            throw new BusinessException(ErrorCode.NO_MODIFY_PERMISSION);
        }

        // 3. 只允许修改草稿、已拒绝、已发布的小说
        Integer status = novel.getStatus();

        if (!Objects.equals(status, Novel.DRAFT)
                && !Objects.equals(status, Novel.REJECTED)
                && !Objects.equals(status, Novel.PUBLISHED)) {
            throw new BusinessException(ErrorCode.NOVEL_STATUS_NOT_ALLOW_MODIFY);
        }

        // 4. 更新允许修改的字段
        novel.setTitle(dto.getTitle());
        novel.setCover(dto.getCover());
        novel.setIntroduction(dto.getIntroduction());
        novel.setCategoryId(dto.getCategoryId());

        // 5. 更新数据库
        novelMapper.updateById(novel);

        // 注册事务提交后的两级缓存删除
        cacheInvalidationService.evictAfterCommit(novelId);

        log.info("作者authorId={}修改小说id={}", authorId, novelId);
    }

    public IPage<NovelDTO> listByAuthor(Long authorId, int page, int size) {
        Page<Novel> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<Novel> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Novel::getAuthorId, authorId);
        wrapper.orderByDesc(Novel::getUpdatedAt);
        IPage<Novel> novelPage = novelMapper.selectPage(pageParam, wrapper);
        Page<NovelDTO> dtoPage = new Page<>(
                novelPage.getCurrent(),
                novelPage.getSize(),
                novelPage.getTotal()
        );

        dtoPage.setRecords(toVOList(novelPage.getRecords()));

        return dtoPage;
    }

    public IPage<NovelDTO> listForAdmin(int page, int size, Integer status, String keyword) {
        Page<Novel> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<Novel> wrapper = new LambdaQueryWrapper<>();
        if (status != null) {
            wrapper.eq(Novel::getStatus, status);
        }
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like(Novel::getTitle, keyword);
        }
        wrapper.orderByDesc(Novel::getUpdatedAt);
        IPage<Novel> novelPage = novelMapper.selectPage(pageParam, wrapper);
        Page<NovelDTO> dtoPage = new Page<>(
                novelPage.getCurrent(),
                novelPage.getSize(),
                novelPage.getTotal()
        );

        dtoPage.setRecords(toVOList(novelPage.getRecords()));

        return dtoPage;
    }



    private void applySort(LambdaQueryWrapper<Novel> wrapper, String sortBy) {
        if (sortBy == null || sortBy.isEmpty()) {
            wrapper.orderByDesc(Novel::getUpdatedAt);
            return;
        }
        switch (sortBy) {
            case "score":
                wrapper.orderByDesc(Novel::getScore);
                break;
            case "viewCount":
                wrapper.orderByDesc(Novel::getViewCount);
                break;
            case "favoriteCount":
                wrapper.orderByDesc(Novel::getFavoriteCount);
                break;
            case "wordCount":
                wrapper.orderByDesc(Novel::getWordCount);
                break;
            default:
                wrapper.orderByDesc(Novel::getUpdatedAt);
                break;
        }
    }

    public List<NovelDTO> ranking(RankingType type, int limit) {
        if (limit <= 0 || limit > 100) {
            limit = 50;
        }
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




    /**
     * 校验小说是否满足提交审核的条件
     */
    private void validateForSubmission(Novel novel) {
        // 1. 标题不能为空
        if (novel.getTitle() == null || novel.getTitle().isBlank()) {
            throw new BusinessException(ErrorCode.NOVEL_TITLE_REQUIRED);
        }

        // 2. 简介不能为空
        if (novel.getIntroduction() == null || novel.getIntroduction().isBlank()) {
            throw new BusinessException(ErrorCode.NOVEL_INTRO_REQUIRED);
        }

        // 3. 必须选择有效的二级分类
        if (novel.getCategoryId() == null) {
            throw new BusinessException(ErrorCode.NOVEL_CATEGORY_REQUIRED);
        }

        Category category = categoryMapper.selectById(novel.getCategoryId());

        if (category == null
                || !Objects.equals(category.getStatus(), Category.STATUS_ENABLED)
                || !Objects.equals(category.getLevel(), 2)
                || category.getParentId() == null) {
            throw new BusinessException(ErrorCode.NOVEL_SUB_CATEGORY_INVALID);
        }

        // 4. 作者必须审核通过
        Author author = authorMapper.selectById(novel.getAuthorId());

        if (author == null || !Objects.equals(author.getStatus(), 1)) {
            throw new BusinessException(ErrorCode.AUTHOR_NOT_APPROVED);
        }
    }


    private List<NovelDTO> toVOList(List<Novel> novels) {
        if (novels == null || novels.isEmpty()) {
            return List.of();
        }

        // 1. 收集所有分类 ID 和作者 ID，去重并排除 null
        Set<Long> categoryIds = novels.stream()
                .map(Novel::getCategoryId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Set<Long> authorIds = novels.stream()
                .map(Novel::getAuthorId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        // 2. 批量查询分类
        Map<Long, Category> categoryMap = categoryIds.isEmpty()
                ? Collections.emptyMap()
                : categoryMapper.selectBatchIds(categoryIds).stream()
                  .collect(Collectors.toMap(
                          Category::getId,
                          Function.identity()
                  ));

        // 3. 批量查询作者
        Map<Long, Author> authorMap = authorIds.isEmpty()
                ? Collections.emptyMap()
                : authorMapper.selectBatchIds(authorIds).stream()
                  .collect(Collectors.toMap(
                          Author::getId,
                          Function.identity()
                  ));

        // 4. 组装 DTO
        return novels.stream()
                .map(novel -> toVO(
                        novel,
                        categoryMap.get(novel.getCategoryId()),
                        authorMap.get(novel.getAuthorId())
                ))
                .toList();
    }

    private NovelDTO toVO(
            Novel novel,
            Category category,
            Author author) {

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

        // 设置分类名称
        if (category != null) {
            vo.setCategoryName(category.getName());
        }

        // 设置作者笔名
        if (author != null) {
            vo.setAuthorName(author.getPenName());
        }

        return vo;
    }
}
