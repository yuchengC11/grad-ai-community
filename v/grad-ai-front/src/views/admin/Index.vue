<template>
    <div class="admin-shell admin-page">
        <aside class="admin-sidebar">
            <div class="side-brand">
                <span class="brand-icon"><el-icon><School /></el-icon></span>
                <div class="brand-text">
                    <strong>GradAI</strong>
                    <span>管理控制台</span>
                </div>
            </div>

            <nav class="admin-menu">
                <button
                    v-for="menu in menus"
                    :key="menu.key"
                    type="button"
                    class="menu-item"
                    :class="{ active: activeMenu === menu.key }"
                    @click="activeMenu = menu.key"
                >
                    <el-icon class="menu-icon"><component :is="menu.icon" /></el-icon>
                    <span>{{ menu.label }}</span>
                    <span
                        v-if="menu.key === 'report' && stats.pendingReportCount > 0"
                        class="menu-count"
                    >{{ stats.pendingReportCount > 99 ? '99+' : stats.pendingReportCount }}</span>
                </button>
            </nav>

            <div class="sidebar-foot">
                <button type="button" class="back-link" @click="$router.push('/home')">
                    <el-icon><Back /></el-icon>
                    返回社区
                </button>
            </div>
        </aside>

        <div class="admin-body">
            <header class="admin-topbar">
                <div class="topbar-title">
                    <h1>{{ currentMenu.label }}</h1>
                    <p>{{ currentMenu.desc }}</p>
                </div>
                <div class="topbar-actions">
                    <el-tag effect="plain" round class="role-tag">
                        <el-icon><CircleCheckFilled /></el-icon>
                        管理员
                    </el-tag>
                    <el-button plain @click="$router.push('/home')">返回社区</el-button>
                    <el-button plain @click="handleLogout">退出登录</el-button>
                </div>
            </header>

            <main class="admin-content">
                <template v-if="activeMenu === 'dashboard'">
                    <div class="stat-grid">
                        <div class="stat-card">
                            <span class="stat-icon"><el-icon><User /></el-icon></span>
                            <div class="stat-info">
                                <span class="stat-label">用户总数</span>
                                <span class="stat-value">{{ stats.userCount || 0 }}</span>
                            </div>
                        </div>
                        <div class="stat-card">
                            <span class="stat-icon"><el-icon><Document /></el-icon></span>
                            <div class="stat-info">
                                <span class="stat-label">帖子总数</span>
                                <span class="stat-value">{{ stats.postCount || 0 }}</span>
                            </div>
                        </div>
                        <div class="stat-card">
                            <span class="stat-icon tone-green"><el-icon><ChatDotRound /></el-icon></span>
                            <div class="stat-info">
                                <span class="stat-label">评论总数</span>
                                <span class="stat-value">{{ stats.commentCount || 0 }}</span>
                            </div>
                        </div>
                        <div class="stat-card">
                            <span class="stat-icon tone-purple"><el-icon><DataLine /></el-icon></span>
                            <div class="stat-info">
                                <span class="stat-label">今日新帖</span>
                                <span class="stat-value">{{ stats.todayPostCount || 0 }}</span>
                            </div>
                        </div>
                        <div class="stat-card">
                            <span class="stat-icon tone-orange"><el-icon><Warning /></el-icon></span>
                            <div class="stat-info">
                                <span class="stat-label">待处理举报</span>
                                <span class="stat-value">{{ stats.pendingReportCount || 0 }}</span>
                            </div>
                        </div>
                        <div class="stat-card">
                            <span class="stat-icon tone-red"><el-icon><CircleClose /></el-icon></span>
                            <div class="stat-info">
                                <span class="stat-label">已封禁账号</span>
                                <span class="stat-value">{{ stats.bannedCount || 0 }}</span>
                            </div>
                        </div>
                    </div>

                    <section class="dashboard-hint panel">
                        <div class="hint-title">运营提示</div>
                        <p>
                            待处理举报 {{ stats.pendingReportCount || 0 }} 条，今日新增帖子
                            {{ stats.todayPostCount || 0 }} 篇。可从左侧菜单进入对应管理模块。
                        </p>
                    </section>
                </template>

                <section v-else class="panel admin-panel">
                    <component :is="currentComponent" @changed="loadStats" />
                </section>
            </main>
        </div>
    </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
    Back,
    Bell,
    ChatDotRound,
    CircleCheckFilled,
    CircleClose,
    DataBoard,
    DataLine,
    Document,
    Picture,
    School,
    Suitcase,
    User,
    Warning
} from '@element-plus/icons-vue'
import { getAdminStats } from '@/api/admin'
import PostManage from './components/PostManage.vue'
import CommentManage from './components/CommentManage.vue'
import UserManage from './components/UserManage.vue'
import AnnouncementManage from './components/AnnouncementManage.vue'
import JobManage from './components/JobManage.vue'
import BannerManage from './components/BannerManage.vue'
import ReportManage from './components/ReportManage.vue'

