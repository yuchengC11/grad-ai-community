package com.graduate.graidaicommunity.pojo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 首页轮播图（管理员维护） */
@Data
@TableName("banner")
public class Banner {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String title;
    private String imageUrl;
    private String linkUrl;
    /** 投放位置：null/0-首页，10-找工作，11-考研，12-考公考编 */
    private Long categoryId;
    private Integer sort;
    /** 1-启用 0-停用 */
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
