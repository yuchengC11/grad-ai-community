package com.graduate.graidaicommunity.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.graduate.graidaicommunity.common.Result;
import com.graduate.graidaicommunity.mapper.CategoryMapper;
import com.graduate.graidaicommunity.mapper.TagMapper;
import com.graduate.graidaicommunity.pojo.Category;
import com.graduate.graidaicommunity.pojo.Tag;
import com.graduate.graidaicommunity.service.PostService;
import com.graduate.graidaicommunity.vo.TagCreateDTO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.Map;

/**
 * 话题标签：发帖页点选、热门话题、话题页
 */
@RestController
@RequestMapping("/tag")
public class TagController {

    @Resource
    private TagMapper tagMapper;
    @Resource
    private CategoryMapper categoryMapper;
    @Resource
    private PostService postService;

    /**
     * 预设标签列表，可按栏目过滤
     */
    @GetMapping("/list")
    public Result<?> list(@RequestParam(required = false) Long categoryId) {
        LambdaQueryWrapper<Tag> wrapper = new LambdaQueryWrapper<>();
        if (categoryId != null) {
            wrapper.eq(Tag::getCategoryId, categoryId);
        }
        wrapper.eq(Tag::getStatus, "NORMAL")
                .orderByAsc(Tag::getSort)
                .orderByAsc(Tag::getId);
        return Result.success(tagMapper.selectList(wrapper));
    }

    /**
     * 热门话题榜：实时按当前在用帖子数统计，0 使用的话题不会出现，不会凑数占位。
     */
    @GetMapping("/hot")
    public Result<?> hot() {
        return Result.success(tagMapper.selectHotTags());
    }

    /**
     * 用户自定义话题：按名称查重，已有则直接复用，没有则创建。
     * 需要登录（POST 不在匿名白名单内）。
     */
    @PostMapping("/create-or-get")
    public Result<?> createOrGet(@RequestBody TagCreateDTO dto) {
        if (dto == null || dto.getName() == null) {
            return Result.fail(400, "话题名称不能为空");
        }
        String name = dto.getName().trim();
        while (name.startsWith("#")) {
            name = name.substring(1).trim();
        }
        if (name.isEmpty()) {
            return Result.fail(400, "话题名称不能为空");
        }
        if (name.length() > 12) {
            return Result.fail(400, "话题名称最多 12 个字");
        }
        if (!name.matches("^[\\u4e00-\\u9fa5A-Za-z0-9·\\-_+]+$")) {
            return Result.fail(400, "话题名称只能包含中文、字母、数字和 · - _ +");
        }
        if (dto.getCategoryId() == null || dto.getCategoryId() <= 0) {
            return Result.fail(400, "请先选择发布栏目");
        }
        // 校验栏目真实存在且启用，避免挂载到不存在栏目的脏数据（BUG-011）
        Category category = categoryMapper.selectById(dto.getCategoryId());
        if (category == null) {
            return Result.fail(400, "所选栏目不存在");
        }
        if (category.getStatus() != null && category.getStatus() != 1) {
            return Result.fail(400, "所选栏目已停用");
        }

        // 同名话题全站唯一：命中则直接复用，避免「考研」「考研」重复建库
        LambdaQueryWrapper<Tag> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Tag::getName, name).last("LIMIT 1");
        Tag exist = tagMapper.selectOne(wrapper);

        Map<String, Object> data = new HashMap<>();
        if (exist != null) {
            if (!"NORMAL".equals(exist.getStatus())) {
                return Result.fail(400, "该话题已被停用，换一个名称试试");
            }
            data.put("tag", exist);
            data.put("created", false);
            return Result.success(data);
        }

        Tag tag = new Tag();
        tag.setName(name);
        tag.setCategoryId(dto.getCategoryId());
        tag.setUseCount(0);
        tag.setSort(999);
        tag.setStatus("NORMAL");
        tagMapper.insert(tag);

        data.put("tag", tag);
        data.put("created", true);
        return Result.success(data);
    }

    /**
     * 话题页：该标签下的帖子
     */
    @GetMapping("/{id}/posts")
    public Result<?> posts(@PathVariable Long id,
                           @RequestParam(defaultValue = "1") Integer pageNum,
                           @RequestParam(defaultValue = "10") Integer pageSize,
                           @RequestParam(defaultValue = "new") String sort) {
        return postService.getPostsByTag(id, pageNum, pageSize, sort);
    }
}
