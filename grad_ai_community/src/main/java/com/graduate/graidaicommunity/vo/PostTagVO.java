package com.graduate.graidaicommunity.vo;

import lombok.Data;

/**
 * 一次查询批量取出“帖子 -> 标签”关系，供列表回填 tags 使用
 */
@Data
public class PostTagVO {
    private Long postId;
    private Long tagId;
    private String tagName;
    private Long categoryId;
}
