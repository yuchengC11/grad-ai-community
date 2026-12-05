import request from '@/utils/request'

export function getCommentList(params) {
    return request({
        url: '/comment/list',
        method: 'get',
        params
    })
}

export function addComment(data) {
    return request({
        url: '/comment/add',
        method: 'post',
        data
    })
}

/** 我的评论（分页） */
export function getMyComments(params) {
    return request({
        url: '/comment/my',
        method: 'get',
        params
    })
}

/** 删除自己的评论 */
export function deleteComment(id) {
    return request({
        url: `/comment/${id}`,
        method: 'delete'
    })
}