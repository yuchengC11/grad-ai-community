<template>
    <div
        class="ai-assistant"
        :style="positionStyle"
        @mousedown="startDrag"
        @touchstart="startDragTouch"
    >
        <!-- 悬浮按钮 -->
        <div class="ai-float-btn" @click.stop="toggleChat" :class="{ active: isOpen }">
            <img src="/ai-avatar.png" alt="AI助手" class="ai-avatar" />
            <div class="ripple"></div>
            <span class="status-dot"></span>
        </div>

        <transition name="slide-up">

            <div v-if="isOpen" class="chat-panel" :style="panelStyle" @mousedown.stop @touchstart.stop>
                <div class="chat-header">
                    <div class="header-left">
                        <span class="header-title">AI 助手</span>
                        <span v-if="postContext && postContext.title" class="context-badge">
                            已加载帖子上下文
                        </span>
                        <el-select
                            v-model="currentPersona"
                            size="small"
                            class="persona-select"
                            placeholder="通用问答"
                            @change="onPersonaChange"
                        >
                            <el-option label="通用问答" value="" />
                            <el-option label="就业建议" value="employment" />
                            <el-option label="考研经验" value="postgraduate" />
                            <el-option label="考公备考" value="civil" />
                            <el-option label="求职感悟" value="job" />
                        </el-select>
                    </div>
                    <el-icon class="close-btn" @click="isOpen = false"><Close /></el-icon>
                </div>

                <!-- 快捷功能按钮 -->
                <div class="quick-actions">
                    <button class="quick-chip" @click="quickSend('帮我总结一下考研经验')">考研经验</button>
                    <button class="quick-chip" @click="quickSend('有什么好的就业建议？')">就业建议</button>
                    <button class="quick-chip" @click="quickSend('考公如何备考？')">考公备考</button>
                    <button class="quick-chip" @click="quickSend('写一篇求职感悟')">求职感悟</button>
                </div>

                <div class="chat-body" ref="chatBodyRef">
                    <div
                        v-for="(msg, index) in messages"
                        :key="index"
                        class="msg-item"
                        :class="msg.role"
                    >
                        <div class="bubble" v-html="renderMarkdown(msg.content)"></div>
                    </div>
                    <div v-if="loading" class="msg-item assistant">
                        <div class="bubble typing">思考中<span>.</span><span>.</span><span>.</span></div>
                    </div>
                </div>

                <div class="chat-footer">
                    <el-input
                        v-model="inputText"
                        placeholder="输入问题，回车发送"
                        size="large"
                        @keyup.enter="sendMessage"
                        clearable
                    >
                        <template #append>
                            <el-button type="primary" @click="sendMessage" :loading="loading">
                                发送
                            </el-button>
                        </template>
                    </el-input>
                </div>
            </div>
        </transition>
    </div>
</template>

<script setup>
import { ref, nextTick, watch, computed, onMounted, onUnmounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Close } from '@element-plus/icons-vue'
import { aiChat } from '@/api/ai'          // ✅ 改这里：aiChatStream → aiChat
import { AI_GREETING, loadAiSession, saveAiSession, subscribeAiSession } from '@/utils/aiSession'
import { marked } from 'marked'
import DOMPurify from 'dompurify'
import { inject } from 'vue'

// ✅ 新增：打字机定时器
let typeTimer = null

const currentPersona = ref('')
const postContext = inject('postContext', ref(null))
const onPersonaChange = (val) => {
    const nameMap = {
        employment: '就业建议',
        postgraduate: '考研经验',
        civil: '考公备考',
        job: '求职感悟'
    }
    if (val) {
        ElMessage.success(`已切换为「${nameMap[val] || val}」模式`)
    } else {
        ElMessage.info('已切换为「通用问答」模式')
    }
}

marked.setOptions({
    breaks: true,
    gfm: true
})

const BUTTON_SIZE = 58
const PANEL_W = 380
const PANEL_H = 520
const PANEL_GAP = 13
const VIEW_MARGIN = 12

