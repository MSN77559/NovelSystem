package org.example.ainovelplatform.DTO;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AuthorDTO {
    private Long id;
    private Long userId;
    private String username;
    private String penName;
    private String introduction;
    private Integer status;
    private LocalDateTime createdAt;
}