package com.graduate.graidaicommunity.util;

import cn.hutool.jwt.JWT;
import cn.hutool.jwt.JWTValidator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT 工具。
 * 使用 Hutool 的 JWT 实现，避免 jjwt 0.9.1 依赖 javax.xml.bind（JDK 9+ 已移除该包，
 * 会导致登录签发 token 时报 ClassNotFoundException，接口表现为“系统繁忙”）。
 */
@Slf4j
@Component
public class JwtUtil {
    /**
     * 读取application.properties配置文件里面的配置，赋值给成员变量
     */
    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expire-ms:86400000}")
    private long expireMs;

    private String secureSecret;

    private byte[] secureKeyBytes;

    //@PostConstruct作用Bean完成依赖注入之后，Spring自动调用这个init（）方法
    @PostConstruct
    public void init() {
        //不为null,调用`trim()`**去掉首尾空格**，防止配置文件不小心多打空格
        String raw = (secret == null) ? "" : secret.trim();
        if (raw.isEmpty()) {
            log.error("JWT Secret 未配置，应用无法启动");
            throw new IllegalStateException("jwt.secret 必须配置且长度 >= 8");
        }
        if (raw.length() < 32) {
            log.warn("JWT 密钥长度 {} 不足 32 字节，自动循环补足", raw.length());
            StringBuilder sb = new StringBuilder(raw);
            while (sb.length() < 32) {
                sb.append(raw);
            }
            this.secureSecret = sb.substring(0, 32);//
        } else {
            this.secureSecret = raw;
        }
        this.secureKeyBytes = secureSecret.getBytes(StandardCharsets.UTF_8);
        log.info("JWT 密钥初始化完成，有效长度：{}", secureSecret.length());
    }

    //生成token
    public String generateToken(Long userId) {
        Date now = new Date();
        return JWT.create()
                .setPayload("sub", String.valueOf(userId))
                .setIssuedAt(now)
                .setExpiresAt(new Date(now.getTime() + expireMs))
                .setKey(secureKeyBytes)
                .sign();
    }

    //验证token
    public Long parseToken(String token) {
        JWT jwt = JWT.of(token).setKey(secureKeyBytes);
        JWTValidator.of(jwt).validateDate();
        if (!jwt.verify()) {
            throw new IllegalArgumentException("token 签名校验失败");
        }
        return Long.parseLong(String.valueOf(jwt.getPayload("sub")));
    }

    //解析token
    /**
     * 安全解析token，失败返回null（适用于非强制鉴权场景）
     */
    public Long getUserId(String token) {
        try {
            return parseToken(token);
        } catch (Exception e) {
            log.warn("解析token异常：{}", e.getMessage());
            return null;
        }
    }

    //校验token
    public boolean verifyToken(String token) {
        try {
            parseToken(token);
            return true;
        } catch (Exception e) {
            log.warn("token校验失败：{}", e.getMessage());
            return false;
        }
    }
}
