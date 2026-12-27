<template>
    <div class="page-container profile-page">
        <div v-if="loading" class="panel loading-panel">
            <el-skeleton :rows="4" animated />
        </div>

        <template v-else-if="userInfo">
            <section class="panel user-card">
                <el-avatar :size="76" :src="userInfo.avatar || undefined" class="avatar">
                    {{ (userInfo.nickname || 'U').charAt(0) }}
                </el-avatar>
                <div class="user-detail">
                    <h1 class="nickname">{{ userInfo.nickname || '未命名用户' }}</h1>
                    <p class="user-sub">
                        <span>{{ userInfo.school || '未设置学校' }}</span>
                        <span class="dot">·</span>
                        <span>{{ userInfo.major || '未设置专业' }}</span>
                    </p>
                    <div class="stats">
                        <div class="stat-item">
                            <span class="stat-value">{{ stats.postCount || 0 }}</span>
                            <span class="stat-label">帖子</span>
                        </div>
                        <div class="stat-item">
                            <span class="stat-value">{{ stats.totalLikes || 0 }}</span>
                            <span class="stat-label">获赞</span>
                        </div>
                        <div class="stat-item">
                            <span class="stat-value">{{ stats.commentCount || 0 }}</span>
                            <span class="stat-label">评论</span>
                        </div>
                    </div>
                </div>
                <div v-if="!isSelf" class="card-actions">
                    <el-button type="primary" plain class="chat-btn" @click="goToChat">发私信</el-button>
                    <el-button v-if="canReportUser" plain class="chat-btn report-btn" @click="openReport">举报</el-button>
                </div>
                <el-button
                    v-else
                    plain
                    class="chat-btn"
                    @click="$router.push('/mine')"
                >编辑资料</el-button>
            </section>

            <div class="section-head">
                <h2 class="page-title">TA 的帖子</h2>
                <span class="section-count">{{ total }} 篇</span>
            </div>

            <template v-if="postsLoading">
                <div v-for="i in 2" :key="i" class="skeleton-card">
                    <el-skeleton :rows="3" animated />
                </div>
            </template>
            <template v-else>
                <PostCard v-for="post in posts" :key="post.id" :post="post" />
                <div v-if="!posts.length" class="empty-panel panel">
                    <el-empty description="还没有发布帖子" :image-size="82" />
                </div>
            </template>

            <div v-if="total > pageSize" class="pagination-wrap">
                <el-pagination
                    v-model:current-page="pageNum"
                    :page-size="pageSize"
                    :total="total"
                    layout="prev, pager, next"
                    background
                    @current-change="loadPosts"
                />
            </div>
        </template>

        <div v-else class="panel empty-panel">
            <el-empty description="用户不存在" />
        </div>

        <el-dialog v-model="reportVisible" title="举报用户" width="460px">
            <el-form label-width="76px">
                <el-form-item label="举报对象">
                    <span class="report-target">{{ userInfo?.nickname || '该用户' }}</span>
                </el-form-item>
                <el-form-item label="举报原因">
                    <el-select v-model="reportForm.reason" placeholder="请选择举报原因" class="report-select">
                        <el-option v-for="reason in REPORT_REASONS" :key="reason" :label="reason" :value="reason" />
                    </el-select>
                </el-form-item>
                <el-form-item label="补充说明">
                    <el-input
                        v-model="reportForm.detail"
                        type="textarea"
                        :rows="3"
                        maxlength="500"
                        show-word-limit
                        placeholder="选填，补充具体情况，方便管理员核实"
                        resize="none"
                    />
                </el-form-item>
            </el-form>
            <template #footer>
                <el-button @click="reportVisible = false">取消</el-button>
                <el-button type="danger" :loading="reportSubmitting" @click="submitReportForm">提交举报</el-button>
            </template>
        </el-dialog>
    </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import PostCard from '@/components/PostCard.vue'
import { getUserById, getUserStats } from '@/api/user'
import { getPostsByUser } from '@/api/post'
import { submitReport } from '@/api/content'
import { REPORT_REASONS, isAdminUser } from '@/utils/format'

const route = useRoute()
const router = useRouter()

const userId = ref(route.params.id)
const userInfo = ref(null)
const stats = ref({})
const posts = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const loading = ref(false)
const postsLoading = ref(false)

const currentUserId = localStorage.getItem('userId')
const isSelf = computed(() => currentUserId && Number(currentUserId) === Number(userId.value))
const isLoggedIn = computed(() => !!localStorage.getItem('token'))
const isAdmin = isAdminUser()
const canReportUser = computed(() => isLoggedIn.value && !isAdmin && !isSelf.value && !!userId.value)

// 举报用户
const reportVisible = ref(false)
const reportSubmitting = ref(false)
const reportForm = reactive({ reason: '', detail: '' })

