package org.example.ainovelplatform.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.*;
import org.example.ainovelplatform.DTO.AuthorFollowDTO;
import org.example.ainovelplatform.DTO.AuthorFollowerDTO;
import org.example.ainovelplatform.entity.AuthorFollow;

@Mapper
public interface AuthorFollowMapper extends BaseMapper<AuthorFollow> {
    @Insert("""
        INSERT INTO author_follow (user_id, author_id)
        VALUES (#{userId}, #{authorId})
        """)
    int insertFollow(@Param("userId") Long userId,
                     @Param("authorId") Long authorId);

    @Delete("""
        DELETE FROM author_follow
        WHERE user_id = #{userId}
          AND author_id = #{authorId}
        """)
    int deleteFollow(@Param("userId") Long userId,
                     @Param("authorId") Long authorId);


    @Select("""
    SELECT
        a.id AS authorId,
        a.pen_name AS penName,
        a.introduction AS introduction,
        a.follower_count AS followerCount,
        af.created_at AS followedAt
    FROM author_follow af
    INNER JOIN author a ON af.author_id = a.id
    WHERE af.user_id = #{userId}
    ORDER BY af.created_at DESC
    """)
    IPage<AuthorFollowDTO> selectFollowedAuthors(
            Page<AuthorFollowDTO> page,
            @Param("userId") Long userId
    );

    @Select("""
    SELECT
        u.id AS userId,
        u.username AS username,
        af.created_at AS followedAt
    FROM author_follow af
    INNER JOIN user u ON af.user_id = u.id
    WHERE af.author_id = #{authorId}
    ORDER BY af.created_at DESC
    """)
    IPage<AuthorFollowerDTO> selectFollowers(
            Page<AuthorFollowerDTO> page,
            @Param("authorId") Long authorId
    );
}