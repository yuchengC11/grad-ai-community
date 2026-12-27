<template>
    <div class="chat-page">
        <div class="chat-shell">
            <aside class="panel chat-sidebar">
                <div class="sidebar-head">
                    <h2>消息</h2>
                </div>
                <div class="search-user">
                    <el-input
                        v-model="searchKeyword"
                        placeholder="搜索用户"
                        clearable
                        @keyup.enter="searchUser"
                    >
                        <template #prefix>
                            <el-icon><Search /></el-icon>
                        </template>
                    </el-input>
                </div>
                <div class="contact-list">
                    <div
                        v-for="contact in contactList"
                        :key="contact.id"
                        class="contact-item"
                        :class="{ active: currentContact && currentContact.id === contact.id }"
                        @click="selectContact(contact)"
                    >
                        <el-avatar :size="34" :src="contact.avatar || undefined" class="contact-avatar">
                            {{ (contact.nickname || '友').charAt(0) }}
                        </el-avatar>
                        <span class="contact-name">{{ contact.nickname || '未命名用户' }}</span>
                        <span v-if="contact.unreadCount" class="unread-pill">{{ contact.unreadCount }}</span>
                    </div>
                    <el-empty v-if="!contactList.length && !loading" description="暂无联系人" :image-size="72" />
                </div>
            </aside>

            <main v-if="currentContact" class="panel chat-main">
                <header class="chat-header">
                    <div class="header-left" @click="goToProfile">
                        <el-avatar :size="32" :src="currentContact.avatar || undefined" class="contact-avatar">
                            {{ (currentContact.nickname || '友').charAt(0) }}
                        </el-avatar>
                        <span class="contact-name">{{ currentContact.nickname }}</span>
                    </div>
                    <el-button text size="small" @click="goToProfile">查看主页</el-button>
                </header>

                <div class="messages" ref="messagesRef">
                    <div
                        v-for="msg in messages"
                        :key="msg.id"
                        class="msg"
                        :class="Number(msg.fromUserId) === currentUserId ? 'self' : 'other'"
                    >
                        <div class="bubble">{{ msg.content }}</div>
                        <div class="time">{{ formatTime(msg.createTime) }}</div>
                    </div>
                    <div v-if="loadingMessages" class="loading-text">加载消息中…</div>
                    <el-empty
                        v-if="!messages.length && !loadingMessages"
                        description="还没有消息，打个招呼吧"
                        :image-size="82"
                    />
                </div>

                <div class="input-area">
                    <el-input
                        v-model="inputText"
                        placeholder="输入消息，回车发送"
                        maxlength="500"
                        @keyup.enter="sendMessage"
                    />
                    <el-button type="primary" :loading="sending" @click="sendMessage">发送</el-button>
                </div>
            </main>

            <main v-else class="panel chat-main empty-chat">
                <el-empty description="选择联系人或搜索用户开始聊天" />
            </main>
        </div>
    </div>
</template>

