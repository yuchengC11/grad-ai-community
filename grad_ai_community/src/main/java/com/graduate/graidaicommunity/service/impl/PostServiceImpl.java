package com.graduate.graidaicommunity.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.graduate.graidaicommunity.common.Result;
import com.graduate.graidaicommunity.common.UserContext;
import com.graduate.graidaicommunity.mapper.CategoryMapper;
import com.graduate.graidaicommunity.mapper.CommentMapper;
import com.graduate.graidaicommunity.mapper.FavoriteMapper;
import com.graduate.graidaicommunity.mapper.MessageMapper;
import com.graduate.graidaicommunity.mapper.PostImageMapper;
import com.graduate.graidaicommunity.mapper.PostLikeMapper;
import com.graduate.graidaicommunity.mapper.PostMapper;
import com.graduate.graidaicommunity.mapper.PostTagMapper;
import com.graduate.graidaicommunity.mapper.TagMapper;
import com.graduate.graidaicommunity.pojo.Category;
import com.graduate.graidaicommunity.pojo.Comment;
import com.graduate.graidaicommunity.pojo.Favorite;
import com.graduate.graidaicommunity.pojo.Post;
import com.graduate.graidaicommunity.pojo.PostImage;
import com.graduate.graidaicommunity.pojo.PostLike;
import com.graduate.graidaicommunity.pojo.PostTag;
import com.graduate.graidaicommunity.pojo.SysUser;
import com.graduate.graidaicommunity.pojo.SysMessage;
import com.graduate.graidaicommunity.pojo.Tag;
import com.graduate.graidaicommunity.service.PostService;
import com.graduate.graidaicommunity.service.UserService;
import com.graduate.graidaicommunity.util.RedisUtil;
import com.graduate.graidaicommunity.vo.PostTagVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
public class PostServiceImpl extends ServiceImpl<PostMapper, Post> implements PostService {

    @Resource
    private PostMapper postMapper;
    @Resource
    private UserService userService;
    @Resource
    private PostImageMapper postImageMapper;
    @Resource
    private PostLikeMapper postLikeMapper;
    @Resource
    private FavoriteMapper favoriteMapper;
    @Resource
    private TagMapper tagMapper;
    @Resource
    private PostTagMapper postTagMapper;
    @Resource
    private CategoryMapper categoryMapper;
    @Resource
    private CommentMapper commentMapper;
    @Resource
    private MessageMapper messageMapper;
    @Resource
    private RedisUtil redisUtil;

    private static final String POST_LIKE_KEY = "post:like:";
    private static final String POST_LIKE_SYNC_KEY = "post:like:sync";
    private static final String COMMENT_COUNT_KEY_PREFIX = "post:comment:count:";
    /** 单帖最多图片数 */
    private static final int MAX_POST_IMAGES = 5;

