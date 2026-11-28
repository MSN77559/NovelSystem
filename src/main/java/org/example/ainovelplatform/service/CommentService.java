package org.example.ainovelplatform.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.example.ainovelplatform.DTO.CommentDTO;
import org.example.ainovelplatform.DTO.CreateCommentDTO;
import org.example.ainovelplatform.DTO.UpdateCommentDTO;
import org.example.ainovelplatform.common.BusinessException;
import org.example.ainovelplatform.common.Constant;
import org.example.ainovelplatform.common.ErrorCode;
import org.example.ainovelplatform.common.SensitiveWordFilter;
import org.example.ainovelplatform.entity.Chapter;
import org.example.ainovelplatform.entity.Comment;
import org.example.ainovelplatform.entity.Novel;
import org.example.ainovelplatform.entity.User;
import org.example.ainovelplatform.mapper.ChapterMapper;
import org.example.ainovelplatform.mapper.CommentMapper;
import org.example.ainovelplatform.mapper.NovelMapper;
import org.example.ainovelplatform.mapper.UserMapper;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service

public class CommentService {

    @Autowired
    private CommentMapper commentMapper;
    @Autowired
    private NovelMapper novelMapper;
    @Autowired
    private ChapterMapper chapterMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private SensitiveWordFilter sensitiveWordFilter;
    @Autowired
    private RedissonClient redissonClient;
    @Autowired
    private CommentTransactionService commentTransactionService;



    @Transactional
    public CommentDTO create(Long userId, CreateCommentDTO dto) {
        Novel novel = novelMapper.selectById(dto.getNovelId());
        if (novel == null) {
            throw new BusinessException(ErrorCode.NOVEL_NOT_FOUND);
        }
        if (novel.getStatus() != Novel.PUBLISHED && novel.getStatus() != Novel.COMPLETED) {
            throw new BusinessException(ErrorCode.NOVEL_NOT_COMMENTABLE);
        }

        if (dto.getChapterId() != null) {
            Chapter chapter = chapterMapper.selectById(dto.getChapterId());
            if (chapter == null || !chapter.getNovelId().equals(dto.getNovelId())) {
                throw new BusinessException(ErrorCode.CHAPTER_NOT_BELONG_NOVEL);
            }
            if (chapter.getStatus() != Chapter.PUBLISHED) {
                throw new BusinessException(ErrorCode.CHAPTER_NOT_COMMENTABLE);
            }
        }

        // 回复关系校验
        if (dto.getRootId() == null && dto.getParentId() != null) {
            throw new BusinessException(ErrorCode.COMMENT_MUST_SPECIFY_ROOT);
        }

        if (dto.getRootId() != null) {

            // 如果没有指定父评论，默认回复根评论
            if (dto.getParentId() == null) {
                dto.setParentId(dto.getRootId());
            }

            // 查询根评论
            Comment rootComment = commentMapper.selectById(dto.getRootId());

            if (rootComment == null) {
                throw new BusinessException(ErrorCode.ROOT_COMMENT_NOT_FOUND);
            }

            // 根评论必须是真正的顶级评论
            if (rootComment.getRootId() != null) {
                throw new BusinessException(ErrorCode.ROOT_COMMENT_INVALID);
            }

            if (!Objects.equals(rootComment.getNovelId(), dto.getNovelId())) {
                throw new BusinessException(ErrorCode.CROSS_NOVEL_REPLY);
            }

            if (!Objects.equals(rootComment.getStatus(), Comment.STATUS_NORMAL)) {
                throw new BusinessException(ErrorCode.COMMENT_HIDDEN_CANNOT_REPLY);
            }

            // 查询实际回复的父评论
            Comment parentComment = commentMapper.selectById(dto.getParentId());

            if (parentComment == null) {
                throw new BusinessException(ErrorCode.PARENT_COMMENT_NOT_FOUND);
            }

            if (!Objects.equals(parentComment.getNovelId(), dto.getNovelId())) {
                throw new BusinessException(ErrorCode.CROSS_NOVEL_REPLY);
            }

            if (!Objects.equals(parentComment.getStatus(), Comment.STATUS_NORMAL)) {
                throw new BusinessException(ErrorCode.COMMENT_HIDDEN_CANNOT_REPLY);
            }

            // 父评论必须是根评论本身，或者属于同一个根评论
            if (!Objects.equals(parentComment.getId(), rootComment.getId())
                    && !Objects.equals(parentComment.getRootId(), rootComment.getId())) {
                throw new BusinessException(ErrorCode.PARENT_ROOT_MISMATCH);
            }

            // 必须处于同一个评论区域：小说级或同一章节
            if (!Objects.equals(rootComment.getChapterId(), dto.getChapterId())
                    || !Objects.equals(parentComment.getChapterId(), dto.getChapterId())) {
                throw new BusinessException(ErrorCode.CROSS_AREA_REPLY);
            }

            if (Objects.equals(rootComment.getDeleted(), Comment.DELETED)) {
                throw new BusinessException(ErrorCode.COMMENT_DELETED_CANNOT_REPLY);
            }

            if (Objects.equals(parentComment.getDeleted(), Comment.DELETED)) {
                throw new BusinessException(ErrorCode.COMMENT_DELETED_CANNOT_REPLY);
            }

            // 回复对象由后端确定，不信任前端传入的 replyToUserId
            dto.setReplyToUserId(parentComment.getUserId());
        }

        //违规词处理
        String content = dto.getContent();

        if (content == null || content.trim().isEmpty()) {
            throw new BusinessException(ErrorCode.COMMENT_CONTENT_REQUIRED);
        }

        if (content.length() > 1000) {
            throw new BusinessException(ErrorCode.COMMENT_CONTENT_TOO_LONG);
        }

// 敏感词过滤
        String filteredContent = sensitiveWordFilter.filter(content);

        if (filteredContent == null || filteredContent.trim().isEmpty()) {
            throw new BusinessException(ErrorCode.COMMENT_CONTENT_ILLEGAL);
        }


        Comment comment = new Comment();
        comment.setUserId(userId);
        comment.setNovelId(dto.getNovelId());
        comment.setChapterId(dto.getChapterId());
        comment.setRootId(dto.getRootId());
        comment.setParentId(dto.getParentId());
        comment.setReplyToUserId(dto.getReplyToUserId());
        comment.setContent(filteredContent);
        comment.setStatus(Comment.STATUS_NORMAL);
        comment.setCreatedAt(LocalDateTime.now());
        commentTransactionService.createComment(comment,dto.getNovelId());

        /*// Redisson 分布式锁：保护同一本小说的 commentCount 读写，leaseTime=-1 启用看门狗自动续期
        RLock lock = redissonClient.getLock(Constant.NOVEL_COMMENT_LOCK_PREFIX + dto.getNovelId());
        try {
            boolean acquired = lock.tryLock(
                    Constant.NOVEL_STATS_LOCK_WAIT_SECONDS,
                    Constant.REDISSON_WATCHDOG_LEASE_TIME,
                    TimeUnit.SECONDS);
            if (!acquired) {
                throw new BusinessException(ErrorCode.SERVICE_BUSY);
            }
            commentMapper.insert(comment);
            Novel freshNovel = novelMapper.selectById(dto.getNovelId());
            if (freshNovel != null) {
                freshNovel.setCommentCount(freshNovel.getCommentCount() + 1);
                novelMapper.updateById(freshNovel);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }*/

        log.info("用户userId={}发表评论novelId={},commentId={}", userId, dto.getNovelId(), comment.getId());
        return toDTO(comment);
    }

