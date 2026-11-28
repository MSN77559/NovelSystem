package org.example.ainovelplatform.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.*;
import org.example.ainovelplatform.DTO.FavoriteDTO;
import org.example.ainovelplatform.entity.Favorite;

@Mapper
public interface FavoriteMapper extends BaseMapper<Favorite> {

    /**
     * 插入收藏记录，忽略重复收藏
     * 重复收藏时由数据库唯一索引触发 DuplicateKeyException
     */
    @Insert("""
        INSERT INTO favorite (user_id, novel_id)
        VALUES (#{userId}, #{novelId})
        """)
    int insert(
            @Param("userId") Long userId,
            @Param("novelId") Long novelId
    );


    /**
     * 删除收藏记录
     */
    @Delete("""
    DELETE FROM favorite
    WHERE user_id = #{userId}
      AND novel_id = #{novelId}
    """)
    int deleteByUserAndNovel(
            @Param("userId") Long userId,
            @Param("novelId") Long novelId
    );


    /**
     * 解决原有n+1问题
     * 用一条 JOIN 查询，一次性获取收藏记录、小说、分类和作者的信息
     */
    @Select("""
    SELECT
        f.id AS id,
        f.novel_id AS novelId,
        f.created_at AS createdAt,

        n.title AS title,
        n.cover AS cover,
        n.introduction AS introduction,
        n.category_id AS categoryId,
        n.word_count AS wordCount,
        n.chapter_count AS chapterCount,
        n.favorite_count AS favoriteCount,
        n.status AS status,

        c.name AS categoryName,
        a.pen_name AS authorName

    FROM favorite f
    LEFT JOIN novel n ON f.novel_id = n.id
    LEFT JOIN category c ON n.category_id = c.id
    LEFT JOIN author a ON n.author_id = a.id

    WHERE f.user_id = #{userId}

    AND (
        #{categoryId} IS NULL
        OR n.category_id = #{categoryId}
        OR c.parent_id = #{categoryId}
    )

    ORDER BY f.created_at DESC
    """)
    IPage<FavoriteDTO> selectFavoritePage(
            Page<FavoriteDTO> page,
            @Param("userId") Long userId,
            @Param("categoryId") Long categoryId
    );
}