const viewport = ref({ w: window.innerWidth, h: window.innerHeight })
const isOpen = ref(false)

// 位置统一按“左上角”记录，避免中心点与边界判断混用
const BUTTON_POSITION_KEY = 'aiAssistantPosition'

const loadStoredPosition = () => {
    try {
        const saved = JSON.parse(localStorage.getItem(BUTTON_POSITION_KEY))
        if (Number.isFinite(saved?.x) && Number.isFinite(saved?.y)) {
            return { x: saved.x, y: saved.y }
        }
    } catch {
        // 本地数据损坏时回退默认位置
    }
    return {
        x: window.innerWidth - BUTTON_SIZE - 64,
        y: window.innerHeight - BUTTON_SIZE - 84
    }
}

const position = ref(loadStoredPosition())

const savePosition = () => {
    try {
        localStorage.setItem(BUTTON_POSITION_KEY, JSON.stringify({
            x: Math.round(position.value.x),
            y: Math.round(position.value.y)
        }))
    } catch {
        // 存储失败不影响拖动
    }
}

const isDragging = ref(false)
const dragOffset = ref({ x: 0, y: 0 })

const positionStyle = computed(() => ({
    left: position.value.x + 'px',
    top: position.value.y + 'px'
}))

// 把熊猫限制在视口内，四周留安全边距
const clampButton = () => {
    const maxX = Math.max(VIEW_MARGIN, viewport.value.w - BUTTON_SIZE - VIEW_MARGIN)
    const maxY = Math.max(VIEW_MARGIN, viewport.value.h - BUTTON_SIZE - VIEW_MARGIN)
    position.value.x = Math.min(Math.max(VIEW_MARGIN, position.value.x), maxX)
    position.value.y = Math.min(Math.max(VIEW_MARGIN, position.value.y), maxY)
}

// 面板按可用空间自动选择展开方向，并夹紧在视口内
const panelStyle = computed(() => {
    if (!isOpen.value) return {}
    const vw = viewport.value.w
    const vh = viewport.value.h
    const width = Math.min(PANEL_W, vw - VIEW_MARGIN * 2)
    const height = Math.min(PANEL_H, vh - VIEW_MARGIN * 2)

    const spaceLeft = position.value.x - VIEW_MARGIN
    const spaceRight = vw - VIEW_MARGIN - (position.value.x + BUTTON_SIZE)
    // 优先向左展开；左侧放不下且右侧更宽裕时翻到右侧
    const openRight = spaceLeft < width && spaceRight > spaceLeft
    let panelLeft = openRight
        ? position.value.x + BUTTON_SIZE + PANEL_GAP
        : position.value.x + BUTTON_SIZE - width - PANEL_GAP

    const spaceUp = position.value.y - VIEW_MARGIN
    const spaceDown = vh - VIEW_MARGIN - (position.value.y + BUTTON_SIZE)
    // 优先向上展开；上方放不下且下方更宽裕时翻到下方
    const openDown = spaceUp < height && spaceDown > spaceUp
    let panelTop = openDown
        ? position.value.y + BUTTON_SIZE + PANEL_GAP
        : position.value.y - height - PANEL_GAP

    const maxLeft = Math.max(VIEW_MARGIN, vw - VIEW_MARGIN - width)
    const maxTop = Math.max(VIEW_MARGIN, vh - VIEW_MARGIN - height)
    panelLeft = Math.min(Math.max(VIEW_MARGIN, panelLeft), maxLeft)
    panelTop = Math.min(Math.max(VIEW_MARGIN, panelTop), maxTop)

    return {
        left: panelLeft - position.value.x + 'px',
        top: panelTop - position.value.y + 'px',
        width: width + 'px',
        height: height + 'px'
    }
})

const onResize = () => {
    viewport.value = { w: window.innerWidth, h: window.innerHeight }
    clampButton()
    savePosition()
}

let unsubscribeSession = null

