<template>
    <div class="main-layout">
        <header class="top-nav">
            <div class="nav-inner">
                <div class="brand" @click="goHome">
                    <span class="brand-mark">
                        <el-icon><School /></el-icon>
                    </span>
                    <span class="brand-name">GradAI</span>
                </div>

                <div class="nav-search">
                    <el-input
                        v-model="searchKeyword"
                        placeholder="搜索经验、话题"
                        clearable
                        @keyup.enter="handleSearch"
                    >
                        <template #prefix>
                            <el-icon><Search /></el-icon>
                        </template>
                    </el-input>
                </div>

                <div class="nav-actions">
                    <span
                        v-if="userInfo?.role === 'ADMIN'"
                        class="admin-role"
                        @click="go('/admin')"
                    >
                        <el-icon><CircleCheckFilled /></el-icon>
                        管理员
                    </span>

                    <el-button class="publish-btn" type="primary" @click="goPublish">
                        <el-icon><EditPen /></el-icon>
                        <span>发布</span>
                    </el-button>

                    <el-tooltip content="消息中心" placement="bottom">
                        <el-badge
                            :value="unreadMessageCount"
                            :max="99"
                            :hidden="!unreadMessageCount"
                            class="msg-badge-wrap"
                        >
                            <el-icon class="icon-btn" @click="go('/message')"><Bell /></el-icon>
                        </el-badge>
                    </el-tooltip>

                    <el-dropdown v-if="userInfo" trigger="click" class="user-dropdown" @command="handleCommand">
                        <div class="user-entry">
                            <el-avatar :size="30" :src="userInfo.avatar || undefined" class="user-avatar">
                                {{ (userInfo.nickname || 'U').charAt(0) }}
                            </el-avatar>
                            <span class="user-name">{{ userInfo.nickname }}</span>
                            <el-icon class="arrow"><ArrowDown /></el-icon>
                        </div>
                        <template #dropdown>
                            <el-dropdown-menu>
                                <el-dropdown-item command="mine">个人主页</el-dropdown-item>
                                <el-dropdown-item command="my-posts">我的帖子</el-dropdown-item>
                                <el-dropdown-item command="favorites">我的收藏</el-dropdown-item>
                                <el-dropdown-item command="likes">我赞过的</el-dropdown-item>
                                <el-dropdown-item v-if="userInfo.role !== 'ADMIN'" command="my-reports">我的举报</el-dropdown-item>
                                <el-dropdown-item command="ai/chat">AI 助手</el-dropdown-item>
                                <el-dropdown-item v-if="userInfo.role === 'ADMIN'" command="admin" divided>管理后台</el-dropdown-item>
                                <el-dropdown-item command="logout" :divided="userInfo.role !== 'ADMIN'">退出登录</el-dropdown-item>
                            </el-dropdown-menu>
                        </template>
                    </el-dropdown>

                    <div v-else class="auth-buttons">
                        <el-button text @click="go('/login')">登录</el-button>
                        <el-button type="primary" plain @click="go('/register')">注册</el-button>
                    </div>
                </div>
            </div>
        </header>

        <main class="page-body">
            <router-view />
        </main>
        <AiAssistant v-if="route.path !== '/ai/chat'" />
    </div>
</template>

<script setup>
import { onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowDown, Bell, CircleCheckFilled, EditPen, School, Search } from '@element-plus/icons-vue'
import AiAssistant from '@/components/AiAssistant.vue'
import { getUserInfo } from '@/api/user'
import { getUnreadCount } from '@/api/message'
import { getUnreadCount as getPrivateUnreadCount } from '@/api/chat'
import { addSearchHistory } from '@/utils/searchHistory'

const router = useRouter()
const route = useRoute()

const goHome = () => router.push('/home')

const searchKeyword = ref('')
const handleSearch = () => {
    const keyword = searchKeyword.value.trim()
    if (!keyword) {
        ElMessage.warning('请输入搜索关键词')
        return
    }
    addSearchHistory(keyword)
    router.push({ path: '/search', query: { keyword } })
}

const go = (path) => router.push(path)

const userInfo = ref(null)
const unreadMessageCount = ref(0)

const loadUnreadCount = async () => {
    if (!localStorage.getItem('token')) {
        unreadMessageCount.value = 0
        return
    }
    try {
        // 顶栏角标 = 系统消息未读 + 私信未读
        const [sysRes, chatRes] = await Promise.all([getUnreadCount(), getPrivateUnreadCount()])
        unreadMessageCount.value = (Number(sysRes.data) || 0) + (Number(chatRes.data) || 0)
    } catch {
        unreadMessageCount.value = 0
    }
}

watch(
    () => route.path,
    (path) => {
        if (path === '/message' || path === '/home') loadUnreadCount()
    }
)

const fetchUserInfo = async () => {
    if (!localStorage.getItem('token')) {
        userInfo.value = null
        return
    }
    try {
        const res = await getUserInfo()
        userInfo.value = res.data
        // 同步最新角色，供列表/详情页判断是否显示互动按钮
        localStorage.setItem('userInfo', JSON.stringify(res.data || {}))
    } catch {
        localStorage.removeItem('token')
        localStorage.removeItem('userInfo')
        userInfo.value = null
    }
}