const menus = [
    { key: 'dashboard', label: '数据看板', desc: '社区运营数据总览', icon: DataBoard },
    { key: 'post', label: '内容管理', desc: '帖子内容审核与删除', icon: Document },
    { key: 'comment', label: '评论管理', desc: '评论内容审核与删除', icon: ChatDotRound },
    { key: 'report', label: '举报审核', desc: '处理用户提交的举报', icon: Warning },
    { key: 'user', label: '用户管理', desc: '账号状态与封禁处理', icon: User },
    { key: 'job', label: '招聘管理', desc: '招聘信息发布与维护', icon: Suitcase },
    { key: 'announcement', label: '公告管理', desc: '社区公告发布与维护', icon: Bell },
    { key: 'banner', label: '轮播管理', desc: '首页轮播图配置', icon: Picture }
]

const componentMap = {
    post: PostManage,
    comment: CommentManage,
    report: ReportManage,
    user: UserManage,
    job: JobManage,
    announcement: AnnouncementManage,
    banner: BannerManage
}

const activeMenu = ref('dashboard')
const stats = ref({})

const router = useRouter()

// 后台退出：清掉登录态并回到管理员登录页
const handleLogout = () => {
    localStorage.removeItem('token')
    localStorage.removeItem('userId')
    localStorage.removeItem('userInfo')
    router.push('/admin/login')
}

const currentMenu = computed(() => menus.find((item) => item.key === activeMenu.value) || menus[0])
const currentComponent = computed(() => componentMap[activeMenu.value])

const loadStats = async () => {
    try {
        const res = await getAdminStats()
        stats.value = res.data || {}
    } catch {
        stats.value = {}
    }
}

onMounted(loadStats)
</script>

<style scoped>
.admin-shell {
    display: flex;
    min-height: 100vh;
    background: var(--brand-bg);
}

.admin-sidebar {
    width: 232px;
    flex-shrink: 0;
    background: #1e2a44;
    color: #c7d2e4;
    display: flex;
    flex-direction: column;
    padding: 18px 14px 16px;
    position: sticky;
    top: 0;
    height: 100vh;
}
.side-brand {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 4px 6px 18px;
    border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}
.brand-icon {
    width: 34px;
    height: 34px;
    border-radius: 10px;
    background: var(--brand-primary);
    color: #fff;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    font-size: 20px;
    flex-shrink: 0;
}
.brand-text {
    display: flex;
    flex-direction: column;
    line-height: 1.3;
}
.brand-text strong {
    font-size: 15.5px;
    color: #fff;
    letter-spacing: 0.2px;
}
.brand-text span {
    font-size: 11.5px;
    color: #93a4c0;
}

.admin-menu {
    margin-top: 18px;
    display: flex;
    flex-direction: column;
    gap: 4px;
}
.menu-item {
    display: flex;
    align-items: center;
    gap: 10px;
    width: 100%;
    padding: 11px 12px;
    border: none;
    border-radius: 10px;
    background: transparent;
    color: #b9c6db;
    font-size: 14px;
    font-family: inherit;
    text-align: left;
    cursor: pointer;
    transition: background 0.2s, color 0.2s;
}
.menu-item:hover {
    background: rgba(255, 255, 255, 0.06);
    color: #fff;
}
.menu-item.active {
    background: #2c3b5c;
    color: #fff;
    font-weight: 500;
    box-shadow: inset 3px 0 0 var(--brand-primary);
}
.menu-icon {
    font-size: 17px;
}
.menu-count {
    margin-left: auto;
    min-width: 20px;
    height: 20px;
    padding: 0 6px;
    border-radius: 999px;
    background: var(--c-danger);
    color: #fff;
    font-size: 11px;
    line-height: 20px;
    text-align: center;
}

.sidebar-foot {
    margin-top: auto;
    padding-top: 12px;
    border-top: 1px solid rgba(255, 255, 255, 0.08);
}
.back-link {
    display: flex;
    align-items: center;
    gap: 8px;
    width: 100%;
    padding: 9px 12px;
    border: none;
    border-radius: 10px;
    background: transparent;
    color: #93a4c0;
    font-size: 13px;
    font-family: inherit;
    cursor: pointer;
    transition: background 0.2s, color 0.2s;
}
.back-link:hover {
    background: rgba(255, 255, 255, 0.06);
    color: #fff;
}

