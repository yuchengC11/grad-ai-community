package com.graduate.graidaicommunity.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.graduate.graidaicommunity.common.Result;
import com.graduate.graidaicommunity.pojo.Post;

import java.util.List;

public interface PostService extends IService<Post> {

    Result<?> getPostList(Integer pageNum, Integer pageSize, Long parentCategoryId, Long categoryId, String sort);

    Result<?> getPostDetail(Long id);

    Result<?> addPost(Post post, List<Long> tagIds);

    Result<?> updatePost(Long postId, Post post, List<Long> tagIds);

    Result<?> getPostsByTag(Long tagId, Integer pageNum, Integer pageSize, String sort);

    Result<?> toggleLike(Long postId);

    Result<?> getLikeStatus(Long postId);

    Result<?> getMyLikedPosts(Integer pageNum, Integer pageSize);

    Result<?> searchPosts(String keyword, Integer pageNum, Integer pageSize);

    Result<?> getPostsByUser(Long userId, Integer pageNum, Integer pageSize);

    Result<?> getMyPosts(Integer pageNum, Integer pageSize);
    Result<?> deletePost(Long postId);

    /** 管理员删除任意帖子（跳过作者校验） */
    Result<?> deletePostAsAdmin(Long postId);
}