package com.graduate.graidaicommunity.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.graduate.graidaicommunity.common.Result;
import com.graduate.graidaicommunity.mapper.AnnouncementMapper;
import com.graduate.graidaicommunity.mapper.BannerMapper;
import com.graduate.graidaicommunity.mapper.JobPostingMapper;
import com.graduate.graidaicommunity.pojo.Announcement;
import com.graduate.graidaicommunity.pojo.Banner;
import com.graduate.graidaicommunity.pojo.JobPosting;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 社区运营内容的公开读接口：未登录也可访问（已在 JwtInterceptor 白名单中放行）。
 */
@RestController
public class ContentController {

    @Resource
    private AnnouncementMapper announcementMapper;
    @Resource
    private BannerMapper bannerMapper;
    @Resource
    private JobPostingMapper jobPostingMapper;

    /** 首页公告：只返回展示中的，按 sort 升序、时间倒序 */
    @GetMapping("/announcement/list")
    public Result<List<Announcement>> announcementList() {
        LambdaQueryWrapper<Announcement> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Announcement::getStatus, 1)
                .orderByAsc(Announcement::getSort)
                .orderByDesc(Announcement::getCreateTime);
        return Result.success(announcementMapper.selectList(wrapper));
    }

    /**
     * 轮播图：只返回启用中的。
     * 不传 categoryId（或传 0）→ 首页通用位；传栏目 id → 该栏目位。
     */
    @GetMapping("/banner/list")
    public Result<List<Banner>> bannerList(@RequestParam(required = false) Long categoryId) {
        LambdaQueryWrapper<Banner> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Banner::getStatus, 1);
        if (categoryId == null || categoryId == 0L) {
            wrapper.and(w -> w.isNull(Banner::getCategoryId).or().eq(Banner::getCategoryId, 0));
        } else {
            wrapper.eq(Banner::getCategoryId, categoryId);
        }
        wrapper.orderByAsc(Banner::getSort)
                .orderByDesc(Banner::getCreateTime);
        return Result.success(bannerMapper.selectList(wrapper));
    }

    /** 招聘信息列表（分页） */
    @GetMapping("/job/list")
    public Result<Page<JobPosting>> jobList(@RequestParam(defaultValue = "1") Integer pageNum,
                                            @RequestParam(defaultValue = "10") Integer pageSize,
                                            @RequestParam(required = false) String keyword) {
        Page<JobPosting> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<JobPosting> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(JobPosting::getStatus, 1);
        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(JobPosting::getCompany, kw)
                    .or().like(JobPosting::getPosition, kw)
                    .or().like(JobPosting::getLocation, kw));
        }
        wrapper.orderByAsc(JobPosting::getSort).orderByDesc(JobPosting::getCreateTime);
        jobPostingMapper.selectPage(page, wrapper);
        return Result.success(page);
    }

    /** 招聘详情：只返回展示中的条目，供详情页直接按 id 访问 */
    @GetMapping("/job/detail/{id}")
    public Result<JobPosting> jobDetail(@PathVariable Long id) {
        JobPosting job = jobPostingMapper.selectById(id);
        if (job == null || job.getStatus() == null || job.getStatus() != 1) {
            return Result.fail(404, "招聘信息不存在或已下线");
        }
        return Result.success(job);
    }
}
