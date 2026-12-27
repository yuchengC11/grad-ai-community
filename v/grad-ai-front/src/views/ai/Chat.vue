<template>
    <div class="page-container ai-page">
        <div class="page-header ai-header">
            <div>
                <h1 class="page-title">芽芽 · AI 学习助手</h1>
                <p class="page-desc">我是芽芽，住在这个社区的毕业班小精灵。选择场景后提问，我会给出更针对性的建议</p>
            </div>
            <button class="ghost-btn" @click="resetChat">清空对话</button>
        </div>

        <div class="panel ai-panel">
            <div class="scenario-bar">
                <span
                    v-for="p in personas"
                    :key="p.key"
                    class="scenario-chip"
                    :class="{ active: currentPersona === p.key }"
                    @click="currentPersona = p.key"
                >{{ p.emoji }} {{ p.label }}</span>
            </div>

            <div class="chat-window" ref="chatRef">
                <div
                    v-for="item in chatList"
                    :key="item.id"
                    class="msg-row"
                    :class="item.role"
                >
                    <template v-if="item.role !== 'ai' || item.content || item.done">
                        <div v-if="item.role === 'ai'" class="msg-avatar">芽</div>
                        <div class="bubble">
                            <div
                                v-if="item.role === 'ai' && item.done"
                                class="md"
                                v-html="renderMarkdown(item.content)"
                            ></div>
                            <template v-else>{{ item.content }}</template>
                        </div>
                    </template>
                </div>

                <div v-if="loading && !streamingStarted" class="msg-row ai">
                    <div class="msg-avatar">芽</div>
                    <div class="bubble typing">思考中<span>.</span><span>.</span><span>.</span></div>
                </div>

                <div v-if="chatList.length <= 1" class="quick-questions">
                    <span class="quick-label">试试这样问：</span>
                    <span
                        v-for="q in quickQuestions"
                        :key="q"
                        class="quick-chip"
                        @click="askQuick(q)"
                    >{{ q }}</span>
                </div>
            </div>

            <div class="input-bar">
                <el-input
                    v-model="inputText"
                    placeholder="输入你的问题，回车发送"
                    maxlength="500"
                    :disabled="loading"
                    @keyup.enter="send"
                />
                <el-button
                    type="primary"
                    :loading="loading"
                    :disabled="!inputText.trim()"
                    @click="send"
                >发送</el-button>
            </div>
        </div>
    </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { marked } from 'marked'
import DOMPurify from 'dompurify'
import { aiChatStream } from '@/api/ai'
import { AI_GREETING, loadAiSession, saveAiSession, subscribeAiSession } from '@/utils/aiSession'

marked.setOptions({ breaks: true, gfm: true })

// Markdown 已渲染成 HTML，去掉块级标签之间的空白换行，避免段落之间出现大片空白；
// 代码块内部的换行不受影响
const renderMarkdown = (text) => {
    const html = marked.parse(text || '')
    return DOMPurify.sanitize(String(html).replace(/>\s*\n\s*</g, '><'))
}

const chatRef = ref(null)
const inputText = ref('')
const loading = ref(false)
const currentPersona = ref('employment')

let msgId = 0
// 流式请求的中断控制器：清空对话或离开页面时主动断开
let streamController = null

const personas = [
    { key: '', label: '通用问答', emoji: '💬' },
    { key: 'employment', label: '就业建议', emoji: '💼' },
    { key: 'postgraduate', label: '考研经验', emoji: '📚' },
    { key: 'civil', label: '考公备考', emoji: '🏛️' },
    { key: 'job', label: '求职感悟', emoji: '🌱' }
]

// 首次进入时的示例问题，降低提问门槛
const quickQuestions = [
    '帮我修改一段简历自我评价',
    '考研 408 如何安排 6 个月复习计划',
    '公务员行测怎么提分',
    '第一份工作如何选择 Offer'
]
const askQuick = (question) => {
    if (loading.value) return
    inputText.value = question
    send()
}

// 与悬浮助手共用同一份会话记录
const storedChat = loadAiSession()
if (storedChat.persona) currentPersona.value = storedChat.persona

const chatList = ref(
    storedChat.messages.length
        ? storedChat.messages.map((item) => ({
            id: msgId++,
            role: item.role === 'assistant' ? 'ai' : item.role,
            content: item.content,
            done: true
        }))
        : [{ id: msgId++, role: 'ai', content: AI_GREETING, done: true }]
)

const persistChat = () => {
    saveAiSession(
        chatList.value.map((item) => ({ role: item.role, content: item.content })),
        currentPersona.value
    )
}

// 最后一条 AI 消息已开始流入内容时，隐藏"思考中"占位
const streamingStarted = computed(() => {
    const last = chatList.value[chatList.value.length - 1]
    return !!last && last.role === 'ai' && !last.done && !!last.content
})