const goPublish = () => {
    if (!localStorage.getItem('token')) {
        ElMessage.warning('请先登录再发布')
        router.push({ path: '/login', query: { redirect: '/post/add' } })
        return
    }
    router.push('/post/add')
}

const handleCommand = async (command) => {
    if (command === 'logout') {
        try {
            await ElMessageBox.confirm('确定要退出登录吗？', '提示', {
                confirmButtonText: '退出',
                cancelButtonText: '取消'
            })
        } catch {
            return
        }
        localStorage.removeItem('token')
        localStorage.removeItem('userInfo')
        localStorage.removeItem('userId')
        userInfo.value = null
        ElMessage.success('已退出登录')
        router.push('/home')
        return
    }
    go(`/${command}`)
}

onMounted(async () => {
    await fetchUserInfo()
    await loadUnreadCount()
})
</script>

<style scoped>
.main-layout {
    min-height: 100vh;
    display: flex;
    flex-direction: column;
    background: var(--brand-bg);
}

.top-nav {
    height: 64px;
    background: #fff;
    border-bottom: 1px solid #edf0f4;
    position: sticky;
    top: 0;
    z-index: 100;
    flex-shrink: 0;
}
.nav-inner {
    width: min(max(80vw, 1100px), 1600px, 100%);
    height: 100%;
    margin: 0 auto;
    padding: 0 20px;
    display: flex;
    align-items: center;
    gap: 18px;
}

.brand {
    display: flex;
    align-items: center;
    gap: 9px;
    cursor: pointer;
    flex-shrink: 0;
}
.brand-mark {
    width: 32px;
    height: 32px;
    border-radius: 10px;
    background: var(--brand-primary);
    color: #fff;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    font-size: 19px;
    box-shadow: 0 4px 10px rgba(40, 120, 208, 0.24);
}
.brand-name {
    font-size: 17px;
    font-weight: 700;
    color: #111827;
    letter-spacing: 0.2px;
    white-space: nowrap;
}

.nav-search {
    flex: 1;
    min-width: 200px;
    max-width: 520px;
    margin: 0 10px;
}
.nav-search :deep(.el-input__wrapper) {
    border-radius: 999px;
    background: #f4f6f9;
    box-shadow: none;
    border: 1px solid #edf0f4;
    padding: 2px 14px;
}
.nav-search :deep(.el-input__wrapper.is-focus) {
    background: #fff;
    border-color: var(--brand-primary);
    box-shadow: 0 0 0 1px var(--brand-primary) inset;
}

.nav-actions {
    display: flex;
    align-items: center;
    gap: 14px;
    margin-left: auto;
    flex-shrink: 0;
}
.admin-role {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    font-size: 12.5px;
    color: var(--brand-primary);
    background: var(--brand-primary-soft);
    border-radius: 999px;
    padding: 5px 10px;
    cursor: pointer;
    transition: background 0.2s;
}
.admin-role:hover {
    background: #d9e8f8;
}
.admin-role .el-icon {
    font-size: 14px;
}
.publish-btn {
    border-radius: 999px;
    padding: 8px 18px;
    font-weight: 500;
    box-shadow: 0 4px 10px rgba(40, 120, 208, 0.2);
}
.icon-btn {
    font-size: 19px;
    color: #6b7280;
    cursor: pointer;
    transition: color 0.2s;
}
.icon-btn:hover {
    color: var(--brand-primary);
}

.msg-badge-wrap {
    display: inline-flex;
}
.msg-badge-wrap :deep(.el-badge__content) {
    transform: translate(60%, -60%);
}

.user-dropdown {
    margin-left: 2px;
}
.user-entry {
    display: flex;
    align-items: center;
    gap: 7px;
    padding: 4px 8px 4px 4px;
    border-radius: 999px;
    cursor: pointer;
    transition: background 0.2s;
}
.user-entry:hover {
    background: #f3f4f6;
}
.user-avatar {
    background: var(--brand-primary-soft);
    color: var(--brand-primary);
    font-weight: 600;
    font-size: 13px;
}
.user-name {
    font-size: 14px;
    color: #1f2937;
    max-width: 76px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
}
.arrow {
    font-size: 12px;
    color: #9ca3af;
}
.auth-buttons {
    display: flex;
    align-items: center;
    gap: 4px;
}

.page-body {
    flex: 1;
}

@media (max-width: 900px) {
    .nav-inner {
        gap: 12px;
        padding: 0 14px;
    }
    .nav-search {
        max-width: 320px;
    }
    .user-name {
        display: none;
    }
    .admin-role span {
        display: none;
    }
}

@media (max-width: 640px) {
    .nav-search {
        display: none;
    }
    .nav-actions {
        gap: 12px;
    }
    .publish-btn span {
        display: none;
    }
    .publish-btn {
        padding: 8px 10px;
    }
    .admin-role {
        display: none;
    }
}
</style>
