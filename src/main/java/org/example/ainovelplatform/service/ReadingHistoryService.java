package org.example.ainovelplatform.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.example.ainovelplatform.DTO.ReadingHistoryDTO;
import org.example.ainovelplatform.common.BusinessException;
import org.example.ainovelplatform.common.ErrorCode;
import org.example.ainovelplatform.entity.Chapter;
import org.example.ainovelplatform.entity.Novel;
import org.example.ainovelplatform.entity.ReadingHistory;
import org.example.ainovelplatform.mapper.ChapterMapper;
import org.example.ainovelplatform.mapper.NovelMapper;
import org.example.ainovelplatform.mapper.ReadingHistoryMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;



@Slf4j
@Service
public class ReadingHistoryService {

    @Autowired
    private ReadingHistoryMapper readingHistoryMapper;
    @Autowired
    private NovelMapper novelMapper;
    @Autowired
    private ChapterMapper chapterMapper;
    @Autowired
    private ViewCountService viewCountService;

    @Transactional
    public void upsert(Long userId, Long novelId, Long chapterId, Integer progress) {
        if (progress==null || progress < 0 || progress > 100) {
            throw new BusinessException(ErrorCode.READING_PROGRESS_INVALID);
        }

        Novel novel = novelMapper.selectById(novelId);
        if (novel == null) {
            throw new BusinessException(ErrorCode.NOVEL_NOT_FOUND);
        }
        if (novel.getStatus() != Novel.PUBLISHED && novel.getStatus() != Novel.COMPLETED && novel.getStatus() != Novel.TAKEN_DOWN) {
            throw new BusinessException(ErrorCode.NOVEL_NOT_READABLE);
        }

        if (chapterId != null) {
            Chapter chapter = chapterMapper.selectById(chapterId);
            if (chapter == null || !chapter.getNovelId().equals(novelId)) {
                throw new BusinessException(ErrorCode.CHAPTER_NOT_BELONG_NOVEL);
            }
            if (chapter.getStatus() != Chapter.PUBLISHED) {
                throw new BusinessException(ErrorCode.CHAPTER_NOT_PUBLISHED);
            }
        }

        readingHistoryMapper.upsert(userId,novelId,chapterId,progress);

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        viewCountService.increment(novelId);
                    }
                });

        log.info("用户userId={}更新阅读进度novelId={},progress={}%%",
                userId, novelId, progress);
    }

    //最近阅读
    public IPage<ReadingHistoryDTO> listRecent(Long userId, int page, int size) {
        Page<ReadingHistoryDTO> pageParam = new Page<>(page, size);
        return readingHistoryMapper.selectRecentPage(pageParam, userId);
    }

    @Transactional
    public void delete(Long userId, Long novelId) {
        ReadingHistory existing = readingHistoryMapper.selectOne(
                new LambdaQueryWrapper<ReadingHistory>()
                        .eq(ReadingHistory::getUserId, userId)
                        .eq(ReadingHistory::getNovelId, novelId));
        if (existing == null) {
            throw new BusinessException(ErrorCode.READING_HISTORY_NOT_FOUND);
        }
        readingHistoryMapper.deleteById(existing.getId());
        log.info("用户userId={}删除阅读记录novelId={}", userId, novelId);
    }

}