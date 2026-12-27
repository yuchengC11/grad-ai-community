package com.graduate.graidaicommunity.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.graduate.graidaicommunity.common.Result;
import com.graduate.graidaicommunity.common.UserContext;
import com.graduate.graidaicommunity.mapper.ReportMapper;
import com.graduate.graidaicommunity.mapper.SysUserMapper;
import com.graduate.graidaicommunity.pojo.Comment;
import com.graduate.graidaicommunity.pojo.Post;
import com.graduate.graidaicommunity.pojo.Report;
import com.graduate.graidaicommunity.pojo.SysUser;
import com.graduate.graidaicommunity.service.CommentService;
import com.graduate.graidaicommunity.service.PostService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户端举报入口：需登录（不在匿名白名单）。
 */
@RestController
@RequestMapping("/report")
public class ReportController {

    @Resource
    private ReportMapper reportMapper;
    @Resource
    private PostService postService;
    @Resource
    private CommentService commentService;
    @Resource
    private SysUserMapper sysUserMapper;

    @PostMapping
    public Result<?> submit(@RequestBody Report body) {
        Long reporterId = UserContext.getUserId();
        String targetType = body.getTargetType() == null ? "" : body.getTargetType().trim().toUpperCase();
        if (!"POST".equals(targetType) && !"COMMENT".equals(targetType) && !"USER".equals(targetType)) {
            return Result.fail(400, "举报对象类型不正确");
        }
        if (body.getTargetId() == null) {
            return Result.fail(400, "缺少举报对象 id");
        }
        String reason = body.getReason() == null ? "" : body.getReason().trim();
        if (reason.isEmpty()) {
            return Result.fail(400, "请选择或填写举报原因");
        }
        if (reason.length() > 200) {
            return Result.fail(400, "举报原因过长");
        }
        String detail = body.getDetail() == null ? null : body.getDetail().trim();
        if (detail != null && detail.length() > 500) {
            return Result.fail(400, "补充说明不能超过500字");
        }

        Long targetUserId;
        if ("POST".equals(targetType)) {
            Post post = postService.getById(body.getTargetId());
            if (post == null) {
                return Result.fail(404, "帖子不存在或已删除");
            }
            targetUserId = post.getUserId();
        } else if ("COMMENT".equals(targetType)) {
            Comment comment = commentService.getById(body.getTargetId());
            if (comment == null) {
                return Result.fail(404, "评论不存在或已删除");
            }
            targetUserId = comment.getUserId();
        } else {
            SysUser user = sysUserMapper.selectById(body.getTargetId());
            if (user == null) {
                return Result.fail(404, "用户不存在");
            }
            targetUserId = user.getId();
        }
        if (reporterId.equals(targetUserId)) {
            return Result.fail(400, "USER".equals(targetType) ? "不能举报自己" : "不能举报自己的内容");
        }

        LambdaQueryWrapper<Report> exist = new LambdaQueryWrapper<>();
        exist.eq(Report::getReporterId, reporterId)
                .eq(Report::getTargetType, targetType)
                .eq(Report::getTargetId, body.getTargetId());
        if (reportMapper.selectCount(exist) > 0) {
            return Result.fail(400, "你已提交过相同举报，请等待管理员处理");
        }

        Report report = new Report();
        report.setReporterId(reporterId);
        report.setTargetType(targetType);
        report.setTargetId(body.getTargetId());
        report.setTargetUserId(targetUserId);
        report.setReason(reason);
        report.setDetail(detail);
        report.setStatus("PENDING");
        reportMapper.insert(report);
        return Result.success("举报已提交，管理员会尽快处理");
    }

    /** 我的举报记录（分页，倒序） */
    @GetMapping("/mine")
    public Result<Map<String, Object>> mine(@RequestParam(defaultValue = "1") Integer pageNum,
                                            @RequestParam(defaultValue = "10") Integer pageSize) {
        Page<Report> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<Report> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Report::getReporterId, UserContext.getUserId())
                .orderByDesc(Report::getCreateTime);
        reportMapper.selectPage(page, wrapper);

        List<Map<String, Object>> items = new ArrayList<>();
        for (Report report : page.getRecords()) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", report.getId());
            item.put("targetType", report.getTargetType());
            item.put("targetId", report.getTargetId());
            item.put("targetSummary", targetSummary(report));
            item.put("reason", report.getReason());
            item.put("detail", report.getDetail());
            item.put("status", report.getStatus());
            item.put("handleRemark", report.getHandleRemark());
            item.put("handleTime", report.getHandleTime());
            item.put("createTime", report.getCreateTime());
            items.add(item);
        }
        Map<String, Object> data = new HashMap<>();
        data.put("records", items);
        data.put("total", page.getTotal());
        return Result.success(data);
    }

    private String targetSummary(Report report) {
        if ("POST".equals(report.getTargetType())) {
            Post post = postService.getById(report.getTargetId());
            return post == null ? "帖子已删除" : post.getTitle();
        }
        if ("USER".equals(report.getTargetType())) {
            SysUser user = sysUserMapper.selectById(report.getTargetId());
            if (user == null) {
                return "用户已注销";
            }
            return "用户：" + (user.getNickname() == null ? user.getUsername() : user.getNickname());
        }
        Comment comment = commentService.getById(report.getTargetId());
        if (comment == null) {
            return "评论已删除";
        }
        String content = comment.getContent() == null ? "" : comment.getContent().replaceAll("\\s+", " ").trim();
        return content.length() > 60 ? content.substring(0, 60) + "…" : content;
    }
}
