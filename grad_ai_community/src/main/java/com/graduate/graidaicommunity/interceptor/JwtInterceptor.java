package com.graduate.graidaicommunity.interceptor;

import com.graduate.graidaicommunity.common.Result;
import com.graduate.graidaicommunity.common.UserContext;
import com.graduate.graidaicommunity.pojo.SysUser;
import com.graduate.graidaicommunity.util.JwtUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.PrintWriter;
import java.util.regex.Pattern;

@Slf4j
@Component
public class JwtInterceptor implements HandlerInterceptor {

    /** /user/{id}：只匹配纯数字 id */
    private static final Pattern USER_ID_PATH = Pattern.compile("^/user/\\d+$");
    /** /user/{id}/stats：用户主页统计匿名可看 */
    private static final Pattern USER_STATS_PATH = Pattern.compile("^/user/\\d+/stats$");
    /** /post/{id}：只匹配纯数字 id，避免误放行 /post/my 等 */
    private static final Pattern POST_ID_PATH = Pattern.compile("^/post/\\d+$");
    /** /tag/{id}/posts：话题页匿名可看 */
    private static final Pattern TAG_POSTS_PATH = Pattern.compile("^/tag/\\d+/posts$");
    /** /job/detail/{id}：招聘详情页匿名可看 */
    private static final Pattern JOB_DETAIL_PATH = Pattern.compile("^/job/detail/\\d+$");

    @Resource
    private JwtUtil jwtUtil;
    @Resource
    private ObjectMapper objectMapper;
    @Resource
    private com.graduate.graidaicommunity.mapper.SysUserMapper sysUserMapper;

    // 门卫：拦住验token，解析出 userId 放进 ThreadLocal → 放行
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        UserContext.clear(); // 防御性清理，防止线程复用串号

        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String uri = request.getRequestURI();
        String token = resolveToken(request);

        // 匿名可访问的接口：有 token 就解析（拿到个性化数据），没有也放行
        if (isAnonymousAllowed(uri, request.getMethod())) {
            if (token != null) {
                try {
                    UserContext.setUserId(jwtUtil.parseToken(token));
                } catch (Exception e) {
                    log.debug("匿名接口携带无效 token，按未登录处理: {} {}", uri, e.getMessage());
                }
            }
            return true;
        }

        // 需要登录的接口
        if (token == null) {
            return writeError(response, 401, "未登录，请先登录");
        }
        Long userId;
        try {
            userId = jwtUtil.parseToken(token);
        } catch (Exception e) {
            log.warn("token校验失败", e);
            return writeError(response, 401, "登录已失效，请重新登录");
        }
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            return writeError(response, 401, "账号不存在，请重新登录");
        }
        if ("BANNED".equals(user.getStatus())) {
            return writeError(response, 403, "账号已被封禁，请联系管理员");
        }
        UserContext.setUserId(userId);

        // 管理端接口：仅 ADMIN 角色可访问
        if (uri.startsWith("/admin") && !"ADMIN".equals(user.getRole())) {
            return writeError(response, 403, "无管理员权限");
        }

        // 管理员账号只做内容管理，不参与点赞、收藏、评论等社区互动
        if ("ADMIN".equals(user.getRole()) && ADMIN_NO_INTERACTION.contains(uri)) {
            return writeError(response, 403, "管理员账号不参与点赞、收藏和评论");
        }
        return true;
    }

    /** 管理员禁止调用的互动接口 */
    private static final java.util.Set<String> ADMIN_NO_INTERACTION = new java.util.HashSet<>(java.util.Arrays.asList(
            "/post/like/toggle",
            "/favorite/toggle",
            "/comment/add"
    ));

    /**
     * 匿名访问白名单
     */
    private boolean isAnonymousAllowed(String uri, String method) {
        // 登录、注册、密码找回：不限制请求方法，直接放行
        if ("/user/login".equals(uri) || "/user/register".equals(uri) || "/user/password/reset".equals(uri)) {
            return true;
        }

        // 其余只放行 GET 读接口
        if (!"GET".equalsIgnoreCase(method)) {
            return false;
        }
        if ("/user/search".equals(uri)
                || "/post/list".equals(uri)
                || "/post/search".equals(uri)
                || "/comment/list".equals(uri)
                || "/tag/list".equals(uri)
                || "/tag/hot".equals(uri)
                || "/announcement/list".equals(uri)
                || "/banner/list".equals(uri)
                || "/job/list".equals(uri)
                || "/category/list".equals(uri)) {
            return true;
        }
        return USER_ID_PATH.matcher(uri).matches()
                || USER_STATS_PATH.matcher(uri).matches()
                || POST_ID_PATH.matcher(uri).matches()
                || TAG_POSTS_PATH.matcher(uri).matches()
                || JOB_DETAIL_PATH.matcher(uri).matches();
    }

    /**
     * 从 Authorization 头取 token，兼容 "Bearer xxx" 写法
     */
    private String resolveToken(HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        if (token == null) {
            return null;
        }
        token = token.trim();
        if (token.isEmpty()) {
            return null;
        }
        if (token.startsWith("Bearer ")) {
            token = token.substring(7).trim();
        }
        return token.isEmpty() ? null : token;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        UserContext.clear();
    }

    private boolean writeError(HttpServletResponse response, int code, String msg) {
        response.setContentType("application/json;charset=UTF-8");
        PrintWriter writer = null;
        try {
            writer = response.getWriter();
            String json = objectMapper.writeValueAsString(Result.fail(code, msg));
            writer.write(json);
            writer.flush();
        } catch (Exception e) {
            log.error("拦截器输出响应异常", e);
        }
        return false;
    }
}
