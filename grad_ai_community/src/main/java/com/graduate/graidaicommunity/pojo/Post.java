package com.graduate.graidaicommunity.pojo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName("sys_post")
public class Post {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String title;
    private String content;
    private Integer categoryId;
    private Long userId;
    private Integer viewCount;
    private Integer likeCount;
    private Integer commentCount;
    /** 封面图 URL，可为空 */
    private String coverImage;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    @TableField(exist = false)
    private String nickname;
    @TableField(exist = false)
    private Boolean hasLiked;
    @TableField(exist = false)
    private String avatar;
    /** 作者角色（ADMIN 时前端展示官方标识） */
    @TableField(exist = false)
    private String authorRole;
    @TableField(exist = false)
    private Boolean isFavorited;
    /** 栏目名，返回列表/详情时回填 */
    @TableField(exist = false)
    private String categoryName;
    /** 话题标签，返回列表/详情时回填 */
    @TableField(exist = false)
    private List<Tag> tags;
    /** 图集（最多 5 张），仅详情返回；第一张即封面 */
    @TableField(exist = false)
    private List<String> images;
}