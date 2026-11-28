package org.example.ainovelplatform.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.example.ainovelplatform.DTO.AuthorDTO;
import org.example.ainovelplatform.DTO.AuthorPublicDTO;
import org.example.ainovelplatform.common.BusinessException;
import org.example.ainovelplatform.common.ErrorCode;
import org.example.ainovelplatform.common.Jwt;
import org.example.ainovelplatform.entity.Author;
import org.example.ainovelplatform.entity.User;
import org.example.ainovelplatform.mapper.AuthorMapper;
import org.example.ainovelplatform.mapper.UserMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
public class AuthorService {

    @Autowired
    private AuthorMapper authorMapper;
    @Autowired
    private UserMapper userMapper;


    public void register(AuthorDTO authorDTO) {
        log.info("作者注册请求: userId={}, penName={}", authorDTO.getUserId(), authorDTO.getPenName());

        // 1. 查重：该用户是否已经是作者
        Author existAuthor = authorMapper.selectOne(
                new LambdaQueryWrapper<Author>()
                        .eq(Author::getUserId, authorDTO.getUserId())
                        .in(Author::getStatus, 0, 1));
        if (existAuthor != null) {
            if (existAuthor.getStatus() == 0) {
                throw new BusinessException(ErrorCode.AUTHOR_APPLY_PENDING);
            }
            throw new BusinessException(ErrorCode.ALREADY_AUTHOR);
        }

        // 2. 查重：笔名是否已存在
        Author existPenName = authorMapper.selectOne(
                new LambdaQueryWrapper<Author>()
                        .eq(Author::getPenName, authorDTO.getPenName()));
        if (existPenName != null) {
            throw new BusinessException(ErrorCode.PEN_NAME_EXISTS);
        }

        // 3. 校验用户是否存在
        User user = userMapper.selectById(authorDTO.getUserId());
        if (user == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }

        // 4. 转换：把 DTO 转换为数据库实体 Author
        Author newAuthor = new Author();
        newAuthor.setUserId(authorDTO.getUserId());
        newAuthor.setPenName(authorDTO.getPenName());
        newAuthor.setIntroduction(authorDTO.getIntroduction());
        newAuthor.setStatus(0);

        // 5. 插入：保存到数据库
        try {
            authorMapper.insert(newAuthor);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ErrorCode.ALREADY_AUTHOR_OR_PEN_NAME_EXISTS);
        }
    }

    public Author getProfile(Long userId) {
        return authorMapper.selectOne(
                new LambdaQueryWrapper<Author>()
                        .eq(Author::getUserId, userId)
                        .eq(Author::getStatus, 1));
    }

    public AuthorPublicDTO getPublicProfile(Long authorId) {
        Author author = authorMapper.selectById(authorId);
        if (author == null || !Integer.valueOf(1).equals(author.getStatus())) {
            throw new BusinessException(ErrorCode.AUTHOR_NOT_FOUND);
        }
        Long followerCount = author.getFollowerCount();
        return new AuthorPublicDTO(author.getId(), author.getPenName(), author.getIntroduction(),
                followerCount == null ? 0L : followerCount);
    }

    public void updateProfile(Long userId, AuthorDTO authorDTO) {
        Author author = authorMapper.selectOne(
                new LambdaQueryWrapper<Author>()
                        .eq(Author::getUserId, userId)
                        .eq(Author::getStatus, 1));
        if (author == null) {
            throw new BusinessException(ErrorCode.AUTHOR_DATA_ERROR);
        }
        if (authorDTO.getPenName() != null && !authorDTO.getPenName().equals(author.getPenName())) {
            Author existPenName = authorMapper.selectOne(
                    new LambdaQueryWrapper<Author>()
                            .eq(Author::getPenName, authorDTO.getPenName()));
            if (existPenName != null) {
                throw new BusinessException(ErrorCode.PEN_NAME_EXISTS);
            }
            author.setPenName(authorDTO.getPenName());
        }
        Optional.ofNullable(authorDTO.getIntroduction()).ifPresent(author::setIntroduction);
        authorMapper.updateById(author);
        log.info("作者userId={}修改了个人资料", userId);
    }
}
