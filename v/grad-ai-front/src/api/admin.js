import request from '@/utils/request'

export function getAdminStats() {
    return request({ url: '/admin/stats', method: 'get' })
}

export function getAdminPosts(params) {
    return request({ url: '/admin/post/list', method: 'get', params })
}

export function deleteAdminPost(id) {
    return request({ url: `/admin/post/${id}`, method: 'delete' })
}

export function getAdminComments(params) {
    return request({ url: '/admin/comment/list', method: 'get', params })
}

export function deleteAdminComment(id) {
    return request({ url: `/admin/comment/${id}`, method: 'delete' })
}

export function getAdminUsers(params) {
    return request({ url: '/admin/user/list', method: 'get', params })
}

export function updateUserStatus(id, status) {
    return request({
        url: `/admin/user/${id}/status`,
        method: 'put',
        params: { status }
    })
}

/** 设为管理员 / 取消管理员 */
export function updateUserRole(id, role) {
    return request({
        url: `/admin/user/${id}/role`,
        method: 'put',
        params: { role }
    })
}

/** 审核学生认证：approved=true 通过 / false 驳回 */
export function reviewUserVerify(id, approved) {
    return request({
        url: `/admin/user/${id}/verify`,
        method: 'put',
        params: { approved }
    })
}

// ==================== 公告管理 ====================

export function getAdminAnnouncements(params) {
    return request({ url: '/admin/announcement/list', method: 'get', params })
}

export function addAdminAnnouncement(data) {
    return request({ url: '/admin/announcement', method: 'post', data })
}

export function updateAdminAnnouncement(id, data) {
    return request({ url: `/admin/announcement/${id}`, method: 'put', data })
}

export function deleteAdminAnnouncement(id) {
    return request({ url: `/admin/announcement/${id}`, method: 'delete' })
}

// ==================== 招聘信息管理 ====================

export function getAdminJobs(params) {
    return request({ url: '/admin/job/list', method: 'get', params })
}

export function addAdminJob(data) {
    return request({ url: '/admin/job', method: 'post', data })
}

export function updateAdminJob(id, data) {
    return request({ url: `/admin/job/${id}`, method: 'put', data })
}

export function deleteAdminJob(id) {
    return request({ url: `/admin/job/${id}`, method: 'delete' })
}

// ==================== 轮播图管理 ====================

export function getAdminBanners() {
    return request({ url: '/admin/banner/list', method: 'get' })
}

export function addAdminBanner(data) {
    return request({ url: '/admin/banner', method: 'post', data })
}

export function updateAdminBanner(id, data) {
    return request({ url: `/admin/banner/${id}`, method: 'put', data })
}

export function deleteAdminBanner(id) {
    return request({ url: `/admin/banner/${id}`, method: 'delete' })
}

// ==================== 举报管理 ====================

export function getAdminReports(params) {
    return request({ url: '/admin/report/list', method: 'get', params })
}

/**
 * 处理举报
 * @param {number} id 举报 id
 * @param {string} status RESOLVED / DISMISSED
 * @param {boolean} deleteTarget 是否同时删除违规内容
 * @param {string} remark 处理备注
 */
export function handleAdminReport(id, status, deleteTarget = false, remark = '') {
    return request({
        url: `/admin/report/${id}/handle`,
        method: 'put',
        params: { status, deleteTarget, remark }
    })
}
