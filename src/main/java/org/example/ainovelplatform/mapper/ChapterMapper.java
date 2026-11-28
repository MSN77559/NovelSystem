package org.example.ainovelplatform.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.example.ainovelplatform.entity.Chapter;

import java.util.AbstractMap;

@Mapper
public interface ChapterMapper extends BaseMapper<Chapter> {

    @Select("""
    SELECT
    COUNT(*) AS chapterCount,
    COALESCE(SUM(word_count), 0) AS totalWordCount
    FROM chapter
    WHERE novel_id = #{novelId}
    AND status = 3;
    """)
    AbstractMap.SimpleEntry<Long,Long> NovelStatistics(Long novelId);//两个值映射可能有问题

}