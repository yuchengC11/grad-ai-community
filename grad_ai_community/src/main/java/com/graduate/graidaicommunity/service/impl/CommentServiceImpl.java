package com.graduate.graidaicommunity.service.impl;
import com.graduate.graidaicommunity.util.RedisUtil;
import javax.annotation.Resource;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.graduate.graidaicommunity.common.Result;
import com.graduate.graidaicommunity.common.UserContext;
import com.graduate.graidaicommunity.mapper.CommentMapper;
import com.graduate.graidaicommunity.mapper.MessageMapper;
import com.graduate.graidaicommunity.pojo.Comment;
import com.graduate.graidaicommunity.pojo.Post;
import com.graduate.graidaicommunity.pojo.SysUser;
import com.graduate.graidaicommunity.pojo.SysMessage;
import com.graduate.graidaicommunity.service.CommentService;
import com.graduate.graidaicommunity.service.PostService;
import com.graduate.graidaicommunity.service.UserService;
import com.graduate.graidaicommunity.util.RedisUtil;
import com.graduate.graidaicommunity.vo.CommentAddDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class CommentServiceImpl extends ServiceImpl<CommentMapper, Comment> implements CommentService {
    @Resource
    private RedisUtil redisUtil;
    @Resource
    private UserService userService;

    @Resource
    private PostService postService;
    @Resource
    private MessageMapper messageMapper;


    private static final String COMMENT_COUNT_KEY_PREFIX = "post:comment:count:";
    private static final String COMMENT_COUNT_SYNC_KEY = "post:comment:sync";

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> addComment(CommentAddDTO dto) {
        // 1. 校验帖子是否存在
        Post post = postService.getById(dto.getPostId());
        if (post == null) {
            return Result.fail(400, "帖子不存在，无法评论");
        }

        // 2. 保存评论记录（立即写Mysql，事务内）
        Long commenterId = UserContext.getUserId();
        // 学生认证拦截：仅已认证用户可评论（管理员账号已被拦截器禁止评论）
        SysUser commenter = userService.getById(commenterId);
        if (commenter == null || !"VERIFIED".equals(commenter.getVerifyStatus())) {
            return Result.fail(403, "请先完成学生认证后再评论");
        }
        Comment comment = new Comment();
        comment.setPostId(dto.getPostId());
        comment.setUserId(commenterId);
        comment.setContent(dto.getContent());
        this.save(comment);

        // 评论奖励 1 分信用积分
        userService.addCredit(commenterId, 1);

        // 2.1 给帖子作者写一条评论通知（自己评论自己不通知）
        notifyComment(post, commenterId, dto.getContent());

        // 3. 更新评论数缓存（优先Redis）
        try {
            redisUtil.increment(COMMENT_COUNT_KEY_PREFIX + dto.getPostId(), 1);
            redisUtil.sAdd(COMMENT_COUNT_SYNC_KEY, dto.getPostId().toString());
            log.info("【Redis】评论数+1，帖子 {}", dto.getPostId());
        } catch (Exception e) {
            log.warn("Redis评论数更新失败，降级MySQL: {}", e.getMessage());
            // 防止 commentCount 为 null 导致空指针
            //redis挂了降级：直接改Mysql记数（读旧值+1 回）
            int currentCount = post.getCommentCount() == null ? 0 : post.getCommentCount();
            post.setCommentCount(currentCount + 1);
            postService.updateById(post);
        }

        return Result.success("评论成功");
    }

    //评论列表（分页）
    @Override
    public Result<?> getCommentList(Long postId, Integer pageNum, Integer pageSize) {
        //按帖子查，时间倒序
        Page<Comment> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Comment::getPostId, postId);
        wrapper.orderByDesc(Comment::getCreateTime);
        Page<Comment> result = this.page(page, wrapper);
        List<Comment> list = result.getRecords();
        // 批量查用户，避免逐条查库（N+1）
        if (!list.isEmpty()) {
            List<Long> userIds = list.stream().map(Comment::getUserId).collect(Collectors.toList());
            List<SysUser> users = userService.listByIds(userIds);//一次 IN 查询
            Map<Long, SysUser> userMap = users.stream().collect(Collectors.toMap(SysUser::getId, u -> u));
            for (Comment comment : list) {
                SysUser user = userMap.get(comment.getUserId());
                if (user != null) {
                    comment.setNickname(user.getNickname());
                }
            }
        }
        return Result.success(result);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> deleteCommentByAdmin(Long commentId) {
        Comment comment = getById(commentId);
        if (comment == null) {
            return Result.fail(404, "评论不存在");
        }
        removeCommentAndUpdateCount(comment);
        log.info("【管理员删除评论】commentId={}", commentId);
        return Result.success("删除成功");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> deleteMyComment(Long commentId) {
        Comment comment = getById(commentId);
        if (comment == null) {
            return Result.fail(404, "评论不存在");
        }
        if (!UserContext.getUserId().equals(comment.getUserId())) {
            return Result.fail(403, "只能删除自己的评论");
        }
        removeCommentAndUpdateCount(comment);
        log.info("【作者删除评论】commentId={}", commentId);
        return Result.success("删除成功");
    }

    /** 删除评论并维护帖子评论数 */
    private void removeCommentAndUpdateCount(Comment comment) {
        removeById(comment.getId());

        Long postId = comment.getPostId();
        // 评论数减一：优先 Redis，失败则降级 MySQL
        try {
            redisUtil.decrement(COMMENT_COUNT_KEY_PREFIX + postId, 1);
            redisUtil.sAdd(COMMENT_COUNT_SYNC_KEY, postId.toString());
        } catch (Exception e) {
            log.warn("Redis评论数更新失败，降级MySQL: {}", e.getMessage());
        }
        Post post = postService.getById(postId);
        if (post != null) {
            int currentCount = post.getCommentCount() == null ? 0 : post.getCommentCount();
            post.setCommentCount(Math.max(0, currentCount - 1));
            postService.updateById(post);
        }
    }

    /**
     * 我的评论：分页 + 回填帖子标题。
     */
    @Override
    public Result<?> getMyComments(Integer pageNum, Integer pageSize) {
        Long userId = UserContext.getUserId();
        Page<Comment> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Comment::getUserId, userId);
        wrapper.orderByDesc(Comment::getCreateTime);
        Page<Comment> result = this.page(page, wrapper);

        List<Comment> list = result.getRecords();
        if (!list.isEmpty()) {
            List<Long> postIds = list.stream().map(Comment::getPostId).distinct().collect(Collectors.toList());
            Map<Long, Post> postMap = postService.listByIds(postIds).stream()
                    .collect(Collectors.toMap(Post::getId, p -> p));
            for (Comment comment : list) {
                Post post = postMap.get(comment.getPostId());
                comment.setPostTitle(post != null ? post.getTitle() : "帖子已删除");
            }
        }
        return Result.success(result);
    }

    /**
     * 评论通知（type=2）：写失败不影响评论主流程。
     */
    private void notifyComment(Post post, Long fromUserId, String content) {
        try {
            if (post.getUserId() == null || post.getUserId().equals(fromUserId)) {
                return;
            }
            SysUser from = userService.getById(fromUserId);
            String nick = from != null && from.getNickname() != null ? from.getNickname() : "有人";
            String text = nick + " 评论了你的帖子《" + truncate(post.getTitle(), 60) + "》：" + truncate(content, 100);

            SysMessage message = new SysMessage();
            message.setUserId(post.getUserId());
            message.setFromUserId(fromUserId);
            message.setFromNickname(nick);
            message.setContent(text);
            message.setType(2);
            message.setIsRead(0);
            message.setCreateTime(LocalDateTime.now());
            messageMapper.insert(message);
        } catch (Exception e) {
            log.warn("评论通知写入失败: {}", e.getMessage());
        }
    }

    private String truncate(String text, int max) {
        if (text == null) {
            return "";
        }
        return text.length() <= max ? text : text.substring(0, max);
    }
}