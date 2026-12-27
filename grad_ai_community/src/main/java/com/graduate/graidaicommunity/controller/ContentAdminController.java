package com.graduate.graidaicommunity.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.graduate.graidaicommunity.common.Result;
import com.graduate.graidaicommunity.mapper.AnnouncementMapper;
import com.graduate.graidaicommunity.mapper.BannerMapper;
import com.graduate.graidaicommunity.mapper.JobPostingMapper;
import com.graduate.graidaicommunity.mapper.MessageMapper;
import com.graduate.graidaicommunity.mapper.ReportMapper;
import com.graduate.graidaicommunity.mapper.SysUserMapper;
import com.graduate.graidaicommunity.pojo.Announcement;
import com.graduate.graidaicommunity.pojo.Banner;
import com.graduate.graidaicommunity.pojo.Comment;
import com.graduate.graidaicommunity.pojo.JobPosting;
import com.graduate.graidaicommunity.pojo.Post;
import com.graduate.graidaicommunity.pojo.Report;
import com.graduate.graidaicommunity.pojo.SysMessage;
import com.graduate.graidaicommunity.pojo.SysUser;
import com.graduate.graidaicommunity.service.CommentService;
import com.graduate.graidaicommunity.service.PostService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 运营内容管理（公告 / 轮播 / 招聘 / 举报），仅 ADMIN 可访问。
 * 权限由 JwtInterceptor 对 /admin 前缀统一校验。
 */
@Slf4j
@RestController
@RequestMapping("/admin")
public class ContentAdminController {

    @Resource
    private AnnouncementMapper announcementMapper;
    @Resource
    private BannerMapper bannerMapper;
    @Resource
    private JobPostingMapper jobPostingMapper;
    @Resource
    private ReportMapper reportMapper;

    @Resource
    private MessageMapper messageMapper;
    @Resource
    private SysUserMapper sysUserMapper;
    @Resource
    private PostService postService;
    @Resource
    private CommentService commentService;

    // ==================== 公告 ====================

