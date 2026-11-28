package org.example.ainovelplatform.DTO;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AuthorFollowDTO {
    private Long authorId;
    private String penName;
    private String introduction;
    private Long followerCount;

    private LocalDateTime followedAt;
}