    // ========== 公共方法 ==========
//帖子列表
    @Override
    public Result<?> getPostList(Integer pageNum, Integer pageSize, Long parentCategoryId, Long categoryId, String sort) {
        //建分页对象
        Page<Post> page = new Page<>(pageNum, pageSize);
        Long userId = UserContext.getUserId();
        String order = "hot".equalsIgnoreCase(sort) ? "hot" : "new";

        // 前端可能传 categoryId 或 parentCategoryId，统一按“栏目 id”处理
        Long filterCategoryId = categoryId != null ? categoryId : parentCategoryId;

        IPage<Post> result;
        if (filterCategoryId != null) {
            // 栏目页：帖子属于该栏目，或带有该栏目下的话题
            result = postMapper.selectListByCategoryWithTags(page, filterCategoryId, userId, order);
        } else {
            // 首页：全部帖子
            result = postMapper.selectListWithFavorite(page, userId, order);
        }
        fillUserInfo(result);
        fillLikeCountFromRedis(result.getRecords());
        fillCommentCountFromRedis(result.getRecords());
        fillHasLiked(result.getRecords());
        fillCategoryInfo(result.getRecords());
        fillTags(result.getRecords());
        // 不再需要 fillHasFavorited，SQL 已经联表查出来了

        return Result.success(result);
    }
    //帖子详情
    @Override
    public Result<?> getPostDetail(Long id) {
        Post post = getById(id);
        if (post == null) {
            return Result.fail(404, "帖子不存在");
        }
        // 浏览数 +1
        postMapper.incrementViewCount(id);
        post.setViewCount(post.getViewCount() == null ? 1 : post.getViewCount() + 1);

        SysUser user = userService.getById(post.getUserId());
        if (user != null) {
            post.setNickname(user.getNickname());
            post.setAvatar(user.getAvatar());
            post.setAuthorRole(user.getRole());
        }
        Long likeCount = getLikeCountFromRedis(id);
        if (likeCount != null) {
            post.setLikeCount(likeCount.intValue());
        }
        Long commentCount = getCommentCountFromRedis(id);
        if (commentCount != null) {
            post.setCommentCount(commentCount.intValue());
        }
        Long currentUserId = UserContext.getUserId();

        // 未登录访问：点赞、收藏状态一律按 false 返回
        if (currentUserId == null) {
            post.setHasLiked(false);
            post.setIsFavorited(false);
        } else {
            // 点赞状态
            String key = POST_LIKE_KEY + id;
            try {
                Boolean hasLiked = redisUtil.sIsMember(key, currentUserId.toString());
                post.setHasLiked(hasLiked != null && hasLiked);
            } catch (Exception e) {
                LambdaQueryWrapper<PostLike> wrapper = new LambdaQueryWrapper<>();
                wrapper.eq(PostLike::getPostId, id);
                wrapper.eq(PostLike::getUserId, currentUserId);
                post.setHasLiked(postLikeMapper.selectOne(wrapper) != null);
            }

            try {
                post.setIsFavorited(favoriteMapper.checkFavorite(currentUserId, id) > 0);
            } catch (Exception e) {
                log.error("查询收藏状态失败: {}", e.getMessage());
                post.setIsFavorited(false);
            }
        }

        fillCategoryInfo(Collections.singletonList(post));
        fillTags(Collections.singletonList(post));

        // 图集：优先读 post_image；老帖子没有图集时回退到封面
        List<String> images = postImageMapper.selectUrlsByPostId(id);
        if (images == null || images.isEmpty()) {
            images = StringUtils.hasText(post.getCoverImage())
                    ? Collections.singletonList(post.getCoverImage())
                    : Collections.emptyList();
        }
        post.setImages(images);
        return Result.success(post);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> addPost(Post post, List<Long> tagIds) {
        Long userId = UserContext.getUserId();
        // 学生认证拦截：仅已认证用户可发帖，管理员账号豁免（用于内容管理）
        SysUser poster = userService.getById(userId);
        if (poster == null) {
            return Result.fail(401, "用户不存在，请重新登录");
        }
        if (!"ADMIN".equals(poster.getRole()) && !"VERIFIED".equals(poster.getVerifyStatus())) {
            return Result.fail(403, "请先完成学生认证后再发帖");
        }
        post.setUserId(userId);

        List<Long> finalTagIds = tagIds == null ? Collections.emptyList()
                : tagIds.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (finalTagIds.size() > 3) {
            return Result.fail(400, "最多选择 3 个话题");
        }

        // 逐个校验话题，max 3 次查询，同时保留用户点选顺序
        List<Tag> tags = new ArrayList<>();
        for (Long tagId : finalTagIds) {
            Tag tag = tagMapper.selectById(tagId);
            if (tag == null || !"NORMAL".equals(tag.getStatus())) {
                return Result.fail(400, "话题不存在或已停用");
            }
            tags.add(tag);
        }

        // 没传分类时，按第一个话题所属栏目回填
        if (post.getCategoryId() == null && !tags.isEmpty()) {
            post.setCategoryId(tags.get(0).getCategoryId().intValue());
        }
        if (post.getCategoryId() != null && categoryMapper.selectById(post.getCategoryId()) == null) {
            return Result.fail(400, "栏目不存在");
        }

        if (post.getViewCount() == null) post.setViewCount(0);
        if (post.getLikeCount() == null) post.setLikeCount(0);
        if (post.getCommentCount() == null) post.setCommentCount(0);
        // 图集第一张即封面
        List<String> images = normalizeImages(post.getImages());
        if (!images.isEmpty()) {
            post.setCoverImage(images.get(0));
        }
        post.setCreateTime(LocalDateTime.now());
        post.setUpdateTime(LocalDateTime.now());
        save(post);

        savePostImages(post.getId(), images);

        // 发帖奖励 2 分信用积分
        userService.addCredit(userId, 2);

        for (Tag tag : tags) {
            PostTag postTag = new PostTag();
            postTag.setPostId(post.getId());
            postTag.setTagId(tag.getId());
            postTag.setCreateTime(LocalDateTime.now());
            postTagMapper.insert(postTag);
            tagMapper.updateUseCount(tag.getId(), 1);
        }
        return Result.success("发布成功");
    }

    /**
     * 编辑帖子：只有作者本人可改。
     * tagIds 传 null 表示话题不变；传空集合表示清空话题。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> updatePost(Long postId, Post post, List<Long> tagIds) {
        Post existing = getById(postId);
        if (existing == null) {
            return Result.fail(404, "帖子不存在");
        }
        Long userId = UserContext.getUserId();
        if (!existing.getUserId().equals(userId)) {
            return Result.fail(403, "无权修改他人帖子");
        }

        // 校验新话题（传了才校验）
        List<Tag> newTags = null;
        if (tagIds != null) {
            List<Long> finalTagIds = tagIds.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
            if (finalTagIds.size() > 3) {
                return Result.fail(400, "最多选择 3 个话题");
            }
            newTags = new ArrayList<>();
            for (Long tagId : finalTagIds) {
                Tag tag = tagMapper.selectById(tagId);
                if (tag == null || !"NORMAL".equals(tag.getStatus())) {
                    return Result.fail(400, "话题不存在或已停用");
                }
                newTags.add(tag);
            }
        }

        // 栏目：未指定时按第一个话题回填，再退回原栏目
        Integer categoryId = post.getCategoryId();
        if (categoryId == null && newTags != null && !newTags.isEmpty()) {
            categoryId = newTags.get(0).getCategoryId().intValue();
        }
        if (categoryId == null) {
            categoryId = existing.getCategoryId();
        }
        if (categoryId != null && categoryMapper.selectById(categoryId) == null) {
            return Result.fail(400, "栏目不存在");
        }

        existing.setTitle(post.getTitle());
        existing.setContent(post.getContent());
        existing.setCategoryId(categoryId);
        // 封面：不传（null）保持原封面；传空字符串表示清空
        if (post.getCoverImage() != null) {
            existing.setCoverImage(post.getCoverImage());
        }
        existing.setUpdateTime(LocalDateTime.now());
        // 图集：不传（null）保持不变；传空数组表示清空。第一张自动作为封面
        List<String> images = post.getImages() == null ? null : normalizeImages(post.getImages());
        if (images != null) {
            existing.setCoverImage(images.isEmpty() ? "" : images.get(0));
        }
        updateById(existing);

        // 重建图集
        if (images != null) {
            replacePostImages(postId, images);
        }

        // 重建话题关联，同步标签使用次数
        if (newTags != null) {
            List<PostTag> oldPostTags = postTagMapper.selectList(
                    new LambdaQueryWrapper<PostTag>().eq(PostTag::getPostId, postId));
            for (PostTag old : oldPostTags) {
                tagMapper.updateUseCount(old.getTagId(), -1);
            }
            postTagMapper.delete(new LambdaQueryWrapper<PostTag>().eq(PostTag::getPostId, postId));
            for (Tag tag : newTags) {
                PostTag postTag = new PostTag();
                postTag.setPostId(postId);
                postTag.setTagId(tag.getId());
                postTag.setCreateTime(LocalDateTime.now());
                postTagMapper.insert(postTag);
                tagMapper.updateUseCount(tag.getId(), 1);
            }
        }
        return Result.success("修改成功");
    }

    @Override
    public Result<?> toggleLike(Long postId) {
        Post post = getById(postId);//校验帖子存不存在
        if (post == null) {
            return Result.fail(400, "帖子不存在");
        }

        Long userId = UserContext.getUserId();//当前登录用户
        String postLikeKey = POST_LIKE_KEY + postId;//post:like:{postId}

        try {
            Long result = redisUtil.toggleSetAtomic(postLikeKey, userId.toString());//Lua原子切换
            if (result != null) {
                redisUtil.sAdd(POST_LIKE_SYNC_KEY, postId.toString());//打脏标记
                syncLikeToDatabase(postId, userId, result == 1);//立即落库，保证“我的点赞”实时可见
                if (result == 1) {
                    notifyLike(post, userId);// 给作者写一条点赞通知
                }
                // 点赞数立即回写 MySQL，保证“最热”排序不用等 5 分钟定时任务
                try {
                    Long likeCount = redisUtil.sCard(postLikeKey);
                    if (likeCount != null) {
                        postMapper.updateLikeCount(postId, likeCount);
                    }
                } catch (Exception e) {
                    log.warn("点赞数回写失败，等待定时任务补偿: {}", e.getMessage());
                }
                // 同时更新内存计数，避免立即查Redis
                if (result == 1) {
                    log.info("【Redis】点赞成功，用户 {} 帖子 {}", userId, postId);
                } else {
                    log.info("【Redis】取消点赞，用户 {} 帖子 {}", userId, postId);
                }
                return Result.success(result == 1 ? "点赞成功" : "取消点赞");
            }
            throw new RuntimeException("Lua执行失败");
        } catch (Exception e) {
            log.warn("Redis Lua失败，直接降级MySQL: {}", e.getMessage());
            return toggleLikeByMySQL(postId, userId);//降级直接写MYSQL
        }
    }

    /**
     * 点赞结果立即同步到 post_like 表。
     * Redis 仍是计数与状态的来源，这里只是补一份明细，
     * 避免“我的点赞”要等 LikeSyncTask 每 5 分钟跑一次才可见。
     */
    private void syncLikeToDatabase(Long postId, Long userId, boolean liked) {
        try {
            if (liked) {
                PostLike like = new PostLike();
                like.setPostId(postId);
                like.setUserId(userId);
                like.setCreateTime(LocalDateTime.now());
                postLikeMapper.insert(like);
            } else {
                LambdaQueryWrapper<PostLike> wrapper = new LambdaQueryWrapper<>();
                wrapper.eq(PostLike::getPostId, postId).eq(PostLike::getUserId, userId);
                postLikeMapper.delete(wrapper);
            }
        } catch (DuplicateKeyException e) {
            log.debug("点赞记录已存在，忽略: user={}, post={}", userId, postId);
        } catch (Exception e) {
            log.warn("点赞落库失败，交由定时任务补偿: user={}, post={}, err={}", userId, postId, e.getMessage());
        }
    }

    /**
     * 点赞通知（type=1）：同一人对同一帖只保留一条，避免反复点赞刷通知。
     * 通知写失败不影响点赞主流程。
     */
    private void notifyLike(Post post, Long fromUserId) {
        try {
            if (post == null || post.getUserId() == null || post.getUserId().equals(fromUserId)) {
                return;
            }
            SysUser from = userService.getById(fromUserId);
            String nick = from != null && from.getNickname() != null ? from.getNickname() : "有人";
            String content = nick + " 赞了你的帖子《" + truncate(post.getTitle(), 60) + "》";

            LambdaQueryWrapper<SysMessage> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(SysMessage::getUserId, post.getUserId())
                    .eq(SysMessage::getFromUserId, fromUserId)
                    .eq(SysMessage::getType, 1)
                    .eq(SysMessage::getContent, content);
            if (messageMapper.selectCount(wrapper) > 0) {
                return;
            }

            SysMessage message = new SysMessage();
            message.setUserId(post.getUserId());
            message.setFromUserId(fromUserId);
            message.setFromNickname(nick);
            message.setContent(content);
            message.setType(1);
            message.setIsRead(0);
            message.setCreateTime(LocalDateTime.now());
            messageMapper.insert(message);
        } catch (Exception e) {
            log.warn("点赞通知写入失败: {}", e.getMessage());
        }
    }

    private String truncate(String text, int max) {
        if (text == null) {
            return "";
        }
        return text.length() <= max ? text : text.substring(0, max);
    }

    @Override
    public Result<?> getLikeStatus(Long postId) {
        Long userId = UserContext.getUserId();
        String key = POST_LIKE_KEY + postId;
        try {
            Boolean hasLiked = redisUtil.sIsMember(key, userId.toString());
            return Result.success(hasLiked != null && hasLiked);
        } catch (Exception e) {
            LambdaQueryWrapper<PostLike> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(PostLike::getPostId, postId);
            wrapper.eq(PostLike::getUserId, userId);
            PostLike likeRecord = postLikeMapper.selectOne(wrapper);
            return Result.success(likeRecord != null);
        }
    }

    @Override
    public Result<?> getMyLikedPosts(Integer pageNum, Integer pageSize) {
        Long userId = UserContext.getUserId();

        Page<PostLike> likePage = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<PostLike> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PostLike::getUserId, userId);
        wrapper.orderByDesc(PostLike::getCreateTime);
        Page<PostLike> likeResult = postLikeMapper.selectPage(likePage, wrapper);

        List<Long> postIds = likeResult.getRecords().stream()
                .map(PostLike::getPostId)
                .collect(Collectors.toList());

        Page<Post> resultPage = new Page<>(pageNum, pageSize, likeResult.getTotal());
        if (!postIds.isEmpty()) {
            LambdaQueryWrapper<Post> postWrapper = new LambdaQueryWrapper<>();
            postWrapper.in(Post::getId, postIds);
            postWrapper.orderByDesc(Post::getCreateTime);
            List<Post> posts = postMapper.selectList(postWrapper);
            resultPage.setRecords(posts);
            fillUserInfo(resultPage);
            fillLikeCountFromRedis(posts);
            fillCommentCountFromRedis(posts);
            fillHasLiked(posts);
            fillHasFavorited(posts);
            fillCategoryInfo(posts);
            fillTags(posts);
        }
        return Result.success(resultPage);
    }

