package com.graduate.graidaicommunity.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.graduate.graidaicommunity.common.Result;
import com.graduate.graidaicommunity.common.UserContext;
import com.graduate.graidaicommunity.mapper.MessageMapper;
import com.graduate.graidaicommunity.pojo.SysMessage;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

@RestController
@RequestMapping("/sys-message")
public class MessageController {

    @Resource
    private MessageMapper messageMapper;

    @GetMapping("/list")
    public Result<List<SysMessage>> getMyMessage(
            @RequestParam(required = false, defaultValue = "all") String type) {
        Long userId = UserContext.getUserId();
        LambdaQueryWrapper<SysMessage> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysMessage::getUserId, userId);
        if ("unread".equals(type)) {
            wrapper.eq(SysMessage::getIsRead, 0);
        }
        wrapper.orderByDesc(SysMessage::getCreateTime);
        List<SysMessage> list = messageMapper.selectList(wrapper);
        return Result.success(list);
    }

    /** 未读消息数（顶栏红点 / 消息中心角标） */
    @GetMapping("/unread-count")
    public Result<Long> unreadCount() {
        LambdaQueryWrapper<SysMessage> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysMessage::getUserId, UserContext.getUserId())
                .eq(SysMessage::getIsRead, 0);
        return Result.success(messageMapper.selectCount(wrapper));
    }

    /** 单条消息标记已读（仅本人消息） */
    @PostMapping("/read/{id}")
    public Result<?> markRead(@PathVariable Long id) {
        SysMessage message = messageMapper.selectById(id);
        if (message == null || !UserContext.getUserId().equals(message.getUserId())) {
            return Result.fail(404, "消息不存在");
        }
        if (message.getIsRead() != null && message.getIsRead() == 1) {
            return Result.success("已读");
        }
        SysMessage update = new SysMessage();
        update.setId(id);
        update.setIsRead(1);
        messageMapper.updateById(update);
        return Result.success("已读");
    }

    /** 全部标记已读 */
    @PostMapping("/read-all")
    public Result<?> markAllRead() {
        LambdaUpdateWrapper<SysMessage> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(SysMessage::getUserId, UserContext.getUserId())
                .eq(SysMessage::getIsRead, 0)
                .set(SysMessage::getIsRead, 1);
        messageMapper.update(null, wrapper);
        return Result.success("已全部标记为已读");
    }
}
