// 时间展示：ISO 字符串 → 刚刚 / x分钟前 / x小时前 / x天前 / YYYY-MM-DD HH:mm
export function formatTime(value) {
    if (!value) return ''
    const date = new Date(String(value).replace(' ', 'T'))
    if (Number.isNaN(date.getTime())) return String(value).replace('T', ' ')

    const diff = Date.now() - date.getTime()
    if (diff < 60 * 1000) return '刚刚'
    if (diff < 60 * 60 * 1000) return `${Math.floor(diff / 60000)} 分钟前`
    if (diff < 24 * 60 * 60 * 1000) return `${Math.floor(diff / 3600000)} 小时前`
    if (diff < 7 * 24 * 60 * 60 * 1000) return `${Math.floor(diff / 86400000)} 天前`

    const pad = (n) => String(n).padStart(2, '0')
    return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`
}

// 栏目定义：id 与后端一级栏目一致
export const COLUMNS = [
    { id: 10, key: 'jiuye', label: '找工作', cls: 'job' },
    { id: 11, key: 'kaoyan', label: '考研', cls: 'kaoyan' },
    { id: 12, key: 'gongkao', label: '考公考编', cls: 'gongkao' }
]

const COLUMN_BY_ID = COLUMNS.reduce((map, col) => {
    map[col.id] = col
    return map
}, {})

// 帖子的栏目徽章：优先按一级栏目 id 匹配，旧二级分类回退到分类名
export function getColumnBadge(post) {
    if (!post) return null
    const col = COLUMN_BY_ID[post.categoryId]
    if (col) return { label: col.label, cls: col.cls }
    if (post.categoryName) return { label: post.categoryName, cls: 'default' }
    return null
}

// 当前登录用户是否为管理员（userInfo 由登录/主布局刷新后写入 localStorage）
export function isAdminUser() {
    try {
        return JSON.parse(localStorage.getItem('userInfo') || '{}').role === 'ADMIN'
    } catch {
        return false
    }
}

export function excerpt(text, length = 120) {
    if (!text) return ''
    const plain = String(text).replace(/\s+/g, ' ').trim()
    return plain.length > length ? `${plain.slice(0, length)}…` : plain
}

// 举报原因选项（用户端提交举报时统一使用）
export const REPORT_REASONS = ['广告营销 / 垃圾信息', '不实信息 / 谣言', '人身攻击 / 辱骂', '色情低俗', '其他违规内容']
