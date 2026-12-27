package com.graduate.graidaicommunity.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.graduate.graidaicommunity.common.Result;
import com.graduate.graidaicommunity.mapper.ReportMapper;
import com.graduate.graidaicommunity.pojo.Comment;
import com.graduate.graidaicommunity.pojo.Post;
import com.graduate.graidaicommunity.pojo.Report;
import com.graduate.graidaicommunity.pojo.SysUser;
import com.graduate.graidaicommunity.service.CommentService;
import com.graduate.graidaicommunity.service.PostService;
import com.graduate.graidaicommunity.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 管理后台接口：仅 ADMIN 角色可访问（由 JwtInterceptor 统一校验）。
 */
@Slf4j
@RestController
@RequestMapping("/admin")
public class AdminController {

    @Resource
    private PostService postService;
    @Resource
    private CommentService commentService;
    @Resource
    private UserService userService;
    @Resource
    private ReportMapper reportMapper;

    /**
     * 数据概览
     */
    @GetMapping("/stats")
    public Result<Map<String, Object>> stats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("userCount", userService.count());
        stats.put("postCount", postService.count());
        stats.put("commentCount", commentService.count());
        stats.put("bannedCount", userService.count(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getStatus, "BANNED")));
        stats.put("todayPostCount", postService.count(
                new LambdaQueryWrapper<Post>().ge(Post::getCreateTime, LocalDate.now().atStartOfDay())));
        stats.put("pendingReportCount", reportMapper.selectCount(
                new LambdaQueryWrapper<Report>().eq(Report::getStatus, "PENDING")));
        stats.put("pendingVerifyCount", userService.count(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getVerifyStatus, "PENDING")));
        return Result.success(stats);
    }

    /**
     * 帖子管理列表
     */
    @GetMapping("/post/list")
    public Result<Map<String, Object>> postList(@RequestParam(defaultValue = "1") Integer pageNum,
                                                @RequestParam(defaultValue = "10") Integer pageSize,
                                                @RequestParam(required = false) String keyword) {
        Page<Post> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<Post> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            wrapper.like(Post::getTitle, keyword.trim());
        }
        wrapper.orderByDesc(Post::getCreateTime);
        postService.page(page, wrapper);

        Map<Long, String> nicknames = nicknameMap(
                page.getRecords().stream().map(Post::getUserId).collect(Collectors.toList()));
        List<Map<String, Object>> records = page.getRecords().stream().map(post -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", post.getId());
            item.put("title", post.getTitle());
            item.put("content", post.getContent());
            item.put("userId", post.getUserId());
            item.put("nickname", nicknames.getOrDefault(post.getUserId(), "已注销用户"));
            item.put("categoryId", post.getCategoryId());
            item.put("viewCount", post.getViewCount());
            item.put("likeCount", post.getLikeCount());
            item.put("commentCount", post.getCommentCount());
            item.put("createTime", post.getCreateTime());
            return item;
        }).collect(Collectors.toList());

        Map<String, Object> data = new HashMap<>();
        data.put("records", records);
        data.put("total", page.getTotal());
        return Result.success(data);
    }

    /**
     * 管理员删除帖子
     */
    @DeleteMapping("/post/{id}")
    public Result<?> deletePost(@PathVariable Long id) {
        return postService.deletePostAsAdmin(id);
    }

    /**
     * 评论管理列表
     */
    @GetMapping("/comment/list")
    public Result<Map<String, Object>> commentList(@RequestParam(defaultValue = "1") Integer pageNum,
                                                   @RequestParam(defaultValue = "10") Integer pageSize,
                                                   @RequestParam(required = false) String keyword) {
        Page<Comment> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            wrapper.like(Comment::getContent, keyword.trim());
        }
        wrapper.orderByDesc(Comment::getCreateTime);
        commentService.page(page, wrapper);

        Map<Long, String> nicknames = nicknameMap(
                page.getRecords().stream().map(Comment::getUserId).collect(Collectors.toList()));
        Map<Long, String> postTitles = postTitles(
                page.getRecords().stream().map(Comment::getPostId).collect(Collectors.toList()));

        List<Map<String, Object>> records = page.getRecords().stream().map(comment -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", comment.getId());
            item.put("content", comment.getContent());
            item.put("userId", comment.getUserId());
            item.put("nickname", nicknames.getOrDefault(comment.getUserId(), "已注销用户"));
            item.put("postId", comment.getPostId());
            item.put("postTitle", postTitles.getOrDefault(comment.getPostId(), "帖子已删除"));
            item.put("createTime", comment.getCreateTime());
            return item;
        }).collect(Collectors.toList());

        Map<String, Object> data = new HashMap<>();
        data.put("records", records);
        data.put("total", page.getTotal());
        return Result.success(data);
    }

    /**
     * 管理员删除评论
     */
    @DeleteMapping("/comment/{id}")
    public Result<?> deleteComment(@PathVariable Long id) {
        return commentService.deleteCommentByAdmin(id);
    }

    /**
     * 用户管理列表
     */
    @GetMapping("/user/list")
    public Result<Map<String, Object>> userList(@RequestParam(defaultValue = "1") Integer pageNum,
                                                @RequestParam(defaultValue = "10") Integer pageSize,
                                                @RequestParam(required = false) String keyword) {
        Page<SysUser> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(SysUser::getUsername, kw).or().like(SysUser::getNickname, kw));
        }
        wrapper.orderByAsc(SysUser::getId);
        userService.page(page, wrapper);

        List<Map<String, Object>> records = page.getRecords().stream().map(user -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", user.getId());
            item.put("username", user.getUsername());
            item.put("nickname", user.getNickname());
            item.put("avatar", user.getAvatar());
            item.put("role", user.getRole());
            item.put("status", user.getStatus());
            item.put("studentNo", user.getStudentNo());
            item.put("verifyStatus", user.getVerifyStatus());
            item.put("creditScore", user.getCreditScore());
            item.put("createTime", user.getCreateTime());
            return item;
        }).collect(Collectors.toList());

        Map<String, Object> data = new HashMap<>();
        data.put("records", records);
        data.put("total", page.getTotal());
        return Result.success(data);
    }

    /**
     * 封禁 / 解封用户
     */
    @PutMapping("/user/{id}/status")
    public Result<?> updateUserStatus(@PathVariable Long id, @RequestParam String status) {
        return userService.updateStatus(id, status);
    }

    /**
     * 设为管理员 / 取消管理员
     */
    @PutMapping("/user/{id}/role")
    public Result<?> updateUserRole(@PathVariable Long id, @RequestParam String role) {
        return userService.updateRole(id, role);
    }

    /**
     * 审核学生认证：approved=true 通过，false 驳回
     */
    @PutMapping("/user/{id}/verify")
    public Result<?> reviewUserVerify(@PathVariable Long id, @RequestParam boolean approved) {
        return userService.reviewStudentVerify(id, approved);
    }

    private Map<Long, String> nicknameMap(List<Long> userIds) {
        List<Long> ids = userIds.stream().filter(java.util.Objects::nonNull).distinct()
                .collect(Collectors.toList());
        if (ids.isEmpty()) {
            return new HashMap<>();
        }
        return userService.listByIds(ids).stream()
                .collect(Collectors.toMap(SysUser::getId,
                        u -> u.getNickname() == null ? u.getUsername() : u.getNickname(),
                        (a, b) -> a));
    }

    private Map<Long, String> postTitles(List<Long> postIds) {
        List<Long> ids = postIds.stream().filter(java.util.Objects::nonNull).distinct()
                .collect(Collectors.toList());
        if (ids.isEmpty()) {
            return new HashMap<>();
        }
        return postService.listByIds(ids).stream()
                .collect(Collectors.toMap(Post::getId, p -> p.getTitle() == null ? "" : p.getTitle(), (a, b) -> a));
    }
}