    @GetMapping("/announcement/list")
    public Result<Map<String, Object>> announcementList(@RequestParam(defaultValue = "1") Integer pageNum,
                                                        @RequestParam(defaultValue = "10") Integer pageSize,
                                                        @RequestParam(required = false) String keyword) {
        Page<Announcement> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<Announcement> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            wrapper.like(Announcement::getTitle, keyword.trim());
        }
        wrapper.orderByAsc(Announcement::getSort).orderByDesc(Announcement::getCreateTime);
        announcementMapper.selectPage(page, wrapper);
        return Result.success(pageData(page.getRecords(), page.getTotal()));
    }

    @PostMapping("/announcement")
    public Result<?> addAnnouncement(@RequestBody Announcement body) {
        String title = trim(body.getTitle());
        String content = trim(body.getContent());
        if (title.isEmpty() || content.isEmpty()) {
            return Result.fail(400, "公告标题和内容不能为空");
        }
        if (title.length() > 120 || content.length() > 1000) {
            return Result.fail(400, "公告标题或内容超出长度限制");
        }
        Announcement entity = new Announcement();
        entity.setTitle(title);
        entity.setContent(content);
        entity.setStatus(body.getStatus() == null ? 1 : body.getStatus());
        entity.setSort(body.getSort() == null ? 0 : body.getSort());
        announcementMapper.insert(entity);
        return Result.success("公告已发布");
    }

    @PutMapping("/announcement/{id}")
    public Result<?> updateAnnouncement(@PathVariable Long id, @RequestBody Announcement body) {
        if (announcementMapper.selectById(id) == null) {
            return Result.fail(404, "公告不存在");
        }
        if (body.getTitle() != null && trim(body.getTitle()).isEmpty()) {
            return Result.fail(400, "公告标题不能为空");
        }
        if (body.getContent() != null && trim(body.getContent()).isEmpty()) {
            return Result.fail(400, "公告内容不能为空");
        }
        // 与新增接口保持一致的长度校验（BUG-008）
        String title = body.getTitle() == null ? null : trim(body.getTitle());
        String content = body.getContent() == null ? null : trim(body.getContent());
        if ((title != null && title.length() > 120) || (content != null && content.length() > 1000)) {
            return Result.fail(400, "公告标题或内容超出长度限制");
        }
        body.setId(id);
        body.setTitle(title);
        body.setContent(content);
        body.setUpdateTime(LocalDateTime.now());
        announcementMapper.updateById(body);
        return Result.success("公告已更新");
    }

    @DeleteMapping("/announcement/{id}")
    public Result<?> deleteAnnouncement(@PathVariable Long id) {
        if (announcementMapper.deleteById(id) == 0) {
            return Result.fail(404, "公告不存在");
        }
        return Result.success("公告已删除");
    }

    // ==================== 轮播图 ====================

    @GetMapping("/banner/list")
    public Result<List<Banner>> bannerList() {
        LambdaQueryWrapper<Banner> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByAsc(Banner::getSort).orderByDesc(Banner::getCreateTime);
        return Result.success(bannerMapper.selectList(wrapper));
    }

    @PostMapping("/banner")
    public Result<?> addBanner(@RequestBody Banner body) {
        String imageUrl = trim(body.getImageUrl());
        if (imageUrl.isEmpty()) {
            return Result.fail(400, "请先上传轮播图片");
        }
        Banner entity = new Banner();
        entity.setTitle(trim(body.getTitle()));
        entity.setImageUrl(imageUrl);
        entity.setLinkUrl(trim(body.getLinkUrl()));
        entity.setCategoryId(body.getCategoryId() == null ? 0L : body.getCategoryId());
        entity.setSort(body.getSort() == null ? 0 : body.getSort());
        entity.setStatus(body.getStatus() == null ? 1 : body.getStatus());
        bannerMapper.insert(entity);
        return Result.success("轮播图已添加");
    }

    @PutMapping("/banner/{id}")
    public Result<?> updateBanner(@PathVariable Long id, @RequestBody Banner body) {
        if (bannerMapper.selectById(id) == null) {
            return Result.fail(404, "轮播图不存在");
        }
        if (body.getImageUrl() != null && trim(body.getImageUrl()).isEmpty()) {
            return Result.fail(400, "轮播图片不能为空");
        }
        body.setId(id);
        body.setTitle(body.getTitle() == null ? null : trim(body.getTitle()));
        body.setLinkUrl(body.getLinkUrl() == null ? null : trim(body.getLinkUrl()));
        body.setUpdateTime(LocalDateTime.now());
        bannerMapper.updateById(body);
        return Result.success("轮播图已更新");
    }

    @DeleteMapping("/banner/{id}")
    public Result<?> deleteBanner(@PathVariable Long id) {
        if (bannerMapper.deleteById(id) == 0) {
            return Result.fail(404, "轮播图不存在");
        }
        return Result.success("轮播图已删除");
    }

    // ==================== 招聘信息 ====================

    @GetMapping("/job/list")
    public Result<Map<String, Object>> jobList(@RequestParam(defaultValue = "1") Integer pageNum,
                                               @RequestParam(defaultValue = "10") Integer pageSize,
                                               @RequestParam(required = false) String keyword) {
        Page<JobPosting> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<JobPosting> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(JobPosting::getCompany, kw)
                    .or().like(JobPosting::getPosition, kw)
                    .or().like(JobPosting::getLocation, kw));
        }
        wrapper.orderByAsc(JobPosting::getSort).orderByDesc(JobPosting::getCreateTime);
        jobPostingMapper.selectPage(page, wrapper);
        return Result.success(pageData(page.getRecords(), page.getTotal()));
    }

    @PostMapping("/job")
    public Result<?> addJob(@RequestBody JobPosting body) {
        String company = trim(body.getCompany());
        String position = trim(body.getPosition());
        if (company.isEmpty() || position.isEmpty()) {
            return Result.fail(400, "公司名称和岗位名称不能为空");
        }
        JobPosting entity = new JobPosting();
        entity.setCompany(company);
        entity.setPosition(position);
        entity.setSalary(trim(body.getSalary()));
        entity.setLocation(trim(body.getLocation()));
        entity.setDescription(trim(body.getDescription()));
        entity.setSourceUrl(trim(body.getSourceUrl()));
        entity.setSort(body.getSort() == null ? 0 : body.getSort());
        entity.setStatus(body.getStatus() == null ? 1 : body.getStatus());
        jobPostingMapper.insert(entity);
        return Result.success("招聘信息已发布");
    }

    @PutMapping("/job/{id}")
    public Result<?> updateJob(@PathVariable Long id, @RequestBody JobPosting body) {
        if (jobPostingMapper.selectById(id) == null) {
            return Result.fail(404, "招聘信息不存在");
        }
        if (body.getCompany() != null && trim(body.getCompany()).isEmpty()) {
            return Result.fail(400, "公司名称不能为空");
        }
        if (body.getPosition() != null && trim(body.getPosition()).isEmpty()) {
            return Result.fail(400, "岗位名称不能为空");
        }
        body.setId(id);
        body.setCompany(body.getCompany() == null ? null : trim(body.getCompany()));
        body.setPosition(body.getPosition() == null ? null : trim(body.getPosition()));
        body.setSalary(body.getSalary() == null ? null : trim(body.getSalary()));
        body.setLocation(body.getLocation() == null ? null : trim(body.getLocation()));
        body.setSourceUrl(body.getSourceUrl() == null ? null : trim(body.getSourceUrl()));
        body.setUpdateTime(LocalDateTime.now());
        jobPostingMapper.updateById(body);
        return Result.success("招聘信息已更新");
    }

    @DeleteMapping("/job/{id}")
    public Result<?> deleteJob(@PathVariable Long id) {
        if (jobPostingMapper.deleteById(id) == 0) {
            return Result.fail(404, "招聘信息不存在");
        }
        return Result.success("招聘信息已删除");
    }

    // ==================== 举报 ====================

    @GetMapping("/report/list")
    public Result<Map<String, Object>> reportList(@RequestParam(defaultValue = "1") Integer pageNum,
                                                  @RequestParam(defaultValue = "10") Integer pageSize,
                                                  @RequestParam(required = false) String status) {
        Page<Report> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<Report> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.trim().isEmpty()) {
            wrapper.eq(Report::getStatus, status.trim().toUpperCase());
        }
        wrapper.orderByDesc(Report::getCreateTime);
        reportMapper.selectPage(page, wrapper);
        List<Report> records = page.getRecords();

        Map<Long, String> nicknames = nicknameMap(records.stream()
                .flatMap(r -> java.util.stream.Stream.of(r.getReporterId(), r.getTargetUserId()))
                .collect(Collectors.toList()));

        List<Map<String, Object>> items = new ArrayList<>();
        for (Report report : records) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", report.getId());
            item.put("reporterId", report.getReporterId());
            item.put("reporterNickname", nicknames.getOrDefault(report.getReporterId(), "未知用户"));
            item.put("targetType", report.getTargetType());
            item.put("targetId", report.getTargetId());
            item.put("targetUserId", report.getTargetUserId());
            item.put("targetUserNickname", nicknames.getOrDefault(report.getTargetUserId(), "未知用户"));
            item.put("targetSummary", targetSummary(report));
            item.put("reason", report.getReason());
            item.put("detail", report.getDetail());
            item.put("status", report.getStatus());
            item.put("handleRemark", report.getHandleRemark());
            item.put("handleTime", report.getHandleTime());
            item.put("createTime", report.getCreateTime());
            items.add(item);
        }
        return Result.success(pageData(items, page.getTotal()));
    }

    /**
     * 处理举报：status = RESOLVED（属实）/ DISMISSED（驳回）；
     * RESOLVED 时可选择 deleteTarget=true 同步删除违规内容。
     */
    @PutMapping("/report/{id}/handle")
    public Result<?> handleReport(@PathVariable Long id,
                                  @RequestParam String status,
                                  @RequestParam(defaultValue = "false") boolean deleteTarget,
                                  @RequestParam(required = false) String remark) {
        String normalized = status == null ? "" : status.trim().toUpperCase();
        if (!"RESOLVED".equals(normalized) && !"DISMISSED".equals(normalized)) {
            return Result.fail(400, "非法的处理状态");
        }
        Report report = reportMapper.selectById(id);
        if (report == null) {
            return Result.fail(404, "举报记录不存在");
        }
        if (!"PENDING".equals(report.getStatus())) {
            return Result.fail(400, "该举报已处理，请勿重复操作");
        }

        if (deleteTarget) {
            if ("USER".equals(report.getTargetType())) {
                return Result.fail(400, "举报对象为用户，请在用户管理中处理");
            }
            if ("POST".equals(report.getTargetType())) {
                Result<?> del = postService.deletePostAsAdmin(report.getTargetId());
                if (del.getCode() != null && del.getCode() != 200) {
                    return del;
                }
            } else {
                Result<?> del = commentService.deleteCommentByAdmin(report.getTargetId());
                if (del.getCode() != null && del.getCode() != 200) {
                    return del;
                }
            }
        }

        Report update = new Report();
        update.setId(id);
        update.setStatus(normalized);
        update.setHandleRemark(remark == null ? null : trim(remark));
        update.setHandleTime(LocalDateTime.now());
        reportMapper.updateById(update);

        // 举报结果以系统消息通知举报人
        String resultText = "RESOLVED".equals(normalized) ? "成立" : "不成立";
        String noticeContent = "你提交的举报已处理，处理结果为：" + resultText
                + (deleteTarget ? "，违规内容已删除" : "")
                + (remark == null || trim(remark).isEmpty() ? "" : "。处理说明：" + trim(remark));
        SysMessage notice = new SysMessage();
        notice.setUserId(report.getReporterId());
        notice.setFromNickname("系统通知");
        notice.setContent(noticeContent);
        notice.setType(1);
        notice.setIsRead(0);
        notice.setCreateTime(LocalDateTime.now());
        messageMapper.insert(notice);

        // 举报成立时扣减被举报内容作者的信用积分
        if ("RESOLVED".equals(normalized)
                && report.getTargetUserId() != null
                && !report.getTargetUserId().equals(report.getReporterId())) {
            SysUser target = sysUserMapper.selectById(report.getTargetUserId());
            if (target != null && !"ADMIN".equals(target.getRole())) {
                sysUserMapper.addCredit(target.getId(), -10);
                log.info("【信用扣分】举报成立，用户 {} 扣减 10 分", target.getId());
            }
        }

        log.info("【管理员处理举报】id={} status={} deleteTarget={}", id, normalized, deleteTarget);
        return Result.success(deleteTarget ? "已处理并删除违规内容" : "已处理");
    }

    // ==================== 工具方法 ====================

    private Map<String, Object> pageData(List<?> records, long total) {
        Map<String, Object> data = new HashMap<>();
        data.put("records", records);
        data.put("total", total);
        return data;
    }

    private Map<Long, String> nicknameMap(List<Long> userIds) {
        List<Long> ids = userIds.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (ids.isEmpty()) {
            return new HashMap<>();
        }
        return sysUserMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(SysUser::getId,
                        u -> u.getNickname() == null ? u.getUsername() : u.getNickname(), (a, b) -> a));
    }

    private String targetSummary(Report report) {
        if ("POST".equals(report.getTargetType())) {
            Post post = postService.getById(report.getTargetId());
            return post == null ? "帖子已删除" : post.getTitle();
        }
        if ("USER".equals(report.getTargetType())) {
            List<SysUser> users = sysUserMapper.selectBatchIds(Collections.singletonList(report.getTargetId()));
            if (users.isEmpty()) {
                return "用户已注销";
            }
            SysUser user = users.get(0);
            return "用户：" + (user.getNickname() == null ? user.getUsername() : user.getNickname());
        }
        Comment comment = commentService.getById(report.getTargetId());
        return comment == null ? "评论已删除" : comment.getContent();
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