    public IPage<CommentDTO> listNovelComments(Long novelId, int page, int size) {
        Novel novel = novelMapper.selectById(novelId);
        if (novel == null) {
            throw new BusinessException(ErrorCode.NOVEL_NOT_FOUND);
        }
        return listComments(novelId, null, page, size);
    }

    public IPage<CommentDTO> listChapterComments(Long novelId, Long chapterId, int page, int size) {
        Novel novel = novelMapper.selectById(novelId);
        if (novel == null) {
            throw new BusinessException(ErrorCode.NOVEL_NOT_FOUND);
        }
        Chapter chapter = chapterMapper.selectById(chapterId);
        if (chapter == null || !chapter.getNovelId().equals(novelId)) {
            throw new BusinessException(ErrorCode.CHAPTER_NOT_FOUND);
        }
        return listComments(novelId, chapterId, page, size);
    }

    private IPage<CommentDTO> listComments(Long novelId, Long chapterId, int page, int size) {
        Page<Comment> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Comment::getNovelId, novelId);
        wrapper.eq(Comment::getStatus, Comment.STATUS_NORMAL); // 只展示未被管理员隐藏的评论
        if (chapterId != null) {
            wrapper.eq(Comment::getChapterId, chapterId);
        } else {
            wrapper.isNull(Comment::getChapterId);
        }
        wrapper.isNull(Comment::getRootId);
        wrapper.orderByDesc(Comment::getCreatedAt);


