package org.example.ainovelplatform.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.example.ainovelplatform.DTO.ReadingHistoryDTO;
import org.example.ainovelplatform.entity.ReadingHistory;

@Mapper
public interface ReadingHistoryMapper extends BaseMapper<ReadingHistory> {

    @Insert("""
    INSERT INTO reading_history
        (user_id, novel_id, chapter_id, progress, last_read_at)
    VALUES
        (#{userId}, #{novelId}, #{chapterId}, #{progress}, NOW()) AS new
    ON DUPLICATE KEY UPDATE
        chapter_id = new.chapter_id,
        progress = new.progress,
        last_read_at = new.last_read_at
    """)
    int upsert(
            @Param("userId") Long userId,
            @Param("novelId") Long novelId,
            @Param("chapterId") Long chapterId,
            @Param("progress") Integer progress
    );


    /**
     * 分页查询最近阅读记录，JOIN 小说和章节，避免 N+1 查询
     */
    @Select("""
    SELECT
        rh.id AS id,
        rh.novel_id AS novelId,
        n.title AS novelTitle,
        n.cover AS novelCover,
        category.name AS categoryName,
        n.status AS novelStatus,

        rh.chapter_id AS chapterId,
        c.chapter_no AS chapterNo,
        c.title AS chapterTitle,

        rh.progress AS progress,
        rh.last_read_at AS lastReadAt

    FROM reading_history rh
    LEFT JOIN novel n ON rh.novel_id = n.id
    LEFT JOIN category ON n.category_id = category.id
    LEFT JOIN chapter c ON rh.chapter_id = c.id

    WHERE rh.user_id = #{userId}

    ORDER BY rh.last_read_at DESC, rh.id DESC
    """)
    IPage<ReadingHistoryDTO> selectRecentPage(
            Page<ReadingHistoryDTO> page,
            @Param("userId") Long userId
    );
}
