<template>
    <div class="page-container ai-page">
        <div class="page-header ai-header">
            <div>
                <h1 class="page-title">AI 学习助手</h1>
                <p class="page-desc">选择场景后提问，AI 会给出更针对性的建议</p>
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
                >{{ p.label }}</span>
            </div>

            <div class="chat-window" ref="chatRef">
                <div
                    v-for="item in chatList"
                    :key="item.id"
                    class="msg-row"
                    :class="item.role"
                >
                    <div v-if="item.role === 'ai'" class="msg-avatar">AI</div>
                    <div class="bubble">
                        <div
                            v-if="item.role === 'ai' && item.done"
                            class="md"
                            v-html="renderMarkdown(item.content)"
                        ></div>
                        <template v-else>{{ item.content }}</template>
                    </div>
                </div>

                <div v-if="loading" class="msg-row ai">
                    <div class="msg-avatar">AI</div>
                    <div class="bubble typing">思考中<span>.</span><span>.</span><span>.</span></div>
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
import { nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { marked } from 'marked'
import DOMPurify from 'dompurify'
import { aiChat } from '@/api/ai'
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
const typing = ref(false)
const currentPersona = ref('employment')

let typeTimer = null
let msgId = 0

const personas = [
    { key: '', label: '通用问答' },
    { key: 'employment', label: '就业建议' },
    { key: 'postgraduate', label: '考研经验' },
    { key: 'civil', label: '考公备考' },
    { key: 'job', label: '求职感悟' }
]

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

watch(() => chatList.value.length, persistChat)
watch(currentPersona, persistChat)

// 悬浮助手在同一个页面上发消息时，这里同步更新
let unsubscribeSession = null
onMounted(() => {
    unsubscribeSession = subscribeAiSession((session) => {
        if (loading.value || typing.value) return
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

const stopTyping = () => {
    if (typeTimer) {
        clearInterval(typeTimer)
        typeTimer = null
    }
    typing.value = false
}

const resetChat = () => {
    stopTyping()
    loading.value = false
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
    loading.value = true
    scrollToBottom()

    try {
        const res = await aiChat({
            question: text,
            history,
            persona: currentPersona.value
        })
        const fullAnswer = res?.data || '抱歉，AI 没有返回内容，请稍后再试'

        const aiMsg = { id: msgId++, role: 'ai', content: '', done: false }
        chatList.value.push(aiMsg)
        loading.value = false
        typing.value = true

        let index = 0
        const step = fullAnswer.length > 400 ? 3 : 1
        typeTimer = setInterval(() => {
            if (index < fullAnswer.length) {
                const msg = chatList.value.find((item) => item.id === aiMsg.id)
                if (msg) msg.content = fullAnswer.slice(0, index + step)
                index += step
                scrollToBottom()
            } else {
                const msg = chatList.value.find((item) => item.id === aiMsg.id)
                if (msg) msg.done = true
                stopTyping()
                persistChat()
            }
        }, 18)
    } catch (error) {
        loading.value = false
        chatList.value.push({
            id: msgId++,
            role: 'ai',
            content: resolveErrorText(error),
            done: true
        })
        scrollToBottom()
    }
}

onBeforeUnmount(() => {
    stopTyping()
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
    border: 1px solid #e5e7eb;
    background: #fff;
    color: #4b5563;
    font-size: 13px;
    padding: 7px 14px;
    border-radius: 999px;
    cursor: pointer;
    font-family: inherit;
    transition: all 0.2s;
}
.ghost-btn:hover {
    border-color: #d8d1f2;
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
    border-bottom: 1px solid #f3f4f6;
    overflow-x: auto;
    flex-shrink: 0;
}
.scenario-chip {
    padding: 5px 14px;
    border-radius: 999px;
    font-size: 13px;
    color: #4b5563;
    background: #f6f7f9;
    border: 1px solid transparent;
    cursor: pointer;
    white-space: nowrap;
    transition: all 0.2s;
}
.scenario-chip:hover {
    color: var(--brand-ai);
    border-color: #d8d1f2;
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
    background: var(--brand-ai-soft);
    color: var(--brand-ai);
    font-size: 12px;
    font-weight: 600;
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
}
.bubble {
    padding: 10px 14px;
    border-radius: 12px;
    font-size: 14px;
    line-height: 1.7;
    white-space: normal;
    word-break: break-word;
    overflow-wrap: anywhere;
}
.user .bubble {
    background: var(--brand-ai);
    color: #fff;
    white-space: pre-wrap;
    border-top-right-radius: 4px;
}
.ai .bubble {
    background: #fafbfc;
    color: #1f2937;
    border: 1px solid #eef0f2;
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
    color: #111827;
    font-weight: 600;
}
.bubble :deep(h1),
.bubble :deep(h2),
.bubble :deep(h3) {
    font-size: 14px;
    font-weight: 600;
    color: #111827;
    margin: 8px 0 6px;
}
.bubble :deep(code) {
    background: #f3f4f6;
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

.input-bar {
    display: flex;
    gap: 10px;
    padding: 12px 16px;
    border-top: 1px solid #f3f4f6;
    background: #fff;
    flex-shrink: 0;
}
.input-bar .el-input {
    flex: 1;
}
.input-bar :deep(.el-input__wrapper) {
    border-radius: 999px;
    background: #f6f7f9;
    box-shadow: none;
    border: 1px solid #eef0f2;
}
.input-bar :deep(.el-input__wrapper.is-focus) {
    background: #fff;
    border-color: var(--brand-ai);
    box-shadow: 0 0 0 1px var(--brand-ai) inset;
}
.input-bar :deep(.el-button) {
    border-radius: 999px;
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
