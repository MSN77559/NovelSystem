package org.example.ainovelplatform.DTO;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AuthorFollowerDTO {
    private Long userId;
    private String username;
    private LocalDateTime followedAt;
}