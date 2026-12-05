package com.graduate.graidaicommunity.pojo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 举报记录（用户举报帖子/评论，管理员处理） */
@Data
@TableName("report")
public class Report {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long reporterId;
    /** POST / COMMENT */
    private String targetType;
    private Long targetId;
    private Long targetUserId;
    private String reason;
    private String detail;
    /** PENDING / RESOLVED / DISMISSED */
    private String status;
    private String handleRemark;
    private LocalDateTime handleTime;
    private LocalDateTime createTime;
}
