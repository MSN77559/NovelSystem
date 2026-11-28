package org.example.ainovelplatform.DTO;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class CommentDTO {
    private Long id;
    private Long userId;
    private String username;
    private String nickname;
    private Long novelId;
    private Long chapterId;
    private Long rootId;
    private Long parentId;
    private Long replyToUserId;
    private String replyToNickname;
    private String content;
    private Integer status;
    private LocalDateTime createdAt;
    private List<CommentDTO> replies;
}
