package com.graduate.graidaicommunity.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.graduate.graidaicommunity.common.Result;
import com.graduate.graidaicommunity.mapper.CategoryMapper;
import com.graduate.graidaicommunity.pojo.Category;
import com.graduate.graidaicommunity.service.CategoryService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CategoryServiceImpl extends ServiceImpl<CategoryMapper, Category> implements CategoryService {

    @Override
    public Result<?> getCategoryList(Long parentId) {
        LambdaQueryWrapper<Category> wrapper = new LambdaQueryWrapper<>();
        // 传 parentId 时只查该层级：0 = 只要一级栏目，其他 = 该栏目下的子分类
        if (parentId != null) {
            wrapper.eq(Category::getParentId, parentId);
        }
        wrapper.orderByAsc(Category::getSortOrder);
        List<Category> list = this.list(wrapper);
        return Result.success(list);
    }
}