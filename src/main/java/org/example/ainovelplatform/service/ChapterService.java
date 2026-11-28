package org.example.ainovelplatform.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.example.ainovelplatform.DTO.ChapterDTO;
import org.example.ainovelplatform.DTO.NavigationDTO;
import org.example.ainovelplatform.common.BusinessException;
import org.example.ainovelplatform.common.ErrorCode;
import org.example.ainovelplatform.entity.Chapter;
import org.example.ainovelplatform.entity.Novel;
import org.example.ainovelplatform.mapper.ChapterMapper;
import org.example.ainovelplatform.mapper.NovelMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChapterService {

    @Autowired
    private ChapterMapper chapterMapper;
    @Autowired
    private NovelMapper novelMapper;
    @Autowired
    private NovelChapterCacheService novelChapterCacheService;
    @Autowired
    private ChapterContentCacheService chapterContentCacheService;

    private final NovelCacheInvalidationService cacheInvalidationService;

    //状态机
    private static final Map<Integer, Set<Integer>> AUTHOR_TRANSITIONS = Map.of(
            Chapter.DRAFT, Set.of(Chapter.PENDING_REVIEW),
            Chapter.REJECTED, Set.of(Chapter.PENDING_REVIEW)
    );

    private static final Map<Integer, Set<Integer>> ADMIN_TRANSITIONS = Map.of(
            Chapter.PENDING_REVIEW, Set.of(Chapter.PUBLISHED, Chapter.REJECTED),
            Chapter.PUBLISHED, Set.of(Chapter.TAKEN_DOWN),
            Chapter.TAKEN_DOWN, Set.of(Chapter.PUBLISHED)
    );

    //创建新章节
    @Transactional
    public Long create(Long authorId, Long novelId, ChapterDTO dto, boolean submitNow) {
        Novel novel = novelMapper.selectById(novelId);
        if (novel == null) {
            throw new BusinessException(ErrorCode.NOVEL_NOT_FOUND);
        }
        if (!novel.getAuthorId().equals(authorId)) {
            throw new BusinessException(ErrorCode.NO_OPERATION_PERMISSION);
        }

        Integer maxNo = getMaxChapterNo(novelId);
        int nextNo = (maxNo == null) ? 1 : maxNo + 1;

        Chapter chapter = new Chapter();
        chapter.setNovelId(novelId);
        chapter.setChapterNo(nextNo);
        chapter.setTitle(dto.getTitle());
        chapter.setContent(dto.getContent());
        chapter.setWordCount(dto.getContent() != null ? dto.getContent().length() : 0);
        chapter.setIsFree(dto.getIsFree() != null ? dto.getIsFree() : 1);
        chapter.setPrice(dto.getPrice());
        chapter.setStatus(submitNow ? Chapter.PENDING_REVIEW : Chapter.DRAFT);

        try {
            chapterMapper.insert(chapter);
        } catch (org.springframework.dao.DuplicateKeyException e) {
            throw new BusinessException(ErrorCode.CREATE_FAILED);
        }


        log.info("作者authorId={}在小说novelId={}新增章节chapterId={}，状态={}", authorId, novelId, chapter.getId(), chapter.getStatus());

        return chapter.getId();
    }

    //修改章节
    @Transactional
    public void update(Long authorId, Long novelId, Long chapterId, ChapterDTO dto) {
        Chapter chapter = getAndValidateOwner(authorId, novelId, chapterId);

       /* boolean contentChanged = false;//正文修改*/

        if (dto.getTitle() != null) {
            chapter.setTitle(dto.getTitle());
        }
        if (dto.getContent() != null) {
            chapter.setContent(dto.getContent());
            chapter.setWordCount(dto.getContent().length());

        }
        if (dto.getIsFree() != null) {
            chapter.setIsFree(dto.getIsFree());
        }
        if (dto.getPrice() != null) {
            chapter.setPrice(dto.getPrice());
        }

        boolean wasPublished =
                Objects.equals(chapter.getStatus(), Chapter.PUBLISHED);

        //修改小说状态
        if (wasPublished) {
            chapter.setStatus(Chapter.DRAFT);
            log.info("已发布章节chapterId={}回退为草稿", chapterId);
        }

        chapterMapper.updateById(chapter);

        if (wasPublished) {
            refreshNovelStatistics(novelId);
            cacheInvalidationService.evictAfterCommit(novelId);//清理小说详情 Redis 缓存 + 首页 Caffeine 缓存
            chapterContentCacheService.deleteAfterCommit(
                    novelId, chapterId
            );
            novelChapterCacheService.deleteAfterCommit(novelId);
        }//清理当前小说的章节目录 Redis 缓存
        log.info("作者authorId={}修改章节chapterId={}", authorId, chapterId);
    }

    //提交章节
    @Transactional
    public void submit(Long authorId, Long novelId, Long chapterId) {
        Chapter chapter = getAndValidateOwner(authorId, novelId, chapterId);

        Set<Integer> allowed = AUTHOR_TRANSITIONS.get(chapter.getStatus());
        if (allowed == null || !allowed.contains(Chapter.PENDING_REVIEW)) {
            throw new BusinessException(ErrorCode.BUSINESS_ERROR,
                    "当前状态不允许提交审核，状态=" + chapter.getStatus());
        }

        chapter.setStatus(Chapter.PENDING_REVIEW);
        chapterMapper.updateById(chapter);
        log.info("作者authorId={}提交章节chapterId={}审核", authorId, chapterId);
    }

    //删除章节（永久删除）
    @Transactional
    public void delete(Long authorId, Long novelId, Long chapterId) {
        Chapter chapter = getAndValidateOwner(authorId, novelId, chapterId);

        boolean wasPublished =
                Objects.equals(chapter.getStatus(), Chapter.PUBLISHED);

        chapterMapper.deleteById(chapterId);

        if (wasPublished) {
            refreshNovelStatistics(novelId);
            cacheInvalidationService.evictAfterCommit(novelId);
            novelChapterCacheService.deleteAfterCommit(novelId);
            chapterContentCacheService.deleteAfterCommit(
                    novelId, chapterId);
        }
    }

    //目录for author
    public IPage<ChapterDTO> listByAuthor(Long authorId, Long novelId, int page, int size) {
        Novel novel = novelMapper.selectById(novelId);
        if (novel == null) {
            throw new BusinessException(ErrorCode.NOVEL_NOT_FOUND);
        }
        if (!novel.getAuthorId().equals(authorId)) {
            throw new BusinessException(ErrorCode.NO_OPERATION_PERMISSION);
        }

        Page<Chapter> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<Chapter> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Chapter::getNovelId, novelId);
        wrapper.orderByAsc(Chapter::getChapterNo);
        IPage<Chapter> chapterPage = chapterMapper.selectPage(pageParam, wrapper);

        return chapterPage.convert(this::toDTO);
    }

    // 修改章节序号(似乎有bug暂不处理)
    @Transactional(rollbackFor = Exception.class)
    public void reorder(Long authorId, Long novelId, Long chapterId, int targetNo) {
        Novel novel = novelMapper.selectById(novelId);
        if (novel == null) {
            throw new BusinessException(ErrorCode.NOVEL_NOT_FOUND);
        }
        if (!novel.getAuthorId().equals(authorId)) {
            throw new BusinessException(ErrorCode.NO_OPERATION_PERMISSION);
        }

        if (targetNo <= 0) {
            throw new BusinessException(ErrorCode.CHAPTER_NUM_MUST_POSITIVE);
        }

        Chapter chapter = chapterMapper.selectById(chapterId);
        if (chapter == null || !chapter.getNovelId().equals(novelId)) {
            throw new BusinessException(ErrorCode.CHAPTER_NOT_FOUND);
        }

        int currentNo = chapter.getChapterNo();

        // 序号没有变化，无需处理
        if (currentNo == targetNo) {
            return;
        }

        Chapter targetChapter = chapterMapper.selectOne(
                new LambdaQueryWrapper<Chapter>()
                        .eq(Chapter::getNovelId, novelId)
                        .eq(Chapter::getChapterNo, targetNo)
        );

        // 目标序号没有被占用，直接修改
        if (targetChapter == null) {
            chapter.setChapterNo(targetNo);
            chapterMapper.updateById(chapter);
            return;
        }

        // 目标序号被占用，使用临时序号完成交换
        Integer maxNo = getMaxChapterNo(novelId);
        int tempNo = maxNo + 1;

        // 第一步：当前章节移动到临时序号
        chapter.setChapterNo(tempNo);
        chapterMapper.updateById(chapter);

        // 第二步：目标章节移动到当前章节原序号
        targetChapter.setChapterNo(currentNo);
        chapterMapper.updateById(targetChapter);

        // 第三步：当前章节移动到目标序号
        chapter.setChapterNo(targetNo);
        chapterMapper.updateById(chapter);

        novelChapterCacheService.deleteAfterCommit(novelId);
        log.info("作者authorId={}调整章节chapterId={}序号从{}到{}",
                authorId, chapterId, currentNo, targetNo);
    }

    // 读者端章节目录
    public List<ChapterDTO> listCatalog(Long novelId) {

        Novel novel = novelMapper.selectById(novelId);

        if (novel == null ||
                (novel.getStatus() != Novel.PUBLISHED &&
                        novel.getStatus() != Novel.COMPLETED)) {
            throw new BusinessException(ErrorCode.NOVEL_NOT_FOUND);
        }

        // 1. 查询 Redis
        List<ChapterDTO> cached =
                novelChapterCacheService.get(novelId);

        if (cached != null) {
            log.info("章节目录缓存命中，novelId={}", novelId);
            return cached;
        }

        log.info("章节目录缓存未命中，查询数据库，novelId={}", novelId);

        // 2. 查询数据库
        List<Chapter> chapters = chapterMapper.selectList(
                new LambdaQueryWrapper<Chapter>()
                        .eq(Chapter::getNovelId, novelId)
                        .eq(Chapter::getStatus, Chapter.PUBLISHED)
                        .orderByAsc(Chapter::getChapterNo)
        );

        // 3. 转换 DTO
        List<ChapterDTO> result = chapters.stream().map(ch -> {
            ChapterDTO dto = new ChapterDTO();
            dto.setId(ch.getId());
            dto.setNovelId(ch.getNovelId());
            dto.setChapterNo(ch.getChapterNo());
            dto.setTitle(ch.getTitle());
            dto.setWordCount(ch.getWordCount());
            dto.setIsFree(ch.getIsFree());
            dto.setCreatedAt(ch.getCreatedAt());
            dto.setUpdatedAt(ch.getUpdatedAt());
            return dto;
        }).toList();

        // 4. 写入 Redis
        novelChapterCacheService.set(novelId, result);

        return result;
    }

    //查看章节内容
    public ChapterDTO readChapter(Long novelId, Long chapterId) {

        // 1. 检查小说是否存在且处于可阅读状态
        Novel novel = novelMapper.selectById(novelId);

        if (novel == null ||
                (novel.getStatus() != Novel.PUBLISHED
                        && novel.getStatus() != Novel.COMPLETED)) {
            throw new BusinessException(ErrorCode.NOVEL_NOT_FOUND);
        }

        // 2. 查询 Redis
        ChapterDTO cached =
                chapterContentCacheService.get(novelId, chapterId);

        if (cached != null) {
            return cached;
        }

        // 3. 缓存未命中，查询数据库
        Chapter chapter = chapterMapper.selectById(chapterId);

        if (chapter == null || !chapter.getNovelId().equals(novelId)
                || chapter.getStatus() != Chapter.PUBLISHED) {
            throw new BusinessException(ErrorCode.CHAPTER_NOT_FOUND);
        }

        // 4. 组装读者端 DTO
        ChapterDTO dto = new ChapterDTO();

        dto.setId(chapter.getId());
        dto.setNovelId(chapter.getNovelId());
        dto.setChapterNo(chapter.getChapterNo());
        dto.setTitle(chapter.getTitle());
        dto.setWordCount(chapter.getWordCount());
        dto.setIsFree(chapter.getIsFree());
        dto.setPrice(chapter.getPrice());
        dto.setCreatedAt(chapter.getCreatedAt());
        dto.setUpdatedAt(chapter.getUpdatedAt());

        // 5. 免费章节返回正文并缓存
        if (Objects.equals(chapter.getIsFree(), 1)) {
            dto.setContent(chapter.getContent());

            chapterContentCacheService.set(
                    novelId, chapterId, dto
            );

        } else {
            dto.setPaidHint("该章节为付费内容");
        }

        return dto;
    }

    //导航栏：上/下一章
    public NavigationDTO navigate(Long novelId, Long chapterId) {
        Novel novel = novelMapper.selectById(novelId);
        if (novel == null || (novel.getStatus() != Novel.PUBLISHED && novel.getStatus() != Novel.COMPLETED)) {
            throw new BusinessException(ErrorCode.NOVEL_NOT_FOUND);
        }

        Chapter current = chapterMapper.selectById(chapterId);
        if (current == null || !current.getNovelId().equals(novelId) || current.getStatus() != Chapter.PUBLISHED) {
            throw new BusinessException(ErrorCode.CHAPTER_NOT_FOUND);
        }


        NavigationDTO navigationDTO=new NavigationDTO();

        Chapter prev = chapterMapper.selectOne(
                new LambdaQueryWrapper<Chapter>()
                        .eq(Chapter::getNovelId, novelId)
                        .eq(Chapter::getStatus, Chapter.PUBLISHED)
                        .lt(Chapter::getChapterNo, current.getChapterNo())
                        .orderByDesc(Chapter::getChapterNo)
                        .last("LIMIT 1"));
        navigationDTO.setPrevChapterId(prev != null ? prev.getId() : 0L);

        Chapter next = chapterMapper.selectOne(
                new LambdaQueryWrapper<Chapter>()
                        .eq(Chapter::getNovelId, novelId)
                        .eq(Chapter::getStatus, Chapter.PUBLISHED)
                        .gt(Chapter::getChapterNo, current.getChapterNo())
                        .orderByAsc(Chapter::getChapterNo)
                        .last("LIMIT 1"));
        navigationDTO.setNextChapterId(next != null ? next.getId() : 0L);


        return navigationDTO;
    }

    //待审核章节
    public IPage<ChapterDTO> listPending(Long novelId,int page, int size) {
        Page<Chapter> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<Chapter> wrapper = new LambdaQueryWrapper<>();
        if(novelId!=null) wrapper.eq(Chapter::getNovelId, novelId);

        wrapper.eq(Chapter::getStatus, Chapter.PENDING_REVIEW)
                .orderByAsc(Chapter::getCreatedAt, Chapter::getId);
        IPage<Chapter> chapterPage = chapterMapper.selectPage(pageParam, wrapper);
        return chapterPage.convert(this::toDTO);
    }

    //管理员审核章节
    @Transactional
    public void reviewByAdmin(Long chapterId, int targetStatus, String rejectedReason) {
        Chapter chapter = chapterMapper.selectById(chapterId);
        if (chapter == null) {
            throw new BusinessException(ErrorCode.CHAPTER_NOT_FOUND);
        }
        Integer oldStatus = chapter.getStatus();
        Set<Integer> allowed = ADMIN_TRANSITIONS.get(oldStatus);
        if (allowed == null || !allowed.contains(targetStatus)) {
            throw new BusinessException(ErrorCode.BUSINESS_ERROR,
                    "当前状态不允许变更为" + targetStatus);
        }
        int updated = chapterMapper.update(null, new LambdaUpdateWrapper<Chapter>()
                .eq(Chapter::getId, chapterId)
                .eq(Chapter::getStatus, oldStatus)
                .set(Chapter::getStatus, targetStatus)
                .set(Chapter::getRejectedReason, targetStatus == Chapter.REJECTED ? rejectedReason : null));
        if (updated == 0) {
            throw new BusinessException(ErrorCode.BUSINESS_ERROR, "章节状态已发生变化，请刷新后重试");
        }
        // 只有发布状态发生变化，才更新统计和清理缓存
        if (!Objects.equals(oldStatus, targetStatus)
                && (Objects.equals(oldStatus, Chapter.PUBLISHED)
                || Objects.equals(targetStatus, Chapter.PUBLISHED))) {

            refreshNovelStatistics(chapter.getNovelId());
            cacheInvalidationService.evictAfterCommit(chapter.getNovelId());
            novelChapterCacheService.deleteAfterCommit(chapter.getNovelId());

            chapterContentCacheService.deleteAfterCommit(
                    chapter.getNovelId(), chapterId
            );
        }
        log.info("管理员审核章节chapterId={}，结果={}", chapterId, targetStatus);
    }




    //获取章节，并判断该章节是否合法
    private Chapter getAndValidateOwner(Long authorId, Long novelId, Long chapterId) {
        Novel novel = novelMapper.selectById(novelId);
        if (novel == null) {
            throw new BusinessException(ErrorCode.NOVEL_NOT_FOUND);
        }
        if (!novel.getAuthorId().equals(authorId)) {
            throw new BusinessException(ErrorCode.NO_OPERATION_PERMISSION);
        }

        Chapter chapter = chapterMapper.selectById(chapterId);
        if (chapter == null || !chapter.getNovelId().equals(novelId)) {
            throw new BusinessException(ErrorCode.CHAPTER_NOT_FOUND);
        }
        return chapter;
    }

    //查询当前最新章节序号
    private Integer getMaxChapterNo(Long novelId) {
        LambdaQueryWrapper<Chapter> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Chapter::getNovelId, novelId)
                .orderByDesc(Chapter::getChapterNo)
                .last("LIMIT 1");
        Chapter last = chapterMapper.selectOne(wrapper);
        return last != null ? last.getChapterNo() : null;
    }

    //同步更新 Novel 表的章节数和总字数
    private void refreshNovelStatistics(Long novelId) {

        AbstractMap.SimpleEntry<Long,Long>simpleEntry=chapterMapper.NovelStatistics(novelId);
        Long chapterCount = simpleEntry.getKey();

        Long totalWordCount = simpleEntry.getValue();

        novelMapper.updateChapterStatistics(novelId, chapterCount.intValue(), Math.toIntExact(totalWordCount));
    }

    private ChapterDTO toDTO(Chapter chapter) {
        ChapterDTO dto = new ChapterDTO();
        dto.setId(chapter.getId());
        dto.setNovelId(chapter.getNovelId());
        dto.setChapterNo(chapter.getChapterNo());
        dto.setTitle(chapter.getTitle());
        dto.setWordCount(chapter.getWordCount());
        dto.setIsFree(chapter.getIsFree());
        dto.setPrice(chapter.getPrice());
        dto.setStatus(chapter.getStatus());
        dto.setRejectedReason(chapter.getRejectedReason());
        dto.setCreatedAt(chapter.getCreatedAt());
        dto.setUpdatedAt(chapter.getUpdatedAt());
        return dto;
    }
}
