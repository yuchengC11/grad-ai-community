package com.graduate.graidaicommunity.vo;

import lombok.Data;

/** 用户自定义话题：输入名称，已存在则复用，不存在则创建 */
@Data
public class TagCreateDTO {
    private String name;
    private Long categoryId;
}
