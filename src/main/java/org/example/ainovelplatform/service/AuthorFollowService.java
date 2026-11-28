package org.example.ainovelplatform.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.example.ainovelplatform.DTO.AuthorFollowDTO;
import org.example.ainovelplatform.DTO.AuthorFollowerDTO;
import org.example.ainovelplatform.common.BusinessException;
import org.example.ainovelplatform.common.ErrorCode;

import org.example.ainovelplatform.entity.Author;
import org.example.ainovelplatform.entity.AuthorFollow;
import org.example.ainovelplatform.mapper.AuthorFollowMapper;
import org.example.ainovelplatform.mapper.AuthorMapper;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;


@Slf4j
@Service
public class AuthorFollowService {

    @Autowired
    private AuthorFollowMapper authorFollowMapper;
    @Autowired
    private AuthorMapper authorMapper;

    @Autowired
    AuthorFollowTransactionService transactionService;


    public void follow(Long userId, Long authorId) {
        Author author = authorMapper.selectById(authorId);
        if (author == null || author.getStatus() != 1) {
            throw new BusinessException(ErrorCode.AUTHOR_NOT_FOUND);
        }
        try{
            transactionService.follow(userId,authorId);
        }catch (DuplicateKeyException e){
            //已经关注过，幂等处理
        }


    }


    public void unfollow(Long userId, Long authorId) {
        transactionService.unfollow(userId,authorId);

    }

    public boolean isFollowing(Long userId , Long authorId) {
        if (userId == null || authorId == null) {
            return false;
        }
        AuthorFollow existing = authorFollowMapper.selectOne(
                new LambdaQueryWrapper<AuthorFollow>()
                        .eq(AuthorFollow::getUserId, userId)
                        .eq(AuthorFollow::getAuthorId, authorId));
        return existing != null;
    }

    public IPage<AuthorFollowDTO> listFollowedAuthors(Long userId, int page, int size) {
        Page<AuthorFollowDTO> pageParam = new Page<>(page, size);

        return authorFollowMapper.selectFollowedAuthors(pageParam, userId);

    }

    public IPage<AuthorFollowerDTO> listFollowers(Long authorId, int page, int size) {
        Author author = authorMapper.selectById(authorId);
        if (author == null) {
            throw new BusinessException(ErrorCode.AUTHOR_NOT_FOUND);
        }

        Page<AuthorFollowerDTO> pageParam = new Page<>(page, size);

        return authorFollowMapper.selectFollowers(pageParam, authorId);
    }


}