import request from '@/utils/request'

// 预设话题列表，可按栏目过滤
export function getTagList(categoryId) {
    return request({
        url: '/tag/list',
        method: 'get',
        params: categoryId ? { categoryId } : {}
    })
}

// 热门话题榜
export function getHotTags() {
    return request({
        url: '/tag/hot',
        method: 'get'
    })
}

// 话题下的帖子
export function getTagPosts(tagId, params) {
    return request({
        url: `/tag/${tagId}/posts`,
        method: 'get',
        params
    })
}

// 创建或复用话题（已存在同名话题时直接返回）
export function createOrGetTag(data) {
    return request({
        url: '/tag/create-or-get',
        method: 'post',
        data
    })
}
