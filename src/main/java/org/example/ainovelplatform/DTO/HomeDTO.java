package org.example.ainovelplatform.DTO;

import lombok.Data;

import java.util.List;

@Data
public class HomeDTO {
    private List<NovelDTO> hotNovels;
    private List<NovelDTO> latestNovels;
    private List<NovelDTO> updateNovels;
}