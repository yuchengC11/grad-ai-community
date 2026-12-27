package com.graduate.graidaicommunity.vo;

import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
public class RegisterDTO {
    @NotBlank(message = "用户名不能为空")
    @Size(max = 50, message = "用户名长度不能超过50个字符")
    private String username;

    @Size(max = 50, message = "昵称长度不能超过50个字符")
    private String nickname;

    private String password;

    @Min(value = 1, message = "兴趣方向取值不正确（仅支持 1就业/2考研/3考公）")
    @Max(value = 3, message = "兴趣方向取值不正确（仅支持 1就业/2考研/3考公）")
    private Integer interestTag;
}
