import request from '@/utils/request'

export function login(data) {
    return request({
        url: '/user/login',
        method: 'post',
        data
    })
}

export function register(data) {
    return request({
        url: '/user/register',
        method: 'post',
        data
    })
}

export function getUserInfo() {
    return request({
        url: '/user/info',
        method: 'get'
    })
}

export function updateUserInfo(data) {
    return request({
        url: '/user/update',
        method: 'post',
        data
    })
}

/** 修改密码（需旧密码校验） */
export function changePassword(data) {
    return request({
        url: '/user/password',
        method: 'post',
        data
    })
}

/** 学生认证：提交学号 */
export function verifyStudent(studentNo) {
    return request({
        url: '/user/student/verify',
        method: 'post',
        data: { studentNo }
    })
}

/** 密码找回：账号 + 已认证学号 */
export function resetPassword(data) {
    return request({
        url: '/user/password/reset',
        method: 'post',
        data
    })
}

export function uploadAvatar(formData) {
    return request({
        url: '/user/avatar',
        method: 'post',
        data: formData,
        headers: {
            'Content-Type': 'multipart/form-data'
        }
    })
}

export function getUserById(id) {
    return request({
        url: `/user/${id}`,
        method: 'get'
    })
}

export function searchUsers(keyword) {
    return request({
        url: '/user/search',
        method: 'get',
        params: { keyword }
    })
}

export function getUserStats(id) {
    return request({
        url: `/user/${id}/stats`,
        method: 'get'
    })
}