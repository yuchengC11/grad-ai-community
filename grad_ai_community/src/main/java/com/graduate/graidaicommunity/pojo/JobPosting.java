package com.graduate.graidaicommunity.pojo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 招聘信息（管理员手动发布，替代爬虫自动同步） */
@Data
@TableName("job_posting")
public class JobPosting {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String company;
    private String position;
    private String salary;
    private String location;
    private String description;
    private String sourceUrl;
    /** 1-发布 0-下线 */
    private Integer status;
    private Integer sort;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