watch(() => chatList.value.length, persistChat)
watch(currentPersona, persistChat)

// 悬浮助手在同一个页面上发消息时，这里同步更新
let unsubscribeSession = null
onMounted(() => {
    unsubscribeSession = subscribeAiSession((session) => {
        if (loading.value) return
        const incoming = session.messages || []
        if (!incoming.length) return
        const current = chatList.value
        const sameContent = incoming.length === current.length
            && incoming.every((item, index) => item.content === current[index].content)
        if (sameContent) return
        chatList.value = incoming.map((item) => ({
            id: msgId++,
            role: item.role === 'assistant' ? 'ai' : item.role,
            content: item.content,
            done: true
        }))
        if (session.persona !== currentPersona.value) {
            currentPersona.value = session.persona || ''
        }
        scrollToBottom()
    })
})

const scrollToBottom = () => {
    nextTick(() => {
        if (chatRef.value) chatRef.value.scrollTop = chatRef.value.scrollHeight
    })
}

const stopStream = () => {
    if (streamController) {
        streamController.abort()
        streamController = null
    }
    loading.value = false
}

const resetChat = () => {
    stopStream()
    inputText.value = ''
    chatList.value = [{ id: msgId++, role: 'ai', content: AI_GREETING, done: true }]
    persistChat()
}

const resolveErrorText = (error) => {
    const raw = error?.response?.data?.msg || error?.message || ''
    if (!raw || /status code|Network Error|timeout|Failed to fetch/i.test(raw)) {
        return 'AI 服务暂时不可用（后端未连接），请稍后重试'
    }
    return raw
}

const buildHistory = () => {
    return chatList.value
        .slice(-10)
        .filter((item) => item.content)
        .map((item) => ({
            role: item.role === 'ai' ? 'assistant' : 'user',
            content: item.content
        }))
}

const send = async () => {
    const text = inputText.value.trim()
    if (!text || loading.value) return

    const history = buildHistory()
    chatList.value.push({ id: msgId++, role: 'user', content: text })
    inputText.value = ''

    // 先占一个空气泡，流式分片到达后逐字往里填
    const aiMsg = { id: msgId++, role: 'ai', content: '', done: false }
    chatList.value.push(aiMsg)
    loading.value = true
    scrollToBottom()

    streamController = new AbortController()
    try {
        await aiChatStream(
            { question: text, history, persona: currentPersona.value },
            {
                signal: streamController.signal,
                onChunk: (fullText) => {
                    const msg = chatList.value.find((item) => item.id === aiMsg.id)
                    if (msg) msg.content = fullText
                    scrollToBottom()
                }
            }
        )
        const msg = chatList.value.find((item) => item.id === aiMsg.id)
        if (msg) {
            msg.content = msg.content || '芽芽没有返回内容，请稍后再试'
            msg.done = true
        }
    } catch (error) {
        // 用户主动中断（清空对话/离开页面）不算错误
        if (error?.name === 'AbortError') return
        const msg = chatList.value.find((item) => item.id === aiMsg.id)
        if (msg) {
            msg.content = msg.content || resolveErrorText(error)
            msg.done = true
        }
    } finally {
        streamController = null
        loading.value = false
        persistChat()
        scrollToBottom()
    }
}

onBeforeUnmount(() => {
    stopStream()
    unsubscribeSession?.()
    persistChat()
})
</script>

<style scoped>
.ai-page {
    max-width: 880px;
}
.ai-header {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 16px;
}
.ghost-btn {
    border: 1px solid var(--c-border);
    background: var(--c-bg-panel);
    color: var(--c-text-2);
    font-size: var(--text-sm);
    padding: 7px 14px;
    border-radius: var(--radius-pill);
    cursor: pointer;
    font-family: inherit;
    transition: all var(--dur) var(--ease);
}
.ghost-btn:hover {
    border-color: var(--brand-ai);
    color: var(--brand-ai);
    background: var(--brand-ai-soft);
}

.ai-panel {
    display: flex;
    flex-direction: column;
    height: calc(100vh - 220px);
    min-height: 440px;
    overflow: hidden;
}

.scenario-bar {
    display: flex;
    gap: 8px;
    padding: 14px 18px;
    border-bottom: 1px solid var(--c-border);
    overflow-x: auto;
    flex-shrink: 0;
}
.scenario-chip {
    padding: 5px 14px;
    border-radius: var(--radius-pill);
    font-size: var(--text-sm);
    color: var(--c-text-2);
    background: var(--c-bg-soft);
    border: 1px solid transparent;
    cursor: pointer;
    white-space: nowrap;
    transition: all var(--dur) var(--ease);
}
.scenario-chip:hover {
    color: var(--brand-ai);
    border-color: var(--brand-ai);
}
.scenario-chip.active {
    background: var(--brand-ai-soft);
    border-color: var(--brand-ai);
    color: var(--brand-ai);
    font-weight: 500;
}

