<template>
    <article class="post-card" @click="openDetail">
        <div class="post-head">
            <el-avatar :size="34" :src="post.avatar || undefined" class="author-avatar">
                {{ (post.nickname || '匿').charAt(0) }}
            </el-avatar>
            <div class="author-info">
                <span class="author-name">{{ post.nickname || '匿名用户' }}</span>
                <span class="post-time">{{ formatTime(post.createTime) }}</span>
            </div>
            <span v-if="post.authorRole === 'ADMIN'" class="official-badge">官方</span>
            <span v-if="badge" class="column-badge" :class="badge.cls">{{ badge.label }}</span>
        </div>

        <div class="post-body">
            <div class="post-main">
                <h3 class="post-title">{{ post.title }}</h3>
                <p class="post-excerpt">{{ excerpt(post.content) }}</p>
            </div>
            <img v-if="post.coverImage" class="post-cover" :src="post.coverImage" alt="帖子封面" loading="lazy" />
        </div>

        <div v-if="tags.length" class="post-tags">
            <span
                v-for="tag in tags"
                :key="tag.id"
                class="tag-chip"
                @click.stop="openTag(tag.id)"
            >#{{ tag.name }}</span>
        </div>

        <footer class="post-actions" @click.stop>
            <button v-if="!isAdmin" class="action" :class="{ active: post.hasLiked }" @click="handleLike">
                <span class="like-symbol">{{ post.hasLiked ? '♥' : '♡' }}</span>
                <span>{{ post.likeCount || 0 }}</span>
            </button>
            <span v-else class="action readonly">
                <span class="like-symbol">♡</span>
                <span>{{ post.likeCount || 0 }}</span>
            </span>
            <button class="action" @click="openDetail">
                <el-icon><ChatDotRound /></el-icon>
                <span>{{ post.commentCount || 0 }}</span>
            </button>
            <button v-if="!isAdmin" class="action" :class="{ active: post.isFavorited }" @click="handleFavorite">
                <span class="fav-symbol">{{ post.isFavorited ? '★' : '☆' }}</span>
                <span>{{ post.isFavorited ? '已收藏' : '收藏' }}</span>
            </button>
            <button v-if="canReport" class="action" @click="openReport">
                <el-icon><Warning /></el-icon>
                <span>举报</span>
            </button>
            <span class="views">
                <el-icon><View /></el-icon>
                <span>{{ post.viewCount || 0 }}</span>
            </span>
            <slot name="actions"></slot>
        </footer>

        <el-dialog v-model="reportVisible" title="举报内容" width="460px" append-to-body>
            <el-form label-width="76px">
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
    </article>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ChatDotRound, View, Warning } from '@element-plus/icons-vue'
import { toggleLike } from '@/api/like'
import { toggleFavorite } from '@/api/favorite'
import { submitReport } from '@/api/content'
import { formatTime, getColumnBadge, excerpt, isAdminUser, REPORT_REASONS } from '@/utils/format'

const props = defineProps({
    post: { type: Object, required: true }
})

const router = useRouter()
const route = useRoute()
const likeLoading = ref(false)
const favLoading = ref(false)
// 管理员只做内容管理，不展示点赞/收藏/举报按钮
const isAdmin = isAdminUser()
const isLoggedIn = computed(() => !!localStorage.getItem('token'))
const currentUserId = Number(localStorage.getItem('userId') || 0)
const canReport = computed(() => {
    return isLoggedIn.value
        && !isAdmin
        && !!props.post.userId
        && Number(props.post.userId) !== currentUserId
})

// 举报
const reportVisible = ref(false)
const reportSubmitting = ref(false)
const reportForm = reactive({ reason: '', detail: '' })

