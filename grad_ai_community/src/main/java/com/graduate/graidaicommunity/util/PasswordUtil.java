package com.graduate.graidaicommunity.util;

import cn.hutool.crypto.digest.BCrypt;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

@Component
public class PasswordUtil {

    /** 密码规则：6-12 位，且必须同时包含大写字母、小写字母和数字 */
    public static final Pattern PASSWORD_PATTERN =
            Pattern.compile("^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z]).{6,12}$");
    public static final String PASSWORD_RULE_TEXT = "密码需为 6-12 位，且同时包含大写字母、小写字母和数字";

    /** 校验密码复杂度，符合规则返回 true */
    public boolean isValid(String rawPassword) {
        return rawPassword != null && PASSWORD_PATTERN.matcher(rawPassword).matches();
    }

//加密-注册时调用
    public String encrypt(String rawPassword) {
        //随机生成一把 "盐"，默认 cost=10（表示内部做 2¹⁰ 轮哈希，故意算慢）

        return BCrypt.hashpw(rawPassword, BCrypt.gensalt());//hashpw（明文，盐）、BCrypt.gensalt()每次调用随机生成一把盐
    }
//验证-登录时调用
    public boolean match(String rawPassword, String encodedPassword) {
        return BCrypt.checkpw(rawPassword, encodedPassword);//checkpw(明文，密文)：从密码里自动提取盐，重新哈希明文，再对比
    }
}