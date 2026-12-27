// AI 会话统一存储：悬浮助手与 AI 学习助手共用同一份记录，避免两边内容对不上

const KEY_PREFIX = 'aiChatSession_'
const SYNC_EVENT = 'ai-session-updated'

export const AI_GREETING = '你好，这里是芽芽，你的 AI 助手～找工作、考研、考公，有什么需要都可以和我交流！'

const currentUserId = () => localStorage.getItem('userId') || 'guest'

export const getAiSessionKey = () => `${KEY_PREFIX}${currentUserId()}`

const normalize = (list) => {
    if (!Array.isArray(list)) return []
    return list
        .filter(
            (item) => item
                && (item.role === 'user' || item.role === 'assistant' || item.role === 'ai')
                && typeof item.content === 'string'
                && item.content.trim()
        )
        .map((item) => ({
            role: item.role === 'ai' ? 'assistant' : item.role,
            content: item.content
        }))
}

const parseStored = (raw) => {
    if (!raw) return null
    try {
        const data = JSON.parse(raw)
        // 旧版悬浮助手存的是纯数组，旧版学习助手存的是 { messages, persona }
        if (Array.isArray(data)) {
            return { messages: normalize(data), persona: '' }
        }
        if (data && Array.isArray(data.messages)) {
            return { messages: normalize(data.messages), persona: data.persona || '' }
        }
    } catch {
        // 本地数据损坏时忽略
    }
    return null
}

export const loadAiSession = () => {
    const uid = currentUserId()
    const legacyKeys = [`aiChatHistory_${uid}`, `aiAssistantHistory_${uid}`]
    const candidates = [getAiSessionKey(), ...legacyKeys]

    let best = { messages: [], persona: '' }
    candidates.forEach((key) => {
        const parsed = parseStored(localStorage.getItem(key))
        if (parsed && parsed.messages.length > best.messages.length) {
            best = { messages: parsed.messages, persona: parsed.persona || best.persona }
        }
    })

    // 首次升级时把旧记录迁移到统一 key，并清理旧数据
    if (best.messages.length) {
        saveAiSession(best.messages, best.persona)
    }
    legacyKeys.forEach((key) => localStorage.removeItem(key))
    return best
}

export const saveAiSession = (messages, persona) => {
    const payload = {
        messages: normalize(messages).slice(-40),
        persona: persona || ''
    }
    try {
        localStorage.setItem(getAiSessionKey(), JSON.stringify(payload))
    } catch {
        // 本地存储失败不影响对话
    }
    // 通知同一页面里的另一个入口同步记录
    window.dispatchEvent(new CustomEvent(SYNC_EVENT, { detail: payload }))
}

// 订阅会话变更：悬浮助手与学习助手同时在页面上时保持内容一致
export const subscribeAiSession = (handler) => {
    const listener = (event) => handler(event.detail)
    window.addEventListener(SYNC_EVENT, listener)
    return () => window.removeEventListener(SYNC_EVENT, listener)
}
