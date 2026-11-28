package org.example.ainovelplatform.service;

import lombok.RequiredArgsConstructor;
import org.example.ainovelplatform.entity.Comment;
import org.example.ainovelplatform.mapper.CommentMapper;
import org.example.ainovelplatform.mapper.NovelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CommentTransactionService {

    private final CommentMapper commentMapper;
    private final NovelMapper novelMapper;
    private final NovelCacheInvalidationService cacheInvalidationService;

    /**
     * 新增评论，并更新小说评论数
     */
    @Transactional(rollbackFor = Exception.class)
    public void createComment(Comment comment, Long novelId) {
        commentMapper.insert(comment);
        novelMapper.incrementCommentCount(novelId);
        cacheInvalidationService.evictAfterCommit(novelId);
    }

    /**
     * 删除评论，并更新小说评论数
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteComment(Long commentId, Long novelId, boolean isRoot) {

        if (isRoot) {
            // 先统计尚未被用户删除的评论数量
            int visibleCount = commentMapper.countCommentTree(commentId);

            // 再物理删除根评论及其所有回复
            int rows = commentMapper.deleteCommentTree(commentId);

            if (rows > 0 && visibleCount > 0) {
                novelMapper.decrementCommentCount(novelId, visibleCount);
            }

        } else {
            // 普通回复只进行逻辑删除
            int rows = commentMapper.logicalDelete(commentId);

            // 只有首次成功删除，才扣减评论数
            if (rows == 1) {
                novelMapper.decrementCommentCount(novelId, 1);
            }
        }

        cacheInvalidationService.evictAfterCommit(novelId);
    }
}