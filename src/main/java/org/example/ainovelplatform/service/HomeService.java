package org.example.ainovelplatform.service;

import lombok.extern.slf4j.Slf4j;
import org.example.ainovelplatform.DTO.HomeDTO;
import org.example.ainovelplatform.common.RankingType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
@Slf4j
@Service
public class HomeService {

    @Autowired
    private RankingCacheService rankingCacheService;

    /**
     * 获取首页数据
     */
    public HomeDTO home() {
        HomeDTO home = new HomeDTO();
        home.setHotNovels(rankingCacheService.ranking(RankingType.HOT, 50));
        home.setLatestNovels(rankingCacheService.ranking(RankingType.NEW, 50));
        home.setUpdateNovels(rankingCacheService.ranking(RankingType.UPDATE, 50));
        return home;
    }











}