.chat-window {
    flex: 1;
    overflow-y: auto;
    padding: 18px;
    display: flex;
    flex-direction: column;
    gap: 14px;
}
.msg-row {
    display: flex;
    align-items: flex-start;
    gap: 10px;
    max-width: 78%;
}
.msg-row.ai {
    max-width: 74%;
}
.msg-row.user {
    align-self: flex-end;
    max-width: 80%;
    flex-direction: row-reverse;
}
.msg-avatar {
    width: 32px;
    height: 32px;
    border-radius: 50%;
    background: var(--brand-ai-grad);
    color: #fff;
    font-size: 12px;
    font-weight: 600;
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
    box-shadow: var(--shadow-1);
}
.bubble {
    padding: 10px 14px;
    border-radius: var(--radius-m);
    font-size: var(--text-md);
    line-height: 1.7;
    white-space: normal;
    word-break: break-word;
    overflow-wrap: anywhere;
    box-shadow: var(--shadow-1);
}
.user .bubble {
    background: var(--brand-primary-grad);
    color: #fff;
    white-space: pre-wrap;
    border-top-right-radius: 4px;
}
.ai .bubble {
    background: linear-gradient(135deg, var(--brand-ai-soft) 0%, var(--c-bg-panel) 100%);
    color: var(--c-text-1);
    border: 1px solid var(--c-border);
    border-top-left-radius: 4px;
}
.bubble :deep(p) {
    margin: 0 0 6px;
}
.bubble :deep(p:last-child),
.bubble :deep(ul:last-child),
.bubble :deep(ol:last-child) {
    margin-bottom: 0;
}
.bubble :deep(ul),
.bubble :deep(ol) {
    margin: 4px 0 6px;
    padding-left: 18px;
}
.bubble :deep(li) {
    margin-bottom: 2px;
}
.bubble :deep(li:last-child) {
    margin-bottom: 0;
}
.bubble :deep(strong) {
    color: inherit;
    font-weight: 600;
}
.bubble :deep(h1),
.bubble :deep(h2),
.bubble :deep(h3) {
    font-size: var(--text-md);
    font-weight: 600;
    color: inherit;
    margin: 8px 0 6px;
}
.bubble :deep(code) {
    background: color-mix(in srgb, var(--brand-primary) 9%, var(--c-bg-soft));
    padding: 1px 5px;
    border-radius: 4px;
    font-size: 12.5px;
}
.typing span {
    animation: blink 1.2s infinite;
}
.typing span:nth-child(2) {
    animation-delay: 0.2s;
}
.typing span:nth-child(3) {
    animation-delay: 0.4s;
}
@keyframes blink {
    0%, 100% { opacity: 0.25; }
    50% { opacity: 1; }
}

.quick-questions {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;
    padding: 2px 42px 6px;
}
.quick-label {
    font-size: var(--text-xs);
    color: var(--c-text-3);
}
.quick-chip {
    font-size: var(--text-sm);
    color: var(--brand-ai);
    background: var(--brand-ai-soft);
    border: 1px solid transparent;
    border-radius: var(--radius-pill);
    padding: 5px 13px;
    cursor: pointer;
    transition: border-color var(--dur) var(--ease), transform var(--dur) var(--ease);
}
.quick-chip:hover {
    border-color: var(--brand-ai);
    transform: translateY(-1px);
}

.input-bar {
    display: flex;
    gap: 10px;
    padding: 12px 16px;
    border-top: 1px solid var(--c-border);
    /* 毛玻璃粘底输入栏 */
    background: color-mix(in srgb, var(--c-bg-panel) 88%, transparent);
    backdrop-filter: blur(10px);
    -webkit-backdrop-filter: blur(10px);
    flex-shrink: 0;
}
.input-bar .el-input {
    flex: 1;
}
.input-bar :deep(.el-input__wrapper) {
    border-radius: var(--radius-pill);
    background: var(--c-bg-soft);
    box-shadow: none;
    border: 1px solid var(--c-border);
    transition: background var(--dur) var(--ease), border-color var(--dur) var(--ease);
}
.input-bar :deep(.el-input__wrapper.is-focus) {
    background: var(--c-bg-panel);
    border-color: var(--brand-ai);
    box-shadow: 0 0 0 1px var(--brand-ai) inset;
}
.input-bar :deep(.el-button) {
    border-radius: var(--radius-pill);
    padding: 0 22px;
}

@media (max-width: 760px) {
    .ai-panel {
        height: calc(100vh - 200px);
    }
    .msg-row {
        max-width: 92%;
    }
}
</style>
