import request from '@/utils/request'

export function getMessageList(params = {}) {
    return request({
        url: '/sys-message/list',
        method: 'get',
        params
    })
}

/** 未读消息数（需登录） */
export function getUnreadCount() {
    return request({
        url: '/sys-message/unread-count',
        method: 'get'
    })
}

/** 单条消息标记已读 */
export function markMessageRead(id) {
    return request({
        url: `/sys-message/read/${id}`,
        method: 'post'
    })
}

/** 全部标记已读 */
export function markAllMessagesRead() {
    return request({
        url: '/sys-message/read-all',
        method: 'post'
    })
}
