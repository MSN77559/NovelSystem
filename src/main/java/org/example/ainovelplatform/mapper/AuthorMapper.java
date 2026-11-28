package org.example.ainovelplatform.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;
import org.example.ainovelplatform.entity.Author;

@Mapper
public interface AuthorMapper extends BaseMapper<Author> {
    @Update("""
    UPDATE author
    SET follower_count = follower_count + 1
    WHERE id = #{authorId}
    """)
    int incrementFollowerCount(@Param("authorId") Long authorId);

    @Update("""
    UPDATE author
    SET follower_count = GREATEST(follower_count - 1, 0)
    WHERE id = #{authorId}
    """)
    int decrementFollowerCount(@Param("authorId") Long authorId);
}