        //顶层评论
        IPage<Comment> rootPage = commentMapper.selectPage(pageParam, wrapper);

        Page<CommentDTO> resultPage = new Page<>(page, size);
        resultPage.setTotal(rootPage.getTotal());

        if (rootPage.getRecords().isEmpty()) {
            resultPage.setRecords(Collections.emptyList());
            return resultPage;
        }

        //提取顶级评论的 ID 列表
        List<Long> rootIds = rootPage.getRecords().stream()
                .map(Comment::getId)
                .collect(Collectors.toList());

        //子回复
        LambdaQueryWrapper<Comment> replyWrapper = new LambdaQueryWrapper<>();
        replyWrapper.in(Comment::getRootId, rootIds);
        replyWrapper.eq(Comment::getStatus, Comment.STATUS_NORMAL); // 子回复只展示正常状态
        replyWrapper.orderByAsc(Comment::getCreatedAt);
        List<Comment> allReplies = commentMapper.selectList(replyWrapper);

        //父id->子回复
        Map<Long, List<Comment>> repliesMap = allReplies.stream()
                .collect(Collectors.groupingBy(Comment::getRootId));

        //收集所有需要查询的 userId（避免 N+1）
        Set<Long> userIds = new HashSet<>();
        rootPage.getRecords().forEach(c -> userIds.add(c.getUserId()));
        allReplies.forEach(c -> {
            userIds.add(c.getUserId());
            if (c.getReplyToUserId() != null) {
                userIds.add(c.getReplyToUserId());
            }
        });

        //一次性批量查所有用户
        Map<Long, User> userMap;
        if (!userIds.isEmpty()) {
            List<User> users = userMapper.selectBatchIds(userIds);
            userMap = users.stream().collect(Collectors.toMap(User::getId, u -> u));
        }else{
            userMap = Collections.emptyMap();
        }

        //组装最终结果
        List<CommentDTO> dtos = new ArrayList<>();
        for (Comment root : rootPage.getRecords()) {
            //把顶级评论转成 DTO，同时从 userMap 填充昵称
            CommentDTO dto = toDTO(root, userMap);
            //从 repliesMap 取出这条顶级评论下的所有回复
            List<Comment> replies = repliesMap.getOrDefault(root.getId(), Collections.emptyList());
            //把回复列表也转成 DTO，嵌套进顶级评论
            dto.setReplies(replies.stream()
                    .map(r -> toDTO(r, userMap))
                    .collect(Collectors.toList()));
            dtos.add(dto);
        }

