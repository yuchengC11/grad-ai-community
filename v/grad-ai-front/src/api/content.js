import request from '@/utils/request'

/** 首页公告（匿名可读，仅返回展示中的） */
export function getAnnouncements() {
    return request({ url: '/announcement/list', method: 'get' })
}

/**
 * 轮播图（匿名可读，仅返回启用中的）
 * @param {object} params 可选 { categoryId }，不传 = 首页通用位，传栏目 id = 该栏目位
 */
export function getBanners(params) {
    return request({ url: '/banner/list', method: 'get', params })
}

/** 招聘信息列表（匿名可读，分页） */
export function getJobs(params) {
    return request({ url: '/job/list', method: 'get', params })
}

/** 招聘详情（匿名可读，按 id 访问） */
export function getJobDetail(id) {
    return request({ url: `/job/detail/${id}`, method: 'get' })
}

/** 提交举报（需登录） */
export function submitReport(data) {
    return request({ url: '/report', method: 'post', data })
}

/** 我的举报记录（需登录，分页） */
export function getMyReports(params) {
    return request({ url: '/report/mine', method: 'get', params })
}
