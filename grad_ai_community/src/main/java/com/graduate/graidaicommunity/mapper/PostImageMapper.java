package com.graduate.graidaicommunity.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.graduate.graidaicommunity.pojo.PostImage;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface PostImageMapper extends BaseMapper<PostImage> {

    @Select("SELECT url FROM post_image WHERE post_id = #{postId} ORDER BY sort ASC, id ASC")
    List<String> selectUrlsByPostId(Long postId);

    @Delete("DELETE FROM post_image WHERE post_id = #{postId}")
    int deleteByPostId(Long postId);
}
