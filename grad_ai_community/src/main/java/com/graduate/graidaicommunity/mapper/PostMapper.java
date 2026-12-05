package com.graduate.graidaicommunity.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.graduate.graidaicommunity.pojo.Post;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface PostMapper extends BaseMapper<Post> {

    @Update("UPDATE sys_post SET like_count = #{count} WHERE id = #{postId}")
    int updateLikeCount(@Param("postId") Long postId, @Param("count") Long count);

    @Select("SELECT like_count FROM sys_post WHERE id = #{postId}")
    Long selectLikeCount(Long postId);
/**
 * 查询帖子列表，并标记当前用户是否收藏
 * sort=hot 时按热度排序（点赞×10 + 评论×5 + 浏览）
 */
    @Select("<script>SELECT p.*, " +
        "CASE WHEN f.id IS NOT NULL THEN 1 ELSE 0 END as is_favorited " +
        "FROM sys_post p " +
        "LEFT JOIN sys_favorite f ON p.id = f.post_id AND f.user_id = #{userId} " +
        "ORDER BY " +
        "<choose>" +
        "<when test=\"sort == 'hot'\">" +
        "(IFNULL(p.like_count,0) * 10 + IFNULL(p.comment_count,0) * 5 + IFNULL(p.view_count,0)) DESC, p.create_time DESC" +
        "</when>" +
        "<otherwise>p.create_time DESC</otherwise>" +
        "</choose>" +
        "</script>")
        IPage<Post> selectListWithFavorite(Page<Post> page,
                                           @Param("userId") Long userId,
                                           @Param("sort") String sort);

    /**
     * 按栏目筛选：帖子挂在栏目本身或其二级分类下，或带有该栏目下的话题
     */
    @Select("<script>SELECT p.*, " +
            "CASE WHEN f.id IS NOT NULL THEN 1 ELSE 0 END as is_favorited " +
            "FROM sys_post p " +
            "LEFT JOIN sys_favorite f ON p.id = f.post_id AND f.user_id = #{userId} " +
            "WHERE (p.category_id IN (SELECT id FROM category WHERE id = #{categoryId} OR parent_id = #{categoryId}) " +
            "   OR EXISTS (SELECT 1 FROM post_tag pt JOIN tag t ON pt.tag_id = t.id " +
            "              WHERE pt.post_id = p.id AND t.category_id = #{categoryId})) " +
            "ORDER BY " +
            "<choose>" +
            "<when test=\"sort == 'hot'\">" +
            "(IFNULL(p.like_count,0) * 10 + IFNULL(p.comment_count,0) * 5 + IFNULL(p.view_count,0)) DESC, p.create_time DESC" +
            "</when>" +
            "<otherwise>p.create_time DESC</otherwise>" +
            "</choose>" +
            "</script>")
    IPage<Post> selectListByCategoryWithTags(Page<Post> page,
                                            @Param("categoryId") Long categoryId,
                                            @Param("userId") Long userId,
                                            @Param("sort") String sort);

    /**
     * 话题页：按标签取帖子，并标记当前用户是否收藏
     */
    @Select("<script>SELECT p.*, " +
            "CASE WHEN f.id IS NOT NULL THEN 1 ELSE 0 END as is_favorited " +
            "FROM sys_post p " +
            "JOIN post_tag pt ON pt.post_id = p.id " +
            "LEFT JOIN sys_favorite f ON p.id = f.post_id AND f.user_id = #{userId} " +
            "WHERE pt.tag_id = #{tagId} " +
            "ORDER BY " +
            "<choose>" +
            "<when test=\"sort == 'hot'\">" +
            "(IFNULL(p.like_count,0) * 10 + IFNULL(p.comment_count,0) * 5 + IFNULL(p.view_count,0)) DESC, p.create_time DESC" +
            "</when>" +
            "<otherwise>p.create_time DESC</otherwise>" +
            "</choose>" +
            "</script>")
    IPage<Post> selectListByTagWithFavorite(Page<Post> page,
                                            @Param("tagId") Long tagId,
                                            @Param("userId") Long userId,
                                            @Param("sort") String sort);

    /**
     * 搜索：标题、正文、话题名都能命中
     */
    @Select("SELECT p.*, " +
            "CASE WHEN f.id IS NOT NULL THEN 1 ELSE 0 END as is_favorited " +
            "FROM sys_post p " +
            "LEFT JOIN sys_favorite f ON p.id = f.post_id AND f.user_id = #{userId} " +
            "WHERE p.title LIKE CONCAT('%', #{keyword}, '%') " +
            "   OR p.content LIKE CONCAT('%', #{keyword}, '%') " +
            "   OR EXISTS (SELECT 1 FROM post_tag pt JOIN tag t ON pt.tag_id = t.id " +
            "              WHERE pt.post_id = p.id AND t.name LIKE CONCAT('%', #{keyword}, '%')) " +
            "ORDER BY p.create_time DESC")
    IPage<Post> searchWithTags(Page<Post> page,
                               @Param("keyword") String keyword,
                               @Param("userId") Long userId);

    /**
     * 浏览数 +1
     */
    @Update("UPDATE sys_post SET view_count = view_count + 1 WHERE id = #{postId}")
    int incrementViewCount(@Param("postId") Long postId);

    /**
     * 用户主页统计：该用户所有帖子获得的点赞总数
     */
    @Select("SELECT IFNULL(SUM(like_count), 0) FROM sys_post WHERE user_id = #{userId}")
    Long selectTotalLikesByUser(@Param("userId") Long userId);
}