        resultPage.setRecords(dtos);
        return resultPage;
    }

    /*@Transactional
    public CommentDTO update(Long userId, Long commentId, UpdateCommentDTO dto) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new BusinessException(ErrorCode.COMMENT_NOT_FOUND);
        }
        if (!comment.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.NO_MODIFY_OTHER_COMMENT);
        }

        String filteredContent = sensitiveWordFilter.filter(dto.getContent());
        if (filteredContent == null || filteredContent.trim().isEmpty()) {
            throw new BusinessException(ErrorCode.COMMENT_CONTENT_ILLEGAL);
        }

        comment.setContent(filteredContent);
        comment.setUpdatedAt(LocalDateTime.now());
        commentMapper.updateById(comment);

        log.info("用户userId={}修改评论commentId={}", userId, commentId);
        return toDTO(comment);
    }
*/
    @Transactional(rollbackFor = Exception.class)
    public void deleteComment(Long commentId, Long userId) {
        Comment comment = commentMapper.selectById(commentId);

        if (comment == null) {
            throw new BusinessException(ErrorCode.COMMENT_NOT_FOUND);
        }

        // 只能删除自己的评论
        if (!Objects.equals(comment.getUserId(), userId)) {
            throw new BusinessException(ErrorCode.NO_DELETE_PERMISSION);
        }

        // 根据 rootId 判断是否为顶级评论
        boolean isRoot = comment.getRootId() == null;

        commentTransactionService.deleteComment(
                commentId,
                comment.getNovelId(),
                isRoot
        );

    }


    public IPage<CommentDTO> listForAdmin(
            int page, int size, Integer status) {

        Page<Comment> pageParam = new Page<>(page, size);

        LambdaQueryWrapper<Comment> wrapper =
                new LambdaQueryWrapper<>();

        if (status != null) {
            wrapper.eq(Comment::getStatus, status);
        }

        wrapper.orderByDesc(Comment::getCreatedAt);

        // 1. 分页查询评论
        IPage<Comment> commentPage =
                commentMapper.selectPage(pageParam, wrapper);

        List<Comment> comments = commentPage.getRecords();

        // 2. 没有评论，直接返回
        if (comments.isEmpty()) {
            return new Page<CommentDTO>(page, size)
                    .setTotal(commentPage.getTotal())
                    .setRecords(Collections.emptyList());
        }

        // 3. 收集所有需要查询的用户 ID
        Set<Long> userIds = new HashSet<>();

        for (Comment comment : comments) {
            userIds.add(comment.getUserId());

            if (comment.getReplyToUserId() != null) {
                userIds.add(comment.getReplyToUserId());
            }
        }

        // 4. 批量查询用户
        List<User> users = userMapper.selectBatchIds(userIds);

        Map<Long, User> userMap = users.stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        // 5. 转换 DTO
        List<CommentDTO> dtos = comments.stream()
                .map(comment -> toDTO(comment, userMap))
                .collect(Collectors.toList());

        // 6. 组装分页结果
        Page<CommentDTO> resultPage = new Page<>(page, size);
        resultPage.setTotal(commentPage.getTotal());
        resultPage.setRecords(dtos);

        return resultPage;
    }

    @Transactional(rollbackFor = Exception.class)
    public void hide(Long commentId) {
        Comment comment = commentMapper.selectById(commentId);

        if (comment == null) {
            throw new BusinessException(ErrorCode.COMMENT_NOT_FOUND);
        }

        // 已经隐藏，不重复处理
        if (Objects.equals(comment.getStatus(), Comment.STATUS_HIDDEN)) {
            return;
        }

        comment.setStatus(Comment.STATUS_HIDDEN);
        commentMapper.updateById(comment);

        log.info("管理员隐藏评论commentId={}", commentId);
    }

    @Transactional(rollbackFor = Exception.class)
    public void show(Long commentId) {
        Comment comment = commentMapper.selectById(commentId);

        if (comment == null) {
            throw new BusinessException(ErrorCode.COMMENT_NOT_FOUND);
        }

        // 用户已经删除的评论不能恢复
        if (Objects.equals(comment.getDeleted(), Comment.DELETED)) {
            throw new BusinessException(ErrorCode.COMMENT_USER_DELETED_CANNOT_RECOVER);
        }

        // 已经正常，不重复处理
        if (Objects.equals(comment.getStatus(), Comment.STATUS_NORMAL)) {
            return;
        }

        comment.setStatus(Comment.STATUS_NORMAL);
        commentMapper.updateById(comment);

        log.info("管理员恢复评论commentId={}", commentId);
    }

    private CommentDTO toDTO(Comment comment) {
        return toDTO(comment, null);
    }

    private CommentDTO toDTO(Comment comment, Map<Long, User> userMap) {
        CommentDTO dto = new CommentDTO();

        // 基础关系字段必须保留，保证楼中楼关系正常
        dto.setId(comment.getId());
        dto.setUserId(comment.getUserId());
        dto.setNovelId(comment.getNovelId());
        dto.setChapterId(comment.getChapterId());
        dto.setRootId(comment.getRootId());
        dto.setParentId(comment.getParentId());
        dto.setReplyToUserId(comment.getReplyToUserId());
        dto.setStatus(comment.getStatus());
        dto.setCreatedAt(comment.getCreatedAt());

        // 已删除的普通回复：显示占位内容，不再展示原用户信息
        if (Objects.equals(comment.getDeleted(), Comment.DELETED)) {
            dto.setContent("该评论已删除");
            dto.setUsername(null);
            dto.setNickname(null);
            dto.setReplyToNickname(null);
            return dto;
        }

        // 正常评论
        dto.setContent(comment.getContent());

        if (userMap != null) {
            User user = userMap.get(comment.getUserId());
            if (user != null) {
                dto.setUsername(user.getUsername());
                dto.setNickname(user.getNickname());
            }

            if (comment.getReplyToUserId() != null) {
                User replyToUser = userMap.get(comment.getReplyToUserId());
                if (replyToUser != null) {
                    dto.setReplyToNickname(replyToUser.getNickname());
                }
            }
        } else {
            User user = userMapper.selectById(comment.getUserId());
            if (user != null) {
                dto.setUsername(user.getUsername());
                dto.setNickname(user.getNickname());
            }

            if (comment.getReplyToUserId() != null) {
                User replyToUser = userMapper.selectById(comment.getReplyToUserId());
                if (replyToUser != null) {
                    dto.setReplyToNickname(replyToUser.getNickname());
                }
            }
        }

        return dto;
    }
}