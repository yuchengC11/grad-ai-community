package com.graduate.graidaicommunity.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.graduate.graidaicommunity.common.Result;
import com.graduate.graidaicommunity.common.UserContext;
import com.graduate.graidaicommunity.mapper.CommentMapper;
import com.graduate.graidaicommunity.mapper.PostMapper;
import com.graduate.graidaicommunity.mapper.SysUserMapper;
import com.graduate.graidaicommunity.pojo.Comment;
import com.graduate.graidaicommunity.pojo.Post;
import com.graduate.graidaicommunity.pojo.SysUser;
import com.graduate.graidaicommunity.service.UserService;
import com.graduate.graidaicommunity.util.JwtUtil;
import com.graduate.graidaicommunity.util.PasswordUtil;
import com.graduate.graidaicommunity.vo.LoginDTO;
import com.graduate.graidaicommunity.vo.RegisterDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;
@Slf4j
@Service
public class UserServiceImpl extends ServiceImpl<SysUserMapper, SysUser> implements UserService {

    @Resource
    private PasswordUtil passwordUtil;

    @Resource
    private JwtUtil jwtUtil;

    @Resource
    private PostMapper postMapper;

    @Resource
    private CommentMapper commentMapper;
    //注册
    @Override
    public Result<?> register(RegisterDTO dto) {
        //用户名查重（唯一性业务校验）
        LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysUser::getUsername, dto.getUsername());
        SysUser existUser = this.getOne(queryWrapper);
        if (existUser != null) {
            return Result.fail(400, "该账号已被注册");
        }
        //组装用户对象
        SysUser user = new SysUser();
        user.setUsername(dto.getUsername());   //账号
        user.setNickname(dto.getNickname() != null ? dto.getNickname() : dto.getUsername());
        user.setPassword(passwordUtil.encrypt(dto.getPassword()));//BCrypt加密
        user.setInterestTag(dto.getInterestTag() != null ? dto.getInterestTag() : 1);

//入库
        boolean saveOk = this.save(user);
        if (!saveOk) {
            return Result.fail(500, "注册保存失败");
        }
        return Result.success("注册成功");

    }

    //真正的业务逻辑
    @Override
    public Result<Map<String, Object>> login(LoginDTO dto) {
        //查库：按username查用户
        LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysUser::getUsername, dto.getUsername());
        SysUser user = this.getOne(queryWrapper);
        if (user == null) {
            return Result.fail(400, "账号不存在");//先查账号不存在就直接返回
        }
//密码校验：BCrypt比对
        if (!passwordUtil.match(dto.getPassword(), user.getPassword())) {
            return Result.fail(400, "密码错误");
        }
        // 封禁校验：被封禁的账号不允许登录
        if ("BANNED".equals(user.getStatus())) {
            return Result.fail(403, "账号已被封禁，请联系管理员");
        }