onMounted(() => {
    clampButton()
    savePosition()
    window.addEventListener('resize', onResize)
    unsubscribeSession = subscribeAiSession((session) => {
        // 正在回答时不打断当前对话
        if (loading.value || typeTimer) return
        const incoming = session.messages || []
        if (!incoming.length) return
        const sameContent = incoming.length === messages.value.length
            && incoming.every((item, index) => item.content === messages.value[index].content)
        if (sameContent) return
        messages.value = incoming.map((item) => ({ role: item.role, content: item.content }))
        if (session.persona !== currentPersona.value) {
            currentPersona.value = session.persona || ''
        }
    })
})

onUnmounted(() => {
    window.removeEventListener('resize', onResize)
    unsubscribeSession?.()
    persistMessages()
})

const startDrag = (e) => {
    if (e.target.closest('.chat-panel') || e.target.closest('.el-input')) return
    isDragging.value = true
    const rect = e.currentTarget.getBoundingClientRect()
    dragOffset.value = {
        x: e.clientX - rect.left,
        y: e.clientY - rect.top
    }
    document.addEventListener('mousemove', onDrag)
    document.addEventListener('mouseup', stopDrag)
    e.preventDefault()
}

const onDrag = (e) => {
    if (!isDragging.value) return
    position.value = {
        x: e.clientX - dragOffset.value.x,
        y: e.clientY - dragOffset.value.y
    }
    clampButton()
}

const stopDrag = () => {
    isDragging.value = false
    savePosition()
    document.removeEventListener('mousemove', onDrag)
    document.removeEventListener('mouseup', stopDrag)
}

const startDragTouch = (e) => {
    if (e.target.closest('.chat-panel') || e.target.closest('.el-input')) return
    const touch = e.touches[0]
    const rect = e.currentTarget.getBoundingClientRect()
    dragOffset.value = {
        x: touch.clientX - rect.left,
        y: touch.clientY - rect.top
    }
    document.addEventListener('touchmove', onDragTouch, { passive: false })
    document.addEventListener('touchend', stopDragTouch, { passive: false })
}

const onDragTouch = (e) => {
    e.preventDefault()
    const touch = e.touches[0]
    position.value = {
        x: touch.clientX - dragOffset.value.x,
        y: touch.clientY - dragOffset.value.y
    }
    clampButton()
}

const stopDragTouch = () => {
    savePosition()
    document.removeEventListener('touchmove', onDragTouch)
    document.removeEventListener('touchend', stopDragTouch)
}

const loading = ref(false)
const inputText = ref('')
const chatBodyRef = ref(null)

// 会话记忆：与 AI 学习助手共用同一份记录，两边内容保持一致
const storedSession = loadAiSession()

if (storedSession.persona) {
    currentPersona.value = storedSession.persona
}

const messages = ref(
    storedSession.messages.length
        ? storedSession.messages.map((item) => ({ role: item.role, content: item.content }))
        : [{ role: 'assistant', content: AI_GREETING }]
)

const persistMessages = () => saveAiSession(messages.value, currentPersona.value)

watch(() => messages.value.length, persistMessages)
watch(currentPersona, persistMessages)

const getHistory = () => {
    const history = []
    const start = Math.max(1, messages.value.length - 10)
    for (let i = start; i < messages.value.length; i++) {
        const msg = messages.value[i]
        if (msg.role !== 'user' && msg.role !== 'assistant') continue
        if (msg.content && (msg.content.includes('出错') || msg.content.includes('错误') || msg.content.includes('AI服务暂时不可用'))) {
            continue
        }
        history.push({
            role: msg.role === 'ai' ? 'assistant' : msg.role,
            content: msg.content || ''
        })
    }
    return history
}

const toggleChat = () => {
    isOpen.value = !isOpen.value
    if (isOpen.value) {
        nextTick(() => {
            scrollToBottom()
        })
    }
}

