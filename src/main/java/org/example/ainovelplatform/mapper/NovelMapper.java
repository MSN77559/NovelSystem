package org.example.ainovelplatform.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;
import org.example.ainovelplatform.entity.Novel;

@Mapper
public interface NovelMapper extends BaseMapper<Novel> {

    /*
    * 小说收藏数+1
    * */
    @Update("""
        UPDATE novel
        SET favorite_count = favorite_count + 1
        WHERE id = #{novelId}
        """)
    int incrementFavoriteCount(@Param("novelId")Long novelId);//sql原子语句

    /**
     * 小说收藏数 -1，最低为 0
     */
    @Update("""
    UPDATE novel
    SET favorite_count = GREATEST(favorite_count - 1, 0)
    WHERE id = #{novelId}
    """)
    int decrementFavoriteCount(@Param("novelId") Long novelId);


    /**
     * 小说评论数 +1
     */
    @Update("""
    UPDATE novel
    SET comment_count = comment_count + 1
    WHERE id = #{novelId}
    """)
    int incrementCommentCount(@Param("novelId") Long novelId);

    /**
     * 小说评论数 -1，最低为 0
     */
    @Update("""
    UPDATE novel
    SET comment_count = GREATEST(comment_count - #{count}, 0)
    WHERE id = #{novelId}
    """)
    int decrementCommentCount(
            @Param("novelId") Long novelId,
            @Param("count") int count
    );


    @Update("""
    UPDATE novel
    SET status = #{targetStatus},
        rejected_reason = #{rejectedReason}
    WHERE id = #{novelId}
      AND status = #{expectedStatus}
    """)
    int updateStatusIfCurrent(
            @Param("novelId") Long novelId,
            @Param("expectedStatus") Integer expectedStatus,
            @Param("targetStatus") Integer targetStatus,
            @Param("rejectedReason") String rejectedReason
    );

    @Update("""
    UPDATE novel
    SET chapter_count = #{chapterCount},
        word_count = #{wordCount}
    WHERE id = #{novelId}
    """)
    int updateChapterStatistics(
            @Param("novelId") Long novelId,
            @Param("chapterCount") int chapterCount,
            @Param("wordCount") int wordCount
    );

    @Update("""
    UPDATE novel
    SET view_count = view_count + #{delta}
    WHERE id = #{novelId}
    """)
    int incrementViewCount(@Param("novelId") Long novelId, @Param("delta") long delta);

}