    @Override
    public Result<?> searchPosts(String keyword, Integer pageNum, Integer pageSize) {
        if (!StringUtils.hasText(keyword)) {
            return Result.fail(400, "搜索关键词不能为空");
        }
        // 话题搜索允许用户直接输入 #考研，去掉 # 后再匹配话题名
        String kw = keyword.trim();
        if (kw.startsWith("#")) {
            kw = kw.substring(1);
        }
        if (!StringUtils.hasText(kw)) {
            return Result.fail(400, "搜索关键词不能为空");
        }

        Page<Post> page = new Page<>(pageNum, pageSize);
        IPage<Post> result = postMapper.searchWithTags(page, kw, UserContext.getUserId());
        fillUserInfo(result);
        fillLikeCountFromRedis(result.getRecords());
        fillCommentCountFromRedis(result.getRecords());
        fillHasLiked(result.getRecords());
        fillCategoryInfo(result.getRecords());
        fillTags(result.getRecords());
        return Result.success(result);
    }

    @Override
    public Result<?> getPostsByTag(Long tagId, Integer pageNum, Integer pageSize, String sort) {
        Tag tag = tagMapper.selectById(tagId);
        if (tag == null || !"NORMAL".equals(tag.getStatus())) {
            return Result.fail(404, "话题不存在");
        }
        Page<Post> page = new Page<>(pageNum, pageSize);
        String order = "hot".equalsIgnoreCase(sort) ? "hot" : "new";
        IPage<Post> result = postMapper.selectListByTagWithFavorite(page, tagId, UserContext.getUserId(), order);
        fillUserInfo(result);
        fillLikeCountFromRedis(result.getRecords());
        fillCommentCountFromRedis(result.getRecords());
        fillHasLiked(result.getRecords());
        fillCategoryInfo(result.getRecords());
        fillTags(result.getRecords());
        return Result.success(result);
    }