// ✅ 重写：普通 POST + 前端模拟打字效果
const sendMessage = async () => {
    const text = inputText.value.trim()
    if (!text) {
        ElMessage.warning('请输入问题')
        return
    }

    let finalQuestion = text
    if (postContext && postContext.value && postContext.value.title) {
        const context = `当前帖子标题：${postContext.value.title}\n帖子内容：${postContext.value.content}\n\n用户问题：`
        finalQuestion = context + text
    }

    const history = getHistory()
    messages.value.push({ role: 'user', content: text })
    inputText.value = ''
    scrollToBottom()

    const aiMsgIndex = messages.value.length
    messages.value.push({ role: 'assistant', content: '' })

    loading.value = true

    // 清除上一次的打字定时器，防止重叠
    if (typeTimer) {
        clearInterval(typeTimer)
        typeTimer = null
    }

    try {
        const res = await aiChat({
            question: finalQuestion,   // ✅ 把帖子上下文一起传给后端
            history: history,
            persona: currentPersona.value
        })

        // 兼容不同响应格式（字符串 / Result对象 / Axios响应）
        let fullAnswer = ''
        if (typeof res === 'string') {
            fullAnswer = res
        } else if (res?.data?.data) {
            fullAnswer = res.data.data
        } else if (res?.data) {
            fullAnswer = res.data
        } else {
            fullAnswer = '暂无回复'
        }

        let displayed = ''
        // 根据内容长度自动调整打字速度，总时长约 2 秒，每字最少 15ms
        const speed = Math.max(15, Math.min(50, 2000 / fullAnswer.length))

        typeTimer = setInterval(() => {
            if (displayed.length < fullAnswer.length) {
                displayed += fullAnswer[displayed.length]
                messages.value[aiMsgIndex].content = displayed
                scrollToBottom()
            } else {
                clearInterval(typeTimer)
                typeTimer = null
                loading.value = false
                persistMessages()
            }
        }, speed)

    } catch (error) {
        loading.value = false
        const message = resolveErrorText(error)
        ElMessage.error(message)
        if (!messages.value[aiMsgIndex].content) {
            messages.value[aiMsgIndex].content = message
        }
        scrollToBottom()
        persistMessages()
    }
}

const resolveErrorText = (error) => {
    const raw = error?.response?.data?.msg || error?.message || ''
    if (!raw || /status code|Network Error|timeout|Failed to fetch/i.test(raw)) {
        return 'AI 服务暂时不可用（后端未连接），请稍后重试'
    }
    return raw
}

const quickSend = (question) => {
    inputText.value = question
    sendMessage()
}

// 新增：AI 回答格式清洗
const fixMarkdownFormat = (text) => {
    if (!text) return ''
    return text
        // 1. 句号/逗号后紧跟【标题】，中间加两个换行（让标题独占一行）
        .replace(/([。，；！？])\s*【/g, '$1\n\n【')
        // 2. 】后紧跟数字序号，中间加两个换行
        .replace(/】\s*(\d+\.)/g, '】\n\n$1')
        // 3. 】后紧跟普通文字，也加换行（防止标题和正文粘在一起）
        .replace(/】\s*([^\n\s【】\d])/g, '】\n\n$1')
        // 4. 序号后面没空格的，补一个空格（1.聚焦 → 1. 聚焦）
        .replace(/(\d+)\.(?=[^\s\d])/g, '$1. ')
        // 5. 多个连续换行合并为两个，避免太散
        .replace(/\n{3,}/g, '\n\n')
}
const renderMarkdown = (content) => {
    if (!content) return ''
    const cleaned = fixMarkdownFormat(content)
    const html = marked.parse(cleaned)
    return DOMPurify.sanitize(html)
}

const scrollToBottom = () => {
    if (chatBodyRef.value) {
        chatBodyRef.value.scrollTop = chatBodyRef.value.scrollHeight
    }
}

watch(messages, () => {
    nextTick(scrollToBottom)
}, { deep: true })
</script>

