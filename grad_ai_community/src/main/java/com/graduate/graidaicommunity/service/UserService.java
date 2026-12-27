package com.graduate.graidaicommunity.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.graduate.graidaicommunity.common.Result;
import com.graduate.graidaicommunity.pojo.SysUser;
import com.graduate.graidaicommunity.vo.LoginDTO;
import com.graduate.graidaicommunity.vo.RegisterDTO;

import java.util.Map;

public interface UserService extends IService<SysUser> {
    Result<?> register(RegisterDTO dto);
    Result<Map<String, Object>> login(LoginDTO dto);
    SysUser getUserById(Long id);

    Result<?> getUserStats(Long userId);

    Result<?> updateStatus(Long userId, String status);

    /** 管理员：把用户设为管理员 / 取消管理员 */
    Result<?> updateRole(Long userId, String role);

    /** 修改当前登录用户的密码 */
    Result<?> changePassword(String oldPassword, String newPassword);

    /** 学生认证：提交学号进入待审核（PENDING） */
    Result<?> verifyStudent(String studentNo);

    /** 管理员审核学生认证：通过 -> VERIFIED（含信用分），驳回 -> REJECTED */
    Result<?> reviewStudentVerify(Long userId, boolean approved);

    /** 密码找回：账号 + 已认证学号 校验通过后重置密码（匿名接口） */
    Result<?> resetPasswordByStudent(String username, String studentNo, String newPassword);

    /** 调整信用积分（可为负），最低 0 */
    void addCredit(Long userId, int delta);
}