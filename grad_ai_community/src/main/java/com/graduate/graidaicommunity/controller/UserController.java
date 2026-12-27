package com.graduate.graidaicommunity.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.graduate.graidaicommunity.common.Result;
import com.graduate.graidaicommunity.common.UserContext;
import com.graduate.graidaicommunity.pojo.SysUser;
import com.graduate.graidaicommunity.service.UserService;
import com.graduate.graidaicommunity.util.ImageValidator;
import com.graduate.graidaicommunity.util.PasswordUtil;
import com.graduate.graidaicommunity.vo.LoginDTO;
import com.graduate.graidaicommunity.vo.RegisterDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/user")
public class UserController {
    @Resource
    private UserService userService;
    @Resource
    private PasswordUtil passwordUtil;
    @Value("${upload.local-path}")
    private String uploadLocalPath;

    //只做接参数，转发“不含业务
    @PostMapping("/login")
    //接收POST /user/login
    public Result<Map<String, Object>> login(@RequestBody LoginDTO dto) {//@RequestBody反序列化 JSON ->LoginDTO
        return userService.login(dto);//业务逻辑全部交给Service层
    }

    @PostMapping("/register")
    public Result<?> register(@Valid @RequestBody RegisterDTO dto) {
        return userService.register(dto);
    }

    @GetMapping("/info")
    public Result<SysUser> getUserInfo() {
        Long userId = UserContext.getUserId();
        SysUser user = userService.getById(userId);
        if (user == null) {
            return Result.fail(404, "用户不存在");
        }
        user.setPassword(null);//请求结束清理
        return Result.success(user);
    }

    @GetMapping("/test-ctx")
    public Result<Long> testCurrentUserId() {
        return Result.success(UserContext.getUserId());
    }

    @PostMapping("/update")
    public Result<?> updateInfo(@RequestBody SysUser user) {
        Long userId = UserContext.getUserId();
        // 字段校验：昵称非空且 ≤50，学校/专业 ≤100，头像地址 ≤255，兴趣方向仅 1/2/3
        String nickname = user.getNickname();
        if (nickname != null) {
            nickname = nickname.trim();
            if (nickname.isEmpty()) {
                return Result.fail(400, "昵称不能为空");
            }
            if (nickname.length() > 50) {
                return Result.fail(400, "昵称长度不能超过50个字符");
            }
        }
        String school = user.getSchool();
        if (school != null) {
            school = school.trim();
            if (school.length() > 100) {
                return Result.fail(400, "学校名称长度不能超过100个字符");
            }
        }
        String major = user.getMajor();
        if (major != null) {
            major = major.trim();
            if (major.length() > 100) {
                return Result.fail(400, "专业名称长度不能超过100个字符");
            }
        }
        String avatar = user.getAvatar();
        if (avatar != null && avatar.length() > 255) {
            return Result.fail(400, "头像地址长度不能超过255个字符");
        }
        Integer interestTag = user.getInterestTag();
        if (interestTag != null && (interestTag < 1 || interestTag > 3)) {
            return Result.fail(400, "兴趣方向取值不正确（仅支持 1就业/2考研/3考公）");
        }

        // 白名单更新：只接受允许修改的字段，防止前端传入敏感字段
        SysUser update = new SysUser();
        // 实体 role/status 带默认值（USER/NORMAL），必须显式置空，否则会被一并更新
        update.setRole(null);
        update.setStatus(null);
        update.setId(userId);
        update.setNickname(nickname);
        update.setAvatar(avatar);
        update.setSchool(school);
        update.setMajor(major);
        update.setInterestTag(interestTag);
        userService.updateById(update);
        return Result.success("修改成功");
    }

    @PostMapping("/password")
    public Result<?> changePassword(@RequestBody Map<String, String> body) {
        String oldPassword = body.get("oldPassword");
        String newPassword = body.get("newPassword");
        if (oldPassword == null || oldPassword.trim().isEmpty()
                || newPassword == null || newPassword.trim().isEmpty()) {
            return Result.fail(400, "原密码和新密码不能为空");
        }
        if (!passwordUtil.isValid(newPassword)) {
            return Result.fail(400, PasswordUtil.PASSWORD_RULE_TEXT);
        }
        if (oldPassword.equals(newPassword)) {
            return Result.fail(400, "新密码不能与原密码相同");
        }
        return userService.changePassword(oldPassword, newPassword);
    }