<style scoped>
.context-badge {
    font-size: 11.5px;
    background: var(--brand-ai-soft);
    color: var(--brand-ai);
    border: 1px solid #e7e1f8;
    padding: 2px 8px;
    border-radius: 999px;
    white-space: nowrap;
}
.ai-assistant {
    position: fixed;
    z-index: 999;
    cursor: grab;
    user-select: none;
    touch-action: none;
}
.ai-assistant:active {
    cursor: grabbing;
}

.ai-float-btn {
    width: 58px;
    height: 58px;
    border-radius: 50%;
    background: var(--brand-ai);
    box-shadow: 0 4px 18px rgba(121, 99, 200, 0.35);
    cursor: pointer;
    display: flex;
    align-items: center;
    justify-content: center;
    position: relative;
    transition: all 0.3s ease;
}
.ai-float-btn:hover {
    transform: scale(1.05);
}
.ai-float-btn.active {
    box-shadow: 0 4px 26px rgba(121, 99, 200, 0.55);
}
.ai-avatar {
    width: 50px;
    height: 50px;
    border-radius: 50%;
    object-fit: contain;
    border: 2px solid #fff;
    animation: float 3s ease-in-out infinite;
    background: #fff;
    pointer-events: none;
}
.ripple {
    position: absolute;
    width: 100%;
    height: 100%;
    border-radius: 50%;
    border: 2px solid rgba(121, 99, 200, 0.28);
    animation: ripple 2s ease-out infinite;
    pointer-events: none;
}
@keyframes ripple {
    0% { transform: scale(0.8); opacity: 1; }
    100% { transform: scale(1.5); opacity: 0; }
}
.status-dot {
    position: absolute;
    bottom: 2px;
    right: 2px;
    width: 14px;
    height: 14px;
    background: #22c55e;
    border-radius: 50%;
    border: 2px solid #fff;
    pointer-events: none;
}
@keyframes float {
    0%, 100% { transform: translateY(0); }
    50% { transform: translateY(-6px); }
}

/* ===== 对话面板 ===== */
.chat-panel {
    position: absolute;
    background: #fff;
    border-radius: 14px;
    box-shadow: 0 12px 36px rgba(17, 24, 39, 0.12);
    display: flex;
    flex-direction: column;
    overflow: hidden;
    border: 1px solid #eef0f2;
    cursor: default;
}

/* ===== 头部 ===== */
.chat-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 0 16px;
    height: 52px;
    background: #fff;
    border-bottom: 1px solid #f3f4f6;
    flex-shrink: 0;
}
.header-left {
    display: flex;
    align-items: center;
    gap: 10px;
}
.header-title {
    font-size: 14.5px;
    font-weight: 600;
    color: #111827;
    white-space: nowrap;
}
.persona-select {
    width: 104px;
}
.persona-select :deep(.el-input__wrapper) {
    background: #f6f7f9;
    border: 1px solid #eef0f2;
    box-shadow: none;
    border-radius: 999px;
}
.persona-select :deep(.el-input__inner) {
    color: #4b5563;
    font-size: 12.5px;
}
.persona-select :deep(.el-input__suffix) {
    color: #9ca3af;
}
.persona-select :deep(.el-select-dropdown__item) {
    font-size: 13px;
}
.close-btn {
    font-size: 18px;
    cursor: pointer;
    color: #9ca3af;
    transition: color 0.2s;
}
.close-btn:hover {
    color: var(--brand-ai);
}

/* ===== 快捷按钮 ===== */
.quick-actions {
    display: flex;
    gap: 8px;
    padding: 10px 14px;
    border-bottom: 1px solid #f3f4f6;
    flex-wrap: wrap;
    flex-shrink: 0;
    background: #fff;
}
.quick-chip {
    font-size: 12.5px;
    color: #4b5563;
    background: #f6f7f9;
    border: 1px solid transparent;
    border-radius: 999px;
    padding: 5px 12px;
    cursor: pointer;
    font-family: inherit;
    transition: all 0.2s;
}
.quick-chip:hover {
    color: #6a54bb;
    background: var(--brand-ai-soft);
    border-color: #e0d9f7;
}

