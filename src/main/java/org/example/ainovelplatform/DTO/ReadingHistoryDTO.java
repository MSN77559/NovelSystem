package org.example.ainovelplatform.DTO;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ReadingHistoryDTO {
    private Long id;
    private Long novelId;
    private String novelTitle;
    private String novelCover;
    private String categoryName;
    private Integer novelStatus;
    private Long chapterId;
    private Integer chapterNo;
    private String chapterTitle;
    private Integer progress;
    private LocalDateTime lastReadAt;
}