const openReport = () => {
    if (!isLoggedIn.value) {
        ElMessage.warning('请先登录')
        router.push({ path: '/login', query: { redirect: route.fullPath } })
        return
    }
    reportForm.reason = ''
    reportForm.detail = ''
    reportVisible.value = true
}

const submitReportForm = async () => {
    if (!reportForm.reason) {
        ElMessage.warning('请选择举报原因')
        return
    }
    reportSubmitting.value = true
    try {
        const res = await submitReport({
            targetType: 'USER',
            targetId: userId.value,
            reason: reportForm.reason,
            detail: reportForm.detail
        })
        ElMessage.success(res.data || '举报已提交')
        reportVisible.value = false
    } catch {
        // 错误提示已由请求拦截器统一处理
    } finally {
        reportSubmitting.value = false
    }
}

const goToChat = () => {
    router.push({ path: '/chat', query: { to: userId.value } })
}

const loadStats = async () => {
    try {
        const res = await getUserStats(userId.value)
        stats.value = res.data || {}
    } catch {
        stats.value = {}
    }
}

const loadPosts = async () => {
    postsLoading.value = true
    try {
        const res = await getPostsByUser(userId.value, {
            pageNum: pageNum.value,
            pageSize: pageSize.value
        })
        const data = res.data
        posts.value = data?.records || data?.list || (Array.isArray(data) ? data : [])
        total.value = data?.total ?? posts.value.length
    } catch {
        posts.value = []
        total.value = 0
    } finally {
        postsLoading.value = false
    }
}

const loadProfile = async () => {
    loading.value = true
    try {
        const res = await getUserById(userId.value)
        userInfo.value = res.data
        loadStats()
        loadPosts()
    } catch (e) {
        userInfo.value = null
        const errMsg = e?.message || ''
        if (errMsg.includes('未登录')) {
            ElMessage.warning('请先登录后查看用户主页')
            router.push({ path: '/login', query: { redirect: route.fullPath } })
        } else {
            ElMessage.error('加载用户信息失败')
        }
    } finally {
        loading.value = false
    }
}

onMounted(loadProfile)
</script>

<style scoped>
.profile-page {
    max-width: 860px;
}
.loading-panel {
    padding: 24px;
}
.user-card {
    display: flex;
    align-items: center;
    gap: 20px;
    padding: 24px;
    position: relative;
    overflow: hidden;
}
.user-card::before {
    content: '';
    position: absolute;
    inset: 0;
    background: var(--brand-primary-soft);
    opacity: 0.55;
    pointer-events: none;
}
.avatar,
.user-detail,
.card-actions,
.chat-btn {
    position: relative;
}
.avatar {
    flex-shrink: 0;
    background: var(--brand-primary-soft);
    color: var(--brand-primary);
    font-size: 26px;
    font-weight: 600;
    border: 2px solid var(--c-bg-panel);
    box-shadow: 0 0 0 1px var(--c-border-strong);
}
.user-detail {
    flex: 1;
    min-width: 0;
}
.nickname {
    font-size: 20px;
    font-weight: 700;
    color: var(--c-text-1);
    margin-bottom: 5px;
}
.user-sub {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 13px;
    color: var(--c-text-2);
    margin-bottom: 12px;
    flex-wrap: wrap;
}
.user-sub .dot {
    color: var(--c-border-strong);
}
.stats {
    display: flex;
    gap: 26px;
}
.stat-item {
    display: flex;
    align-items: baseline;
    gap: 5px;
}
.stat-value {
    font-size: 16px;
    font-weight: 600;
    color: var(--c-text-1);
}
.stat-label {
    font-size: 12px;
    color: var(--c-text-3);
}
.chat-btn {
    flex-shrink: 0;
    border-radius: 999px;
    align-self: flex-start;
}
.card-actions {
    display: flex;
    align-items: center;
    gap: 10px;
    flex-shrink: 0;
    align-self: flex-start;
}
.report-btn {
    color: var(--c-warning);
}
.report-target {
    font-size: 14px;
    font-weight: 500;
    color: var(--c-text-1);
}
.report-select {
    width: 100%;
}

.section-head {
    display: flex;
    align-items: baseline;
    gap: 10px;
    margin: 22px 2px 12px;
}
.section-count {
    font-size: 12.5px;
    color: var(--c-text-3);
}
.skeleton-card {
    background: var(--c-bg-panel);
    border-radius: 12px;
    padding: 20px;
    margin-bottom: 12px;
}
.empty-panel {
    padding: 26px 20px 36px;
}
.pagination-wrap {
    display: flex;
    justify-content: center;
    margin-top: 20px;
}

@media (max-width: 640px) {
    .user-card {
        flex-wrap: wrap;
        gap: 14px;
        padding: 18px;
    }
    .chat-btn {
        margin-left: 0;
    }
    .card-actions {
        width: 100%;
    }
    .stats {
        gap: 18px;
    }
}
</style>