//签发JWT+组装返回数据
        String token = jwtUtil.generateToken(user.getId());
        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        user.setPassword(null);//敏感字段控制绝不下发
        data.put("userInfo", user);
        return Result.success(data);
    }
    @Override
    public SysUser getUserById(Long id) {
        return getById(id);
    }

    //用户主页统计：发帖数、获赞数、评论数
    @Override
    public Result<?> getUserStats(Long userId) {
        if (getById(userId) == null) {
            return Result.fail(404, "用户不存在");
        }
        Long postCount = postMapper.selectCount(new LambdaQueryWrapper<Post>().eq(Post::getUserId, userId));
        Long totalLikes = postMapper.selectTotalLikesByUser(userId);
        Long commentCount = commentMapper.selectCount(new LambdaQueryWrapper<Comment>().eq(Comment::getUserId, userId));

        Map<String, Object> stats = new HashMap<>();
        stats.put("postCount", postCount);
        stats.put("totalLikes", totalLikes == null ? 0L : totalLikes);
        stats.put("commentCount", commentCount);
        return Result.success(stats);
    }

    //管理员：封禁 / 解封用户
    @Override
    public Result<?> updateStatus(Long userId, String status) {
        if (!"NORMAL".equals(status) && !"BANNED".equals(status)) {
            return Result.fail(400, "非法的用户状态");
        }
        if (userId == null) {
            return Result.fail(400, "缺少用户 id");
        }
        if (userId.equals(UserContext.getUserId())) {
            return Result.fail(400, "不能操作自己的账号");
        }
        SysUser target = getById(userId);
        if (target == null) {
            return Result.fail(404, "用户不存在");
        }
        if ("ADMIN".equals(target.getRole())) {
            return Result.fail(400, "不能封禁管理员账号");
        }
        SysUser update = new SysUser();
        // 实体 role 默认值为 USER，显式置空避免误改角色
        update.setRole(null);
        update.setId(userId);
        update.setStatus(status);
        updateById(update);
        log.info("【管理员操作】用户 {} 状态改为 {}", userId, status);
        return Result.success("操作成功");
    }

    //管理员：设置 / 取消管理员角色
    @Override
    public Result<?> updateRole(Long userId, String role) {
        if (!"USER".equals(role) && !"ADMIN".equals(role)) {
            return Result.fail(400, "非法的角色");
        }
        if (userId == null) {
            return Result.fail(400, "缺少用户 id");
        }
        if (userId.equals(UserContext.getUserId())) {
            return Result.fail(400, "不能修改自己的角色");
        }
        SysUser target = getById(userId);
        if (target == null) {
            return Result.fail(404, "用户不存在");
        }
        if (role.equals(target.getRole())) {
            return Result.success("操作成功");
        }
        SysUser update = new SysUser();
        // 实体 status 默认值为 NORMAL，显式置空避免顺带解封
        update.setStatus(null);
        update.setId(userId);
        update.setRole(role);
        updateById(update);
        log.info("【管理员操作】用户 {} 角色改为 {}", userId, role);
        return Result.success("ADMIN".equals(role) ? "已设为管理员" : "已取消管理员");
    }

    //修改当前登录用户密码
    @Override
    public Result<?> changePassword(String oldPassword, String newPassword) {
        Long userId = UserContext.getUserId();
        SysUser user = getById(userId);
        if (user == null) {
            return Result.fail(404, "用户不存在");
        }
        if (!passwordUtil.match(oldPassword, user.getPassword())) {
            return Result.fail(400, "原密码不正确");
        }
        SysUser update = new SysUser();
        // 实体 role/status 带默认值，显式置空避免顺带修改
        update.setRole(null);
        update.setStatus(null);
        update.setId(userId);
        update.setPassword(passwordUtil.encrypt(newPassword));
        updateById(update);
        log.info("【修改密码】用户 {}", userId);
        return Result.success("密码修改成功");
    }

    /** 学号格式：8-12 位数字 */
    private static final Pattern STUDENT_NO_PATTERN = Pattern.compile("^\\d{8,12}$");

    @Override
    public Result<?> verifyStudent(String studentNo) {
        Long userId = UserContext.getUserId();
        String no = studentNo == null ? "" : studentNo.trim();
        if (!STUDENT_NO_PATTERN.matcher(no).matches()) {
            return Result.fail(400, "学号格式不正确（需为 8-12 位数字）");
        }
        SysUser self = getById(userId);
        if (self == null) {
            return Result.fail(404, "用户不存在");
        }
        if ("VERIFIED".equals(self.getVerifyStatus())) {
            return Result.fail(400, "已完成学生认证，无需重复提交");
        }
        // 学号全局唯一，防止冒用他人学号
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUser::getStudentNo, no).ne(SysUser::getId, userId);
        if (getOne(wrapper) != null) {
            return Result.fail(400, "该学号已被其他账号认证");
        }

        SysUser update = new SysUser();
        // 实体 role/status 带默认值，显式置空避免顺带修改
        update.setRole(null);
        update.setStatus(null);
        update.setId(userId);
        update.setStudentNo(no);
        update.setVerifyStatus("VERIFIED");
        updateById(update);
        // 完成认证奖励 5 分信用积分
        baseMapper.addCredit(userId, 5);
        log.info("【学生认证】用户 {} 学号 {}", userId, no);
        return Result.success("学生认证成功");
    }

    @Override
    public Result<?> resetPasswordByStudent(String username, String studentNo, String newPassword) {
        String name = username == null ? "" : username.trim();
        String no = studentNo == null ? "" : studentNo.trim();
        String password = newPassword == null ? "" : newPassword.trim();
        if (name.isEmpty() || no.isEmpty() || password.isEmpty()) {
            return Result.fail(400, "账号、学号和新密码不能为空");
        }
        if (password.length() < 6 || password.length() > 20) {
            return Result.fail(400, "新密码长度需为 6-20 位");
        }

        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUser::getUsername, name);
        SysUser user = getOne(wrapper);
        if (user == null) {
            return Result.fail(400, "账号不存在");
        }
        // 仅已认证账号可通过学号找回，且学号必须与账号绑定的一致
        if (!"VERIFIED".equals(user.getVerifyStatus())
                || user.getStudentNo() == null
                || !user.getStudentNo().equals(no)) {
            return Result.fail(400, "账号与该学号不匹配，无法找回密码");
        }

        SysUser update = new SysUser();
        update.setRole(null);
        update.setStatus(null);
        update.setId(user.getId());
        update.setPassword(passwordUtil.encrypt(password));
        updateById(update);
        log.info("【密码找回】用户 {} 通过学号 {} 重置密码", user.getId(), no);
        return Result.success("密码重置成功，请使用新密码登录");
    }

    @Override
    public void addCredit(Long userId, int delta) {
        if (userId == null || delta == 0) {
            return;
        }
        baseMapper.addCredit(userId, delta);
    }
}