/* ===== 聊天内容 ===== */
.chat-body {
    flex: 1;
    padding: 16px;
    overflow-y: auto;
    background: #fafbfc;
}
.msg-item {
    margin-bottom: 12px;
    display: flex;
}
.msg-item.user {
    justify-content: flex-end;
}
.msg-item.assistant {
    justify-content: flex-start;
}
.bubble {
    max-width: 100%;
    padding: 8px 13px;
    border-radius: 12px;
    font-size: 13.5px;
    line-height: 1.65;
    word-wrap: break-word;
    overflow-wrap: break-word;
    word-break: break-word;
    overflow-x: auto;
}
.bubble pre {
    white-space: pre-wrap;
    word-wrap: break-word;
    max-width: 100%;
    overflow-x: auto;
    background: #f6f8fa;
    padding: 12px;
    border-radius: 6px;
}
.bubble img {
    max-width: 100%;
    height: auto;
}
.bubble code {
    word-break: break-word;
    white-space: pre-wrap;
}
.bubble :deep(p) {
    margin: 0 0 8px;
}
.bubble :deep(p:last-child),
.bubble :deep(ul:last-child),
.bubble :deep(ol:last-child) {
    margin-bottom: 0;
}
.bubble :deep(ul),
.bubble :deep(ol) {
    margin: 6px 0 8px;
    padding-left: 18px;
}
.bubble :deep(li) {
    margin-bottom: 4px;
}
.bubble :deep(li:last-child) {
    margin-bottom: 0;
}
.bubble :deep(strong) {
    color: #111827;
    font-weight: 600;
}
.user .bubble :deep(strong) {
    color: #fff;
}
.bubble :deep(h1),
.bubble :deep(h2),
.bubble :deep(h3) {
    font-size: 13.5px;
    font-weight: 600;
    color: #111827;
    margin: 8px 0 6px;
}
.msg-item.user .bubble {
    background: var(--brand-ai);
    color: #fff;
    border-top-right-radius: 4px;
}
.msg-item.assistant .bubble {
    background: #fff;
    color: #1f2937;
    border: 1px solid #eef0f2;
    border-top-left-radius: 4px;
}
.typing span {
    animation: blink 1.4s infinite both;
}
.typing span:nth-child(2) { animation-delay: 0.2s; }
.typing span:nth-child(3) { animation-delay: 0.4s; }
@keyframes blink {
    0%, 80%, 100% { opacity: 0; }
    40% { opacity: 1; }
}

/* ===== 底部输入 ===== */
.chat-footer {
    padding: 12px 14px;
    border-top: 1px solid #f3f4f6;
    background: #fff;
    flex-shrink: 0;
}
.chat-footer :deep(.el-input__wrapper) {
    border-radius: 999px 0 0 999px;
    background: #f6f7f9;
    box-shadow: none;
    border: 1px solid #eef0f2;
    border-right: none;
}
.chat-footer :deep(.el-input__wrapper.is-focus) {
    background: #fff;
    border-color: var(--brand-ai);
}
.chat-footer :deep(.el-input-group__append) {
    background: var(--brand-ai);
    border: 1px solid var(--brand-ai);
    border-radius: 0 999px 999px 0;
    color: #fff;
    padding: 0 16px;
}
.chat-footer :deep(.el-input-group__append .el-button) {
    color: #fff;
    padding: 0;
}

/* ===== 动画 ===== */
.slide-up-enter-active,
.slide-up-leave-active {
    transition: all 0.3s ease;
}
.slide-up-enter-from,
.slide-up-leave-to {
    opacity: 0;
    transform: translateY(30px) scale(0.9);
}

@media (max-width: 420px) {
    .context-badge {
        display: none;
    }
    .persona-select {
        width: 92px;
    }
}
</style>