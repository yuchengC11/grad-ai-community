package com.graduate.graidaicommunity.pojo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("sys_user")
public class SysUser {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String username;
    private String password;
    private String nickname;
    private String avatar;
    private String school;
    private String major;
    /** 学号：完成学生认证后写入，全库唯一 */
    private String studentNo;
    /** 学生认证状态：UNVERIFIED-未认证，VERIFIED-已认证 */
    private String verifyStatus;
    /** 信用积分，默认 100，发帖/评论加分，违规扣分 */
    private Integer creditScore;
    private Integer interestTag;
    /** 角色：USER-普通用户，ADMIN-管理员 */
    private String role = "USER";
    /** 状态：NORMAL-正常，BANNED-封禁 */
    private String status = "NORMAL";
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}