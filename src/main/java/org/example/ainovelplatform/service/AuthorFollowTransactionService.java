package org.example.ainovelplatform.service;

import lombok.RequiredArgsConstructor;
import org.example.ainovelplatform.mapper.AuthorFollowMapper;
import org.example.ainovelplatform.mapper.AuthorMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
@RequiredArgsConstructor
public class AuthorFollowTransactionService {

    private final AuthorFollowMapper authorFollowMapper;
    private final AuthorMapper authorMapper;

    @Transactional(rollbackFor = Exception.class)
    public void follow(Long userId, Long authorId) {
        authorFollowMapper.insertFollow(userId, authorId);
        authorMapper.incrementFollowerCount(authorId);
    }

    @Transactional(rollbackFor = Exception.class)
    public void unfollow(Long userId, Long authorId) {
        int rows = authorFollowMapper.deleteFollow(userId, authorId);

        if (rows == 1) {
            authorMapper.decrementFollowerCount(authorId);
        }
    }
}