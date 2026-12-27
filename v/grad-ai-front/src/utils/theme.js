/* 主题（亮 / 暗）工具：与 index.html 的防闪烁脚本保持一致 */
const STORAGE_KEY = 'theme'

export function getTheme() {
    try {
        const t = localStorage.getItem(STORAGE_KEY)
        if (t === 'dark' || t === 'light') return t
    } catch (e) { /* ignore */ }
    return window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches
        ? 'dark'
        : 'light'
}

export function applyTheme(theme) {
    const dark = theme === 'dark'
    document.documentElement.classList.toggle('dark', dark)
}

export function setTheme(theme) {
    try {
        localStorage.setItem(STORAGE_KEY, theme)
    } catch (e) { /* ignore */ }
    applyTheme(theme)
    window.dispatchEvent(new CustomEvent('theme-change', { detail: theme }))
}

export function toggleTheme() {
    const next = getTheme() === 'dark' ? 'light' : 'dark'
    setTheme(next)
    return next
}