    /** 学生认证：登录后提交学号，校验格式与唯一性 */
    @PostMapping("/student/verify")
    public Result<?> verifyStudent(@RequestBody Map<String, String> body) {
        return userService.verifyStudent(body.get("studentNo"));
    }

    /** 密码找回：匿名接口，账号 + 已认证学号 校验通过后重置密码 */
    @PostMapping("/password/reset")
    public Result<?> resetPassword(@RequestBody Map<String, String> body) {
        return userService.resetPasswordByStudent(
                body.get("username"), body.get("studentNo"), body.get("newPassword"));
    }

    @PostMapping("/avatar")
    public Result<String> uploadAvatar(@RequestParam("avatar") MultipartFile file) {
        Long userId = UserContext.getUserId();

        if (file.getSize() > 2 * 1024 * 1024) {
            return Result.fail(400, "图片大小不能超过2MB");
        }

        String originalName = file.getOriginalFilename();
        if (originalName == null || originalName.isEmpty()) {
            return Result.fail(400, "文件名不能为空");
        }
        int dot = originalName.lastIndexOf(".");
        if (dot == -1 || dot == originalName.length() - 1) {
            return Result.fail(400, "文件缺少扩展名");
        }
        String ext = originalName.substring(dot + 1).toLowerCase();
        List<String> allowed = Arrays.asList("jpg", "jpeg", "png", "gif", "webp");
        if (!allowed.contains(ext)) {
            return Result.fail(400, "仅支持jpg/png/gif/webp格式");
        }

        // 内容校验：必须为真实图片（魔数 + 解码），不能只看扩展名（BUG-001）
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            return Result.fail(500, "头像上传失败");
        }
        String realType = ImageValidator.validate(bytes);
        if (realType == null || !ImageValidator.ALLOWED_TYPES.contains(realType)) {
            return Result.fail(400, "文件内容不是有效的图片（仅支持jpg/png/gif/webp）");
        }

        String fileName = UUID.randomUUID().toString() + "." + realType;
        try {
            String uploadPath = uploadLocalPath + File.separator + "avatars" + File.separator;
            File dir = new File(uploadPath);
            if (!dir.exists()) dir.mkdirs();
            File dest = new File(dir, fileName).getAbsoluteFile();
            Files.write(dest.toPath(), bytes);

            String avatarUrl = "/uploads/avatars/" + fileName;
            SysUser user = userService.getById(userId);
            if (user == null) {
                return Result.fail(404, "用户不存在");
            }
            user.setAvatar(avatarUrl);
            userService.updateById(user);
            return Result.success(avatarUrl);
        } catch (IOException e) {
            return Result.fail(500, "头像上传失败");
        }
    }

    @GetMapping("/search")
    public Result<List<SysUser>> searchUsers(@RequestParam String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return Result.fail(400, "搜索关键词不能为空");
        }
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(SysUser::getNickname, keyword)
                .or()
                .like(SysUser::getUsername, keyword);
        wrapper.last("LIMIT 20");
        List<SysUser> users = userService.list(wrapper);
        users.forEach(u -> {
            u.setPassword(null);
            u.setStudentNo(null);
        });
        return Result.success(users);
    }

    @GetMapping("/{id:[0-9]+}")
    public Result<SysUser> getUserById(@PathVariable Long id) {
        SysUser user = userService.getById(id);
        if (user == null) return Result.fail(404, "用户不存在");
        user.setPassword(null);
        // 学号仅本人可见，匿名/他人访问一律脱敏（BUG-010）
        Long currentUserId = UserContext.getUserId();
        if (currentUserId == null || !currentUserId.equals(id)) {
            user.setStudentNo(null);
        }
        return Result.success(user);
    }

    //用户主页统计（匿名可看）
    @GetMapping("/{id:[0-9]+}/stats")
    public Result<?> getUserStats(@PathVariable Long id) {
        return userService.getUserStats(id);
    }
}