    @Override
    public Result<?> getPostsByUser(Long userId, Integer pageNum, Integer pageSize) {
        Page<Post> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<Post> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Post::getUserId, userId);
        wrapper.orderByDesc(Post::getCreateTime);
        Page<Post> result = postMapper.selectPage(page, wrapper);
        fillUserInfo(result);
        fillLikeCountFromRedis(result.getRecords());
        fillCommentCountFromRedis(result.getRecords());
        fillHasLiked(result.getRecords());
        fillHasFavorited(result.getRecords());
        fillCategoryInfo(result.getRecords());
        fillTags(result.getRecords());
        return Result.success(result);
    }

    @Override
    public Result<?> getMyPosts(Integer pageNum, Integer pageSize) {
        Long userId = UserContext.getUserId();
        Page<Post> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<Post> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Post::getUserId, userId);
        wrapper.orderByDesc(Post::getCreateTime);
        Page<Post> result = postMapper.selectPage(page, wrapper);
        fillUserInfo(result);
        fillLikeCountFromRedis(result.getRecords());
        fillCommentCountFromRedis(result.getRecords());
        fillHasFavorited(result.getRecords());
        fillCategoryInfo(result.getRecords());
        fillTags(result.getRecords());
        return Result.success(result);
    }


    private void fillUserInfo(IPage<Post> page) {
        List<Post> records = page.getRecords();
        if (records != null && !records.isEmpty()) {
            //避免N+1
            List<Long> userIds = records.stream().map(Post::getUserId).collect(Collectors.toList());//先收集
            List<SysUser> users = userService.listByIds(userIds);//一次IN全查询
            Map<Long, SysUser> userMap = users.stream().collect(Collectors.toMap(SysUser::getId, u -> u));//做成id用户的字典
            for (Post post : records) {
                SysUser user = userMap.get(post.getUserId());
                if (user != null) {
                    post.setNickname(user.getNickname());
                    post.setAvatar(user.getAvatar());
                    post.setAuthorRole(user.getRole());
                }
            }
        }
    }
    /** 回填栏目名（分类表数据很少，一次全查即可） */
    private void fillCategoryInfo(List<Post> posts) {
        if (posts == null || posts.isEmpty()) return;
        Map<Integer, String> nameMap = categoryMapper.selectList(null).stream()
                .collect(Collectors.toMap(Category::getId, Category::getName, (a, b) -> a));
        for (Post post : posts) {
            if (post.getCategoryId() != null) {
                post.setCategoryName(nameMap.get(post.getCategoryId()));
            }
        }
    }

    /** 批量回填话题标签，一次 IN 查询，避免 N+1 */
    private void fillTags(List<Post> posts) {
        if (posts == null || posts.isEmpty()) return;
        List<Long> postIds = posts.stream().map(Post::getId).collect(Collectors.toList());
        List<PostTagVO> rows = tagMapper.selectTagsByPostIds(postIds);
        Map<Long, List<Tag>> tagMap = new HashMap<>();
        for (PostTagVO row : rows) {
            Tag tag = new Tag();
            tag.setId(row.getTagId());
            tag.setName(row.getTagName());
            tag.setCategoryId(row.getCategoryId());
            tagMap.computeIfAbsent(row.getPostId(), k -> new ArrayList<>()).add(tag);
        }
        for (Post post : posts) {
            post.setTags(tagMap.getOrDefault(post.getId(), Collections.emptyList()));
        }
    }

    private void fillLikeCountFromRedis(List<Post> posts) {
        if (posts == null || posts.isEmpty()) return;
        for (Post post : posts) {
            Long count = getLikeCountFromRedis(post.getId());
            if (count != null) {
                post.setLikeCount(count.intValue());
            }
        }
    }

    private void fillCommentCountFromRedis(List<Post> posts) {
        if (posts == null || posts.isEmpty()) return;
        for (Post post : posts) {
            Long count = getCommentCountFromRedis(post.getId());
            if (count != null) {
                post.setCommentCount(count.intValue());
            }
        }
    }

    private void fillHasLiked(List<Post> posts) {
        if (posts == null || posts.isEmpty()) return;
        Long currentUserId = UserContext.getUserId();
        if (currentUserId == null) {
            for (Post post : posts) {
                post.setHasLiked(false);
            }
            return;
        }
        for (Post post : posts) {
            String key = POST_LIKE_KEY + post.getId();
            try {
                Boolean hasLiked = redisUtil.sIsMember(key, currentUserId.toString());
                post.setHasLiked(hasLiked != null && hasLiked);
            } catch (Exception e) {
                LambdaQueryWrapper<PostLike> wrapper = new LambdaQueryWrapper<>();
                wrapper.eq(PostLike::getPostId, post.getId());
                wrapper.eq(PostLike::getUserId, currentUserId);
                post.setHasLiked(postLikeMapper.selectOne(wrapper) != null);
            }
        }
    }

    private void fillHasFavorited(List<Post> posts) {
        if (posts == null || posts.isEmpty()) return;
        Long currentUserId = UserContext.getUserId();
        if (currentUserId == null) {
            for (Post post : posts) {
                post.setIsFavorited(false);
            }
            return;
        }

        List<Long> postIds = posts.stream().map(Post::getId).collect(Collectors.toList());
        try {
            List<Long> favoritedIds = favoriteMapper.selectFavoritedPostIds(currentUserId, postIds);
            Set<Long> favoritedSet = new HashSet<>(favoritedIds);
            for (Post post : posts) {
                post.setIsFavorited(favoritedSet.contains(post.getId()));
            }
        } catch (Exception e) {
            log.error("批量查询收藏状态失败: {}", e.getMessage());
            for (Post post : posts) {
                post.setIsFavorited(false);
            }
        }
    }

    //点赞数
    private Long getLikeCountFromRedis(Long postId) {
        String postLikeKey = POST_LIKE_KEY + postId;
        try {
            Long count = redisUtil.sCard(postLikeKey);//直接去集合大小
            if (count != null) {
                return count;
            }
            Long dbCount = postMapper.selectLikeCount(postId);//redis无值降级查库
            return dbCount != null ? dbCount : 0L;
        } catch (Exception e) {
            log.error("Redis读取失败，降级MySQL: {}", e.getMessage());
            Long dbCount = postMapper.selectLikeCount(postId);
            return dbCount != null ? dbCount : 0L;
        }
    }

    private Long getCommentCountFromRedis(Long postId) {
        String key = COMMENT_COUNT_KEY_PREFIX + postId;
        try {
            String countStr = redisUtil.get(key);
            if (countStr != null) {
                return Long.valueOf(countStr);
            }
            Post post = getById(postId);
            if (post != null && post.getCommentCount() != null) {
                redisUtil.set(key, String.valueOf(post.getCommentCount()));
                return post.getCommentCount().longValue();
            }
            return 0L;
        } catch (Exception e) {
            log.error("Redis读取评论数失败，降级MySQL: {}", e.getMessage());
            Post post = getById(postId);
            return post != null ? post.getCommentCount().longValue() : 0L;
        }
    }

    private Result<?> toggleLikeByRedisSAdd(Long postId, Long userId, String postLikeKey) {
        try {
            Long added = redisUtil.sAdd(postLikeKey, userId.toString());
            if (added != null && added > 0) {
                redisUtil.sAdd(POST_LIKE_SYNC_KEY, postId.toString());
                log.info("【Redis】点赞成功，用户 {} 帖子 {}", userId, postId);
                return Result.success("点赞成功");
            } else {
                redisUtil.sRem(postLikeKey, userId.toString());
                redisUtil.sAdd(POST_LIKE_SYNC_KEY, postId.toString());
                log.info("【Redis】取消点赞，用户 {} 帖子 {}", userId, postId);
                return Result.success("取消点赞");
            }
        } catch (Exception ex) {
            log.error("Redis完全失败，降级MySQL: {}", ex.getMessage());
            return toggleLikeByMySQL(postId, userId);
        }
    }

    private Result<?> toggleLikeByMySQL(Long postId, Long userId) {
        LambdaQueryWrapper<PostLike> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PostLike::getPostId, postId).eq(PostLike::getUserId, userId);
        PostLike likeRecord = postLikeMapper.selectOne(wrapper);

        if (likeRecord != null) {
            // 取消点赞
            postLikeMapper.deleteById(likeRecord.getId());
            // 同步更新计数
            Long dbCount = postMapper.selectLikeCount(postId);
            postMapper.updateLikeCount(postId, dbCount != null ? Math.max(0, dbCount - 1) : 0);
            log.info("【MySQL】取消点赞，用户 {} 帖子 {}", userId, postId);
            return Result.success("取消点赞");
        } else {
            try {
                PostLike newLike = new PostLike();
                newLike.setPostId(postId);
                newLike.setUserId(userId);
                postLikeMapper.insert(newLike);
                // 同步更新计数
                Long dbCount = postMapper.selectLikeCount(postId);
                postMapper.updateLikeCount(postId, dbCount != null ? dbCount + 1 : 1);
                notifyLike(getById(postId), userId);
                log.info("【MySQL】点赞成功，用户 {} 帖子 {}", userId, postId);
                return Result.success("点赞成功");
            } catch (DuplicateKeyException e) {
                log.warn("重复点赞（数据库唯一索引拦截），用户 {} 帖子 {}", userId, postId);
                return Result.success("点赞成功");
            }
        }
    }
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> deletePost(Long postId) {
        Post post = getById(postId);
        if (post == null) {
            return Result.fail(404, "帖子不存在");
        }

        Long currentUserId = UserContext.getUserId();
        // 权限校验：只能删自己的帖子
        if (!post.getUserId().equals(currentUserId)) {
            return Result.fail(403, "无权删除他人帖子");
        }

        doDeletePost(post);
        log.info("【删除帖子】成功，用户 {} 删除了帖子 {}", currentUserId, postId);
        return Result.success("删除成功");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> deletePostAsAdmin(Long postId) {
        Post post = getById(postId);
        if (post == null) {
            return Result.fail(404, "帖子不存在");
        }
        doDeletePost(post);
        log.info("【管理员删除帖子】postId={}", postId);
        return Result.success("删除成功");
    }

    /**
     * 删除帖子及其关联数据
     */
    private void doDeletePost(Post post) {
        Long postId = post.getId();

        // 1. 先清理该帖子的评论，避免外键约束阻止删帖
        commentMapper.delete(new LambdaQueryWrapper<Comment>().eq(Comment::getPostId, postId));

        // 2. 删帖子本身
        removeById(postId);

        // 3. 清理 Redis 缓存
        redisUtil.delete(POST_LIKE_KEY + postId);
        redisUtil.delete(COMMENT_COUNT_KEY_PREFIX + postId);

        // 4. 清理该帖子的收藏记录
        LambdaQueryWrapper<Favorite> favWrapper = new LambdaQueryWrapper<>();
        favWrapper.eq(Favorite::getPostId, postId);
        favoriteMapper.delete(favWrapper);

        // 5. 清理点赞记录
        LambdaQueryWrapper<PostLike> likeWrapper = new LambdaQueryWrapper<>();
        likeWrapper.eq(PostLike::getPostId, postId);
        postLikeMapper.delete(likeWrapper);

        // 6. 清理话题关联，并回退标签使用次数
        List<PostTag> postTags = postTagMapper.selectList(
                new LambdaQueryWrapper<PostTag>().eq(PostTag::getPostId, postId));
        for (PostTag postTag : postTags) {
            tagMapper.updateUseCount(postTag.getTagId(), -1);
        }
        postTagMapper.delete(new LambdaQueryWrapper<PostTag>().eq(PostTag::getPostId, postId));

        // 7. 清理图集
        postImageMapper.deleteByPostId(postId);
    }

    /** 清洗图集：去空、去重、限 5 张 */
    private List<String> normalizeImages(List<String> images) {
        if (images == null) {
            return Collections.emptyList();
        }
        return images.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(url -> !url.isEmpty())
                .distinct()
                .limit(MAX_POST_IMAGES)
                .collect(Collectors.toList());
    }

    private void savePostImages(Long postId, List<String> images) {
        List<String> urls = normalizeImages(images);
        for (int i = 0; i < urls.size(); i++) {
            PostImage image = new PostImage();
            image.setPostId(postId);
            image.setUrl(urls.get(i));
            image.setSort(i);
            image.setCreateTime(LocalDateTime.now());
            postImageMapper.insert(image);
        }
    }

    private void replacePostImages(Long postId, List<String> images) {
        postImageMapper.deleteByPostId(postId);
        savePostImages(postId, images);
    }
}