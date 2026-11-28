package org.example.ainovelplatform.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.*;
import org.example.ainovelplatform.entity.Comment;

@Mapper
public interface CommentMapper extends BaseMapper<Comment> {

    // 查询根评论及其所有回复的数量
    // 统计评论树中尚未被用户删除的评论数量
    @Select("""
    SELECT COUNT(*)
    FROM comment
    WHERE (id = #{commentId} OR root_id = #{commentId})
      AND deleted = 0
    """)
    int countCommentTree(@Param("commentId") Long commentId);

    // 删除根评论及其所有回复
    @Delete("""
    DELETE FROM comment
    WHERE id = #{commentId}
       OR root_id = #{commentId}
    """)
    int deleteCommentTree(@Param("commentId") Long commentId);

    @Update("""
    UPDATE comment
    SET deleted = 1
    WHERE id = #{commentId}
      AND deleted = 0
    """)
    int logicalDelete(@Param("commentId") Long commentId);
}
