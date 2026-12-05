package com.graduate.graidaicommunity.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.graduate.graidaicommunity.pojo.Tag;
import com.graduate.graidaicommunity.vo.PostTagVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface TagMapper extends BaseMapper<Tag> {

    /**
     * 批量查询帖子的标签，避免列表 N+1
     */
    @Select({"<script>",
            "SELECT pt.post_id AS postId, t.id AS tagId, t.name AS tagName, t.category_id AS categoryId",
            "FROM post_tag pt JOIN tag t ON pt.tag_id = t.id",
            "WHERE pt.post_id IN",
            "<foreach collection='postIds' item='postId' open='(' separator=',' close=')'>#{postId}</foreach>",
            "ORDER BY t.sort ASC, t.id ASC",
            "</script>"})
    List<PostTagVO> selectTagsByPostIds(@Param("postIds") List<Long> postIds);

    /**
     * 使用次数增减，delta 为负数时用于删帖回退
     */
    @Update("UPDATE tag SET use_count = GREATEST(0, use_count + #{delta}) WHERE id = #{tagId}")
    int updateUseCount(@Param("tagId") Long tagId, @Param("delta") int delta);
}
