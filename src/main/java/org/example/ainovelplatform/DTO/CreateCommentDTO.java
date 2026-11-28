package org.example.ainovelplatform.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateCommentDTO {
    @NotNull(message = "小说ID不能为空")
    private Long novelId;

    private Long chapterId;

    private Long rootId;

    private Long parentId;

    private Long replyToUserId;

    @NotBlank(message = "评论内容不能为空")
    @Size(min = 1, max = 1000, message = "评论内容长度必须在1-1000字符之间")
    private String content;
}