.admin-body {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
}
.admin-topbar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    padding: 20px 28px;
    background: var(--c-bg-panel);
    border-bottom: 1px solid var(--c-border);
}
.topbar-title h1 {
    font-size: 18px;
    font-weight: 700;
    color: var(--c-text-1);
}
.topbar-title p {
    margin-top: 4px;
    font-size: 12.5px;
    color: var(--c-text-3);
}
.topbar-actions {
    display: flex;
    align-items: center;
    gap: 10px;
}
.role-tag {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    color: var(--brand-primary);
    border-color: var(--c-border-strong);
    background: var(--brand-primary-soft);
}
.role-tag .el-icon {
    font-size: 14px;
}

.admin-content {
    padding: 22px 28px 48px;
}

.stat-grid {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 14px;
    max-width: 1200px;
}
.stat-card {
    background: var(--c-bg-panel);
    border: 1px solid var(--c-border);
    border-radius: var(--radius-l);
    padding: 18px;
    display: flex;
    align-items: center;
    gap: 14px;
    box-shadow: var(--shadow-1);
    transition: transform var(--dur) var(--ease), box-shadow var(--dur) var(--ease);
}
.stat-card:hover {
    transform: translateY(-3px);
    box-shadow: var(--shadow-2);
}
.stat-icon {
    width: 44px;
    height: 44px;
    border-radius: 12px;
    background: var(--brand-primary-soft);
    color: var(--brand-primary);
    display: inline-flex;
    align-items: center;
    justify-content: center;
    font-size: 20px;
    flex-shrink: 0;
}
.stat-icon.tone-green {
    background: var(--brand-green-soft);
    color: var(--brand-green);
}
.stat-icon.tone-purple {
    background: var(--brand-ai-soft);
    color: var(--brand-ai);
}
.stat-icon.tone-orange {
    background: rgba(217, 119, 6, 0.12);
    color: var(--c-warning);
}
.stat-icon.tone-red {
    background: rgba(224, 82, 96, 0.12);
    color: var(--c-danger);
}
.stat-info {
    display: flex;
    flex-direction: column;
    gap: 4px;
    min-width: 0;
}
.stat-label {
    font-size: 12.5px;
    color: var(--c-text-2);
}
.stat-value {
    font-size: 24px;
    font-weight: 700;
    color: var(--c-text-1);
    line-height: 1.1;
}

.dashboard-hint {
    margin-top: 16px;
    padding: 16px 18px;
    max-width: 1200px;
}
.hint-title {
    font-size: 13.5px;
    font-weight: 600;
    color: var(--c-text-1);
    margin-bottom: 6px;
}
.dashboard-hint p {
    font-size: 13px;
    color: var(--c-text-2);
    line-height: 1.7;
}

.admin-panel {
    padding: 16px 18px 18px;
    max-width: 1280px;
}

@media (max-width: 960px) {
    .admin-shell {
        flex-direction: column;
    }
    .admin-sidebar {
        width: 100%;
        height: auto;
        position: static;
        flex-direction: row;
        align-items: center;
        gap: 12px;
        padding: 10px 12px;
    }
    .side-brand {
        border-bottom: none;
        padding: 0;
        flex-shrink: 0;
    }
    .brand-text span {
        display: none;
    }
    .admin-menu {
        flex-direction: row;
        gap: 4px;
        margin-top: 0;
        overflow-x: auto;
        flex: 1;
        scrollbar-width: none;
    }
    .admin-menu::-webkit-scrollbar {
        display: none;
    }
    .menu-item {
        width: auto;
        padding: 9px 12px;
        white-space: nowrap;
    }
    .menu-item.active {
        box-shadow: none;
    }
    .sidebar-foot {
        display: none;
    }
    .admin-topbar {
        padding: 16px;
    }
    .admin-content {
        padding: 16px 14px 40px;
    }
}
@media (max-width: 640px) {
    .stat-grid {
        grid-template-columns: repeat(2, minmax(0, 1fr));
        gap: 10px;
    }
    .stat-card {
        padding: 14px;
        gap: 10px;
    }
    .stat-value {
        font-size: 20px;
    }
    .topbar-actions .el-button {
        display: none;
    }
}
</style>

<style>
/* 管理后台各子页面共用的表格工具样式 */
.admin-page .toolbar {
    display: flex;
    gap: 8px;
    margin-bottom: 12px;
}
.admin-page .search-input {
    width: 260px;
}
.admin-page .link-text {
    color: var(--brand-primary);
    cursor: pointer;
}
.admin-page .link-text:hover {
    text-decoration: underline;
}
.admin-page .muted {
    color: var(--c-text-3);
}
.admin-page .pager {
    margin-top: 12px;
    justify-content: flex-end;
}
@media (max-width: 860px) {
    .admin-page .search-input {
        width: 100%;
    }
}
</style>