const openReport = () => {
    if (!ensureLogin()) return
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
            targetType: 'POST',
            targetId: props.post.id,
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

const badge = computed(() => getColumnBadge(props.post))
const tags = computed(() => props.post.tags || [])

const openDetail = () => router.push(`/post/detail/${props.post.id}`)
const openTag = (tagId) => router.push(`/tag/${tagId}`)

const ensureLogin = () => {
    if (localStorage.getItem('token')) return true
    ElMessage.warning('请先登录')
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return false
}

const handleLike = async () => {
    if (!ensureLogin() || likeLoading.value) return
    likeLoading.value = true
    try {
        const res = await toggleLike(props.post.id)
        const liked = !String(res.data || '').includes('取消')
        props.post.hasLiked = liked
        props.post.likeCount = Math.max(0, (props.post.likeCount || 0) + (liked ? 1 : -1))
    } finally {
        likeLoading.value = false
    }
}

const handleFavorite = async () => {
    if (!ensureLogin() || favLoading.value) return
    favLoading.value = true
    try {
        const res = await toggleFavorite(props.post.id)
        const favorited = !String(res.data || '').includes('取消')
        props.post.isFavorited = favorited
        ElMessage.success(res.msg || (favorited ? '收藏成功' : '取消收藏'))
    } finally {
        favLoading.value = false
    }
}
</script>

<style scoped>
.post-card {
    background: var(--c-bg-panel);
    border: 1px solid var(--c-border);
    border-radius: var(--radius-l);
    padding: 16px 18px 10px;
    margin-bottom: 12px;
    cursor: pointer;
    box-shadow: var(--shadow-1);
    transition: border-color var(--dur) var(--ease), box-shadow var(--dur) var(--ease),
        transform var(--dur) var(--ease), background var(--dur) var(--ease);
}
.post-card:hover {
    border-color: color-mix(in srgb, var(--brand-primary) 40%, var(--c-border));
    box-shadow: var(--shadow-2);
    transform: translateY(-2px);
}

.post-head {
    display: flex;
    align-items: center;
    gap: 10px;
}
.author-avatar {
    background: var(--brand-primary-soft);
    color: var(--brand-primary);
    font-weight: 600;
    flex-shrink: 0;
}
.author-info {
    display: flex;
    flex-direction: column;
    gap: 2px;
    min-width: 0;
}
.author-name {
    font-size: var(--text-md);
    font-weight: 500;
    color: var(--c-text-1);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
}
.post-time {
    font-size: var(--text-xs);
    color: var(--c-text-3);
}
.official-badge {
    flex-shrink: 0;
    font-size: 11.5px;
    line-height: 20px;
    padding: 0 8px;
    border-radius: 6px;
    color: #fff;
    background: linear-gradient(135deg, var(--brand-green), #1c5742);
}
.column-badge {
    margin-left: auto;
    flex-shrink: 0;
    font-size: var(--text-xs);
    line-height: 20px;
    padding: 0 8px;
    border-radius: 6px;
    font-weight: 500;
}
.column-badge.job {
    color: var(--brand-green);
    background: var(--brand-green-soft);
}
.column-badge.kaoyan {
    color: var(--brand-primary);
    background: var(--brand-primary-soft);
}
.column-badge.gongkao {
    color: var(--c-warning);
    background: color-mix(in srgb, var(--c-warning) 12%, transparent);
}
.column-badge.default {
    color: var(--c-text-2);
    background: var(--c-bg-soft);
}

.post-body {
    display: flex;
    gap: 16px;
    margin-top: 10px;
}
.post-main {
    flex: 1;
    min-width: 0;
}
.post-title {
    font-size: var(--text-lg);
    font-weight: 600;
    color: var(--c-text-1);
    line-height: 1.5;
    margin-bottom: 6px;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
}
.post-excerpt {
    font-size: 13.5px;
    color: var(--c-text-2);
    line-height: 1.65;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
}
.post-cover {
    width: 132px;
    height: 92px;
    object-fit: cover;
    border-radius: var(--radius-s);
    border: 1px solid var(--c-border);
    flex-shrink: 0;
    background: var(--c-bg-soft);
}

.post-tags {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    margin-top: 10px;
}
.tag-chip {
    font-size: 12.5px;
    color: var(--brand-primary);
    background: var(--brand-primary-soft);
    border: 1px solid transparent;
    border-radius: var(--radius-pill);
    padding: 2px 10px;
    cursor: pointer;
    transition: background var(--dur) var(--ease), border-color var(--dur) var(--ease);
}
.tag-chip:hover {
    border-color: var(--brand-primary);
}

.post-actions {
    display: flex;
    align-items: center;
    gap: 22px;
    margin-top: 10px;
    padding-top: 10px;
    border-top: 1px solid var(--c-border);
    font-size: var(--text-sm);
    color: var(--c-text-3);
}
.action {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    background: none;
    border: none;
    padding: 2px 0;
    font-size: var(--text-sm);
    color: var(--c-text-3);
    cursor: pointer;
    font-family: inherit;
    transition: color var(--dur) var(--ease);
}
.action:hover {
    color: var(--brand-primary);
}
.action.active {
    color: var(--brand-primary);
}
.like-symbol,
.fav-symbol {
    font-size: 16px;
    line-height: 1;
}
.action.active .like-symbol {
    color: #ef4444;
}
.fav-symbol {
    color: var(--c-text-3);
}
.action.active .fav-symbol {
    color: #f59e0b;
}
.action.readonly {
    cursor: default;
}
.views {
    margin-left: auto;
    display: inline-flex;
    align-items: center;
    gap: 5px;
}
.views .el-icon {
    font-size: 15px;
}

.report-select {
    width: 100%;
}

@media (max-width: 640px) {
    .post-cover {
        width: 96px;
        height: 72px;
    }
}
</style>