<script setup>
import { nextTick, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import { getChatList, getConversation, markAsRead, sendMessage as sendMsg } from '@/api/chat'
import { getUserById, searchUsers } from '@/api/user'
import { formatTime } from '@/utils/format'

const route = useRoute()
const router = useRouter()

const currentUserId = Number(localStorage.getItem('userId')) || 0

const contactList = ref([])
const currentContact = ref(null)
const messages = ref([])
const inputText = ref('')
const messagesRef = ref(null)
const loading = ref(false)
const loadingMessages = ref(false)
const sending = ref(false)
const searchKeyword = ref('')

const goToProfile = () => {
    if (currentContact.value?.id) {
        router.push(`/user/${currentContact.value.id}`)
    } else {
        ElMessage.warning('用户信息不完整')
    }
}

const loadContacts = async () => {
    loading.value = true
    try {
        const res = await getChatList()
        contactList.value = res.data || []
    } catch {
        ElMessage.error('加载联系人失败')
    } finally {
        loading.value = false
    }
}

const selectContact = async (contact) => {
    if (!contact?.id) {
        ElMessage.warning('联系人信息无效')
        return
    }
    currentContact.value = contact
    await markAsRead(contact.id)
    await loadMessages()
    const item = contactList.value.find((c) => c.id === contact.id)
    if (item) item.unreadCount = 0
}

const loadMessages = async () => {
    if (!currentContact.value) return
    loadingMessages.value = true
    try {
        const res = await getConversation(currentContact.value.id, { pageNum: 1, pageSize: 50 })
        messages.value = (res.data?.records || []).sort(
            (a, b) => new Date(a.createTime) - new Date(b.createTime)
        )
        nextTick(() => {
            if (messagesRef.value) messagesRef.value.scrollTop = messagesRef.value.scrollHeight
        })
    } catch {
        ElMessage.error('加载消息失败')
    } finally {
        loadingMessages.value = false
    }
}

const sendMessage = async () => {
    const text = inputText.value.trim()
    if (!text || !currentContact.value) return
    sending.value = true
    try {
        await sendMsg({ toUserId: currentContact.value.id, content: text })
        inputText.value = ''
        messages.value.push({
            fromUserId: currentUserId,
            content: text,
            createTime: new Date().toISOString()
        })
        const item = contactList.value.find((c) => c.id === currentContact.value.id)
        if (item) {
            item.lastContent = text
            item.lastTime = new Date().toISOString()
        }
        nextTick(() => {
            if (messagesRef.value) messagesRef.value.scrollTop = messagesRef.value.scrollHeight
        })
    } catch (e) {
        ElMessage.error(e.message || '发送失败')
    } finally {
        sending.value = false
    }
}

const searchUser = async () => {
    const keyword = searchKeyword.value.trim()
    if (!keyword) {
        await loadContacts()
        return
    }
    try {
        const res = await searchUsers(keyword)
        const users = res.data || []
        if (!users.length) {
            ElMessage.info('未找到用户')
            return
        }
        const existingIds = contactList.value.map((c) => c.id)
        for (const user of users) {
            if (!existingIds.includes(user.id)) contactList.value.unshift(user)
        }
        selectContact(users[0])
    } catch {
        ElMessage.error('搜索失败')
    }
}

const initFromQuery = async () => {
    const to = route.query.to
    if (!to) return
    try {
        const res = await getUserById(to)
        const user = res.data
        if (!user?.id) {
            ElMessage.error('用户不存在')
            return
        }
        if (!contactList.value.find((c) => c.id === user.id)) {
            contactList.value.unshift(user)
        }
        await selectContact(user)
    } catch {
        ElMessage.error('用户不存在')
    }
}

watch(
    () => route.query.to,
    (value) => {
        if (value) initFromQuery()
    }
)

onMounted(async () => {
    await loadContacts()
    await initFromQuery()
})
</script>

<style scoped>
.chat-page {
    background: var(--c-bg-soft);
}
.chat-shell {
    max-width: 1120px;
    margin: 0 auto;
    padding: 16px 20px;
    height: calc(100vh - 60px);
    display: flex;
    gap: 14px;
}

.chat-sidebar {
    width: 268px;
    flex-shrink: 0;
    display: flex;
    flex-direction: column;
    overflow: hidden;
}
.sidebar-head {
    padding: 16px 16px 10px;
}
.sidebar-head h2 {
    font-size: 16px;
    font-weight: 600;
    color: var(--c-text-1);
}
.search-user {
    padding: 0 12px 10px;
}
.search-user :deep(.el-input__wrapper) {
    border-radius: 999px;
    background: var(--c-bg-soft);
    box-shadow: none;
    border: 1px solid var(--c-border);
}
.contact-list {
    flex: 1;
    overflow-y: auto;
    padding: 0 8px 10px;
}
.contact-item {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 9px 10px;
    border-radius: 10px;
    cursor: pointer;
    transition: background 0.2s;
}
.contact-item:hover {
    background: var(--c-bg-soft);
}
.contact-item.active {
    background: var(--brand-primary-soft);
}
.contact-avatar {
    flex-shrink: 0;
    background: var(--brand-primary-soft);
    color: var(--brand-primary);
    font-weight: 600;
    font-size: 13px;
}
.contact-name {
    flex: 1;
    min-width: 0;
    font-size: 13.5px;
    color: var(--c-text-1);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
}
.contact-item.active .contact-name {
    color: var(--brand-primary);
    font-weight: 500;
}
.unread-pill {
    min-width: 18px;
    height: 18px;
    padding: 0 5px;
    border-radius: 999px;
    background: var(--c-danger);
    color: #fff;
    font-size: 11px;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
}

.chat-main {
    flex: 1;
    display: flex;
    flex-direction: column;
    min-width: 0;
    overflow: hidden;
}
.empty-chat {
    align-items: center;
    justify-content: center;
}
.chat-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 12px 18px;
    border-bottom: 1px solid var(--c-bg-soft);
    flex-shrink: 0;
}
.header-left {
    display: flex;
    align-items: center;
    gap: 10px;
    cursor: pointer;
}
.header-left .contact-name {
    font-weight: 600;
    color: var(--c-text-1);
    flex: none;
}
.messages {
    flex: 1;
    padding: 18px;
    overflow-y: auto;
    display: flex;
    flex-direction: column;
    background: var(--c-bg-soft);
}
.msg {
    display: flex;
    flex-direction: column;
    max-width: 72%;
    margin-bottom: 14px;
}
.msg.self {
    align-self: flex-end;
    align-items: flex-end;
}
.msg.other {
    align-self: flex-start;
}
.bubble {
    padding: 10px 15px;
    border-radius: var(--radius-m);
    font-size: 14px;
    line-height: 1.65;
    word-break: break-word;
    box-shadow: var(--shadow-1);
}
.msg.self .bubble {
    background: var(--brand-primary-grad);
    color: #fff;
    border-bottom-right-radius: 4px;
    box-shadow: 0 4px 14px rgba(46, 124, 230, 0.22);
}
.msg.other .bubble {
    background: var(--c-bg-panel);
    color: var(--c-text-1);
    border: 1px solid var(--c-border);
    border-bottom-left-radius: 4px;
}
.time {
    margin-top: 4px;
    padding: 0 4px;
    font-size: 11.5px;
    color: var(--c-text-3);
}
.input-area {
    display: flex;
    gap: 10px;
    padding: 12px 16px;
    border-top: 1px solid var(--c-bg-soft);
    background: var(--c-bg-panel);
    flex-shrink: 0;
}
.input-area .el-input {
    flex: 1;
}
.input-area :deep(.el-input__wrapper) {
    border-radius: 999px;
    background: var(--c-bg-soft);
    box-shadow: none;
    border: 1px solid var(--c-border);
}
.loading-text {
    text-align: center;
    color: var(--c-text-3);
    font-size: 13px;
    padding: 16px;
}

@media (max-width: 760px) {
    .chat-shell {
        height: auto;
        flex-direction: column;
        padding: 12px;
    }
    .chat-sidebar {
        width: 100%;
        max-height: 240px;
    }
    .chat-main {
        height: 60vh;
    }
}
</style>
