const STORAGE_KEY = 'searchHistory'
const MAX_SIZE = 10

/** 读取最近搜索（新→旧） */
export function getSearchHistory() {
    try {
        const raw = localStorage.getItem(STORAGE_KEY)
        const list = raw ? JSON.parse(raw) : []
        if (!Array.isArray(list)) return []
        return list.filter((item) => typeof item === 'string' && item.trim())
    } catch {
        return []
    }
}

/** 记录一次搜索（去重、置顶、最多 10 条） */
export function addSearchHistory(keyword) {
    const kw = String(keyword || '').trim()
    if (!kw) return getSearchHistory()
    const list = getSearchHistory().filter((item) => item !== kw)
    list.unshift(kw)
    const next = list.slice(0, MAX_SIZE)
    try {
        localStorage.setItem(STORAGE_KEY, JSON.stringify(next))
    } catch {
        // 存储失败不影响搜索
    }
    return next
}

/** 清空搜索记录 */
export function clearSearchHistory() {
    localStorage.removeItem(STORAGE_KEY)
}
