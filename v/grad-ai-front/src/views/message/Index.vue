<template>
    <div class="page-container message-page">
        <div class="page-header">
            <h1 class="page-title">消息中心</h1>
            <p class="page-desc">系统通知与私信会话</p>
        </div>

        <div class="msg-toolbar">
            <div class="msg-tabs">
                <button
                    v-for="tab in tabs"
                    :key="tab.key"
                    class="msg-tab"
                    :class="{ active: activeTab === tab.key }"
                    @click="switchTab(tab.key)"
                >{{ tab.label }}</button>
            </div>
            <el-button
                v-if="activeTab !== 'chat' && hasUnread"
                text
                size="small"
                class="read-all-btn"
                @click="handleMarkAllRead"
            >全部标为已读</el-button>
        </div>

        <div class="panel msg-panel">
            <template v-if="activeTab === 'chat'">
                <div
                    v-for="item in chatList"
                    :key="item.id"
                    class="msg-item"
                    @click="goToChat(item)"
                >
                    <el-avatar :size="42" :src="item.avatar || undefined" class="msg-avatar">
                        {{ (item.nickname || '友').charAt(0) }}
                    </el-avatar>
                    <div class="msg-body">
                        <div class="msg-top">
                            <span class="msg-name">{{ item.nickname || '未命名用户' }}</span>
                            <span class="msg-time">{{ formatTime(item.lastTime) }}</span>
                        </div>
                        <div class="msg-text">{{ item.lastContent || '暂无消息' }}</div>
                    </div>
                    <span v-if="item.unreadCount > 0" class="msg-badge">{{ item.unreadCount }}</span>
                </div>
                <el-empty v-if="!chatList.length" description="暂无私信" :image-size="82" />
            </template>

            <template v-else>
                <div v-for="item in messageList" :key="item.id" class="msg-item" @click="handleReadMessage(item)">
                    <el-avatar :size="42" class="msg-avatar system-avatar">
                        {{ (item.fromNickname || '系').charAt(0) }}
                    </el-avatar>
                    <div class="msg-body">
                        <div class="msg-top">
                            <span class="msg-name">{{ item.fromNickname || '系统消息' }}</span>
                            <span class="msg-time">{{ formatTime(item.createTime) }}</span>
                        </div>
                        <div class="msg-text">{{ item.content }}</div>
                    </div>
                    <span v-if="item.isRead === 0" class="unread-dot"></span>
                </div>
                <el-empty
                    v-if="!messageList.length"
                    :description="activeTab === 'unread' ? '暂无未读消息' : '暂无消息'"
                    :image-size="82"
                />
            </template>
        </div>
    </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getMessageList, markAllMessagesRead, markMessageRead } from '@/api/message'
import { getChatList } from '@/api/chat'
import { formatTime } from '@/utils/format'

const router = useRouter()

const tabs = [
    { key: 'all', label: '全部' },
    { key: 'chat', label: '私信' },
    { key: 'unread', label: '未读' }
]

const activeTab = ref('all')
const messageList = ref([])
const chatList = ref([])
const hasUnread = computed(() => messageList.value.some((item) => item.isRead === 0))

const loadMessages = async () => {
    try {
        const res = await getMessageList({ type: activeTab.value })
        messageList.value = res.data || []
    } catch {
        messageList.value = []
    }
}

const loadChatList = async () => {
    try {
        const res = await getChatList()
        chatList.value = res.data || []
    } catch {
        chatList.value = []
    }
}

const switchTab = (tab) => {
    if (activeTab.value === tab) return
    activeTab.value = tab
    if (tab === 'chat') loadChatList()
    else loadMessages()
}

const goToChat = (item) => {
    router.push({ path: '/chat', query: { to: item.id } })
}

const handleReadMessage = async (item) => {
    if (item.isRead !== 0) return
    try {
        await markMessageRead(item.id)
        item.isRead = 1
        if (activeTab.value === 'unread') {
            messageList.value = messageList.value.filter((msg) => msg.id !== item.id)
        }
    } catch {
        // 错误提示已由请求拦截器统一处理
    }
}

const handleMarkAllRead = async () => {
    try {
        const res = await markAllMessagesRead()
        ElMessage.success(res.data || '已全部标记为已读')
        if (activeTab.value === 'unread') {
            messageList.value = []
        } else {
            messageList.value.forEach((item) => { item.isRead = 1 })
        }
    } catch {
        // 错误提示已由请求拦截器统一处理
    }
}

onMounted(loadMessages)
</script>

<style scoped>
.message-page {
    max-width: 820px;
}
.msg-toolbar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    margin-bottom: 14px;
}
.msg-tabs {
    display: inline-flex;
    background: var(--c-bg-panel);
    border: 1px solid var(--c-border);
    border-radius: 999px;
    padding: 3px;
}
.msg-tab {
    border: none;
    background: transparent;
    font-size: 13.5px;
    color: var(--c-text-2);
    padding: 6px 18px;
    border-radius: 999px;
    cursor: pointer;
    font-family: inherit;
    transition: background 0.2s, color 0.2s;
}
.msg-tab.active {
    background: var(--brand-primary);
    color: #fff;
    font-weight: 500;
}
.msg-panel {
    padding: 6px 18px;
}
.msg-item {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 14px 0;
    border-bottom: 1px solid #f5f6f7;
    cursor: pointer;
    transition: background 0.2s;
}
.msg-item:last-child {
    border-bottom: none;
}
.msg-item:hover {
    background: var(--c-bg-soft);
}
.msg-avatar {
    flex-shrink: 0;
    background: var(--brand-primary-soft);
    color: var(--brand-primary);
    font-weight: 600;
}
.system-avatar {
    background: var(--c-bg-soft);
    color: var(--c-text-2);
}
.msg-body {
    flex: 1;
    min-width: 0;
}
.msg-top {
    display: flex;
    align-items: baseline;
    justify-content: space-between;
    gap: 12px;
    margin-bottom: 5px;
}
.msg-name {
    font-size: 14px;
    font-weight: 500;
    color: var(--c-text-1);
}
.msg-time {
    font-size: 12px;
    color: var(--c-text-3);
    flex-shrink: 0;
}
.msg-text {
    font-size: 13px;
    color: var(--c-text-2);
    line-height: 1.5;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
}
.msg-badge {
    flex-shrink: 0;
    min-width: 20px;
    height: 20px;
    padding: 0 6px;
    border-radius: 999px;
    background: var(--c-danger);
    color: #fff;
    font-size: 11.5px;
    display: inline-flex;
    align-items: center;
    justify-content: center;
}
.unread-dot {
    width: 8px;
    height: 8px;
    border-radius: 50%;
    background: var(--c-danger);
    flex-shrink: 0;
}
</style>
