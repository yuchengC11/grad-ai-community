<template>
    <div class="detail-page">
        <div class="detail-inner">
            <div class="back-row">
                <span class="back-link" @click="goBack">← 返回</span>
            </div>

            <el-skeleton v-if="loading && !postInfo" :rows="6" animated class="detail-skeleton" />

            <template v-if="postInfo">
                <article class="detail-card">
                    <div class="post-head">
                        <el-avatar
                            :size="38"
                            :src="postInfo.avatar || undefined"
                            class="author-avatar"
                            @click="$router.push(`/user/${postInfo.userId}`)"
                        >{{ (postInfo.nickname || '匿').charAt(0) }}</el-avatar>
                        <div class="author-info">
                            <span class="author-name" @click="$router.push(`/user/${postInfo.userId}`)">
                                {{ postInfo.nickname || '匿名用户' }}
                            </span>
                            <span class="post-time">{{ formatTime(postInfo.createTime) }}</span>
                        </div>
                        <span v-if="postInfo.authorRole === 'ADMIN'" class="official-badge">官方</span>
                        <span v-if="badge" class="column-badge" :class="badge.cls">{{ badge.label }}</span>
                        <div v-if="isOwner" class="owner-actions">
                            <el-button text size="small" @click="$router.push(`/post/edit/${postInfo.id}`)">编辑</el-button>
                            <el-button text size="small" class="delete-btn" @click="handleDelete">删除</el-button>
                        </div>
                        <el-button
                            v-else-if="isLoggedIn && postInfo.userId"
                            text
                            size="small"
                            class="chat-btn"
                            @click="goToChat"
                        >私信</el-button>
                    </div>

                    <h1 class="post-title">{{ postInfo.title }}</h1>
                    <div class="post-meta">
                        <span>浏览 {{ postInfo.viewCount || 0 }}</span>
                        <span class="dot">·</span>
                        <span>评论 {{ postInfo.commentCount || 0 }}</span>
                    </div>

                    <div v-if="postImages.length" class="post-gallery">
                        <el-image
                            v-for="(img, index) in postImages"
                            :key="`${img}-${index}`"
                            :src="img"
                            :preview-src-list="postImages"
                            :initial-index="index"
                            fit="cover"
                            preview-teleported
                            hide-on-click-modal
                            class="gallery-item"
                        />
                    </div>

                    <div class="post-content">{{ postInfo.content }}</div>

                    <div v-if="postTags.length" class="post-tags">
                        <span
                            v-for="tag in postTags"
                            :key="tag.id"
                            class="tag-chip"
                            @click="$router.push(`/tag/${tag.id}`)"
                        >#{{ tag.name }}</span>
                    </div>

                    <div class="action-bar">
                        <button v-if="!isAdmin" class="action-btn" :class="{ active: isLiked }" @click="handleLike">
                            <span class="like-symbol">{{ isLiked ? '♥' : '♡' }}</span>
                            <span>{{ postInfo.likeCount || 0 }}</span>
                        </button>
                        <span v-if="isAdmin" class="action-btn readonly">
                            <span class="like-symbol">♡</span>
                            <span>{{ postInfo.likeCount || 0 }}</span>
                        </span>
                        <button v-if="!isAdmin" class="action-btn" :class="{ active: isFavorited }" @click="handleFavorite">
                            <span class="fav-symbol">{{ isFavorited ? '★' : '☆' }}</span>
                            <span>{{ isFavorited ? '已收藏' : '收藏' }}</span>
                        </button>
                        <button class="action-btn" @click="scrollToComments">
                            <el-icon><ChatDotRound /></el-icon>
                            <span>{{ postInfo.commentCount || 0 }}</span>
                        </button>
                        <button
                            v-if="isLoggedIn && !isOwner && !isAdmin"
                            class="action-btn report-btn"
                            @click="openReport('POST', postInfo.id)"
                        >
                            <el-icon><Warning /></el-icon>
                            <span>举报</span>
                        </button>
                    </div>

                    <div class="ai-summary">
                        <div class="ai-head" @click="toggleSummary">
                            <span class="ai-badge">AI</span>
                            <span class="ai-title">AI 智能总结</span>
                            <span class="ai-tip">{{ summaryContent ? '点击收起' : '点击生成摘要' }}</span>
                            <el-icon class="arrow" :class="{ expanded: showSummary }"><ArrowDown /></el-icon>
                        </div>
                        <div v-if="showSummary" class="ai-body">
                            <div v-if="summaryLoading" class="ai-loading">
                                <el-icon class="is-loading"><Loading /></el-icon>
                                <span>AI 正在生成摘要…</span>
                            </div>
                            <div v-else-if="summaryContent" class="ai-content" v-html="renderMarkdown(summaryContent)"></div>
                            <div v-else-if="summaryError" class="ai-error">{{ summaryError }}</div>
                            <div v-else class="ai-empty">点击上方按钮，AI 将为你生成帖子摘要</div>
                        </div>
                    </div>
                </article>

                <section class="comment-card" ref="commentCardRef">
                    <div class="comment-head">
                        <h2>评论</h2>
                        <span class="comment-total">{{ commentTotal }}</span>
                    </div>

                    <div v-if="isAdmin" class="comment-login-tip">
                        <span>管理员账号不参与社区评论</span>
                    </div>
                    <div v-else-if="isLoggedIn" class="comment-editor">
                        <el-input
                            v-model="commentText"
                            type="textarea"
                            :rows="3"
                            placeholder="写下你的评论…"
                            maxlength="200"
                            show-word-limit
                            resize="none"
                        />
                        <div class="editor-actions">
                            <el-button type="primary" :loading="commentSubmitting" @click="submitComment">发布评论</el-button>
                        </div>
                    </div>
                    <div v-else class="comment-login-tip">
                        <span>登录后参与评论</span>
                        <el-button type="primary" plain size="small" @click="goLogin">去登录</el-button>
                    </div>

                    <div v-if="commentLoading" class="comment-loading">
                        <el-skeleton :rows="2" animated />
                    </div>
                    <template v-else>
                        <div v-for="item in commentList" :key="item.id" class="comment-item">
                            <div class="comment-avatar">{{ (item.nickname || '匿').charAt(0) }}</div>
                            <div class="comment-main">
                                <div class="comment-top">
                                    <span class="comment-user">{{ item.nickname || '匿名用户' }}</span>
                                    <span class="comment-time">{{ formatTime(item.createTime) }}</span>
                                    <span
                                        v-if="isLoggedIn && !isAdmin && item.userId !== currentUserId"
                                        class="comment-report"
                                        @click="openReport('COMMENT', item.id)"
                                    >举报</span>
                                    <span
                                        v-else-if="isLoggedIn && !isAdmin && item.userId === currentUserId"
                                        class="comment-delete"
                                        @click="handleDeleteComment(item)"
                                    >删除</span>
                                </div>
                                <p class="comment-text">{{ item.content }}</p>
                            </div>
                        </div>
                        <el-empty v-if="!commentList.length" description="还没有评论，来说两句吧" :image-size="72" />
                    </template>

                    <div v-if="commentTotal > commentPageSize" class="comment-pagination">
                        <el-pagination
                            v-model:current-page="commentPageNum"
                            :page-size="commentPageSize"
                            :total="commentTotal"
                            layout="prev, pager, next"
                            background
                            @current-change="loadComments"
                        />
                    </div>
                </section>
            </template>

            <el-empty v-else-if="!loading" description="帖子不存在或已被删除" />

            <el-dialog v-model="reportVisible" title="举报内容" width="460px">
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
        </div>
    </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowDown, ChatDotRound, Loading, Warning } from '@element-plus/icons-vue'
import { marked } from 'marked'
import DOMPurify from 'dompurify'
import { deletePost, getPostDetail } from '@/api/post'
import { getCommentList, addComment, deleteComment } from '@/api/comment'
import { toggleLike } from '@/api/like'
import { toggleFavorite } from '@/api/favorite'
import { aiSummary } from '@/api/ai'
import { submitReport } from '@/api/content'
import { formatTime, getColumnBadge, isAdminUser, REPORT_REASONS } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const postId = computed(() => route.params.id)

const loading = ref(false)
const postInfo = ref(null)
const commentCardRef = ref(null)
const isLiked = ref(false)
const isFavorited = ref(false)
const likeLoading = ref(false)

const commentList = ref([])
const commentTotal = ref(0)
const commentPageNum = ref(1)
const commentPageSize = ref(10)
const commentLoading = ref(false)
const commentText = ref('')
const commentSubmitting = ref(false)

const showSummary = ref(false)
const summaryLoading = ref(false)
const summaryContent = ref('')
const summaryError = ref('')

const isLoggedIn = computed(() => !!localStorage.getItem('token'))
const isAdmin = ref(isAdminUser())
const currentUserId = Number(localStorage.getItem('userId') || 0)
const postTags = computed(() => postInfo.value?.tags || [])
const postImages = computed(() => {
    const images = postInfo.value?.images
    if (Array.isArray(images) && images.length) return images
    return postInfo.value?.coverImage ? [postInfo.value.coverImage] : []
})
const badge = computed(() => getColumnBadge(postInfo.value))
const isOwner = computed(() => {
    return !!postInfo.value && currentUserId && Number(postInfo.value.userId) === currentUserId
})

const goBack = () => {
    if (window.history.length > 1) router.back()
    else router.push('/home')
}
const goLogin = () => router.push({ path: '/login', query: { redirect: route.fullPath } })
const scrollToComments = () => commentCardRef.value?.scrollIntoView({ behavior: 'smooth' })
const goToChat = () => router.push({ path: '/chat', query: { to: postInfo.value.userId } })

// 举报
const reportVisible = ref(false)
const reportSubmitting = ref(false)
const reportTarget = ref({ type: 'POST', id: null })
const reportForm = reactive({ reason: '', detail: '' })

const openReport = (type, id) => {
    if (!isLoggedIn.value) {
        ElMessage.warning('请先登录再举报')
        goLogin()
        return
    }
    reportTarget.value = { type, id }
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
            targetType: reportTarget.value.type,
            targetId: reportTarget.value.id,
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

const renderMarkdown = (content) => {
    if (!content) return ''
    return DOMPurify.sanitize(marked.parse(content))
}

const loadPost = async () => {
    loading.value = true
    try {
        const res = await getPostDetail(postId.value)
        postInfo.value = res.data
        isLiked.value = res.data?.hasLiked || false
        isFavorited.value = res.data?.isFavorited || false
    } catch {
        postInfo.value = null
    } finally {
        loading.value = false
    }
}

const loadComments = async () => {
    commentLoading.value = true
    try {
        const res = await getCommentList({
            postId: postId.value,
            pageNum: commentPageNum.value,
            pageSize: commentPageSize.value
        })
        commentList.value = res.data?.records || []
        commentTotal.value = res.data?.total || 0
    } catch {
        commentList.value = []
        commentTotal.value = 0
    } finally {
        commentLoading.value = false
    }
}

const submitComment = async () => {
    const content = commentText.value.trim()
    if (!content) {
        ElMessage.warning('评论内容不能为空')
        return
    }
    commentSubmitting.value = true
    try {
        await addComment({ postId: postId.value, content })
        ElMessage.success('评论成功')
        commentText.value = ''
        commentPageNum.value = 1
        await loadComments()
        if (postInfo.value) {
            postInfo.value.commentCount = (postInfo.value.commentCount || 0) + 1
        }
    } catch {
        // 错误提示已由请求拦截器统一处理
    } finally {
        commentSubmitting.value = false
    }
}

const handleDeleteComment = async (item) => {
    try {
        await ElMessageBox.confirm('删除后将无法恢复，确定删除这条评论吗？', '提示', {
            confirmButtonText: '删除',
            cancelButtonText: '取消',
            type: 'warning'
        })
    } catch {
        return
    }
    try {
        await deleteComment(item.id)
        ElMessage.success('已删除')
        commentList.value = commentList.value.filter((comment) => comment.id !== item.id)
        commentTotal.value = Math.max(0, commentTotal.value - 1)
        if (postInfo.value) {
            postInfo.value.commentCount = Math.max(0, (postInfo.value.commentCount || 0) - 1)
        }
    } catch {
        // 错误提示已由请求拦截器统一处理
    }
}

const handleLike = async () => {
    if (!isLoggedIn.value) {
        ElMessage.warning('请先登录')
        goLogin()
        return
    }
    if (likeLoading.value) return
    likeLoading.value = true
    try {
        const res = await toggleLike(postId.value)
        const liked = !String(res.data || '').includes('取消')
        isLiked.value = liked
        if (postInfo.value) {
            postInfo.value.likeCount = Math.max(
                0,
                (postInfo.value.likeCount || 0) + (liked ? 1 : -1)
            )
        }
    } finally {
        likeLoading.value = false
    }
}

const handleFavorite = async () => {
    if (!isLoggedIn.value) {
        ElMessage.warning('请先登录')
        goLogin()
        return
    }
    try {
        const res = await toggleFavorite(postId.value)
        const favorited = !String(res.data || '').includes('取消')
        isFavorited.value = favorited
        ElMessage.success(res.msg || (favorited ? '收藏成功' : '取消收藏'))
    } catch {
        // 错误提示已由请求拦截器统一处理
    }
}

const handleDelete = async () => {
    try {
        await ElMessageBox.confirm('删除后将无法恢复，确定删除这篇帖子吗？', '提示', {
            confirmButtonText: '删除',
            cancelButtonText: '取消',
            type: 'warning'
        })
    } catch {
        return
    }
    try {
        await deletePost(postId.value)
        ElMessage.success('已删除')
        router.replace('/my-posts')
    } catch {
        // 错误提示已由请求拦截器统一处理
    }
}

const toggleSummary = () => {
    if (showSummary.value) {
        showSummary.value = false
        return
    }
    showSummary.value = true
    if (summaryContent.value || summaryError.value) return
    generateSummary()
}

const generateSummary = async () => {
    summaryLoading.value = true
    summaryError.value = ''
    try {
        const res = await aiSummary(postId.value)
        summaryContent.value = res.data
    } catch {
        summaryError.value = 'AI 服务暂时不可用，请稍后再试'
    } finally {
        summaryLoading.value = false
    }
}

onMounted(() => {
    loadPost()
    loadComments()
})
</script>

<style scoped>
.detail-page {
    background: var(--c-bg-page);
    min-height: 100%;
    transition: background var(--dur) var(--ease);
}
.detail-inner {
    max-width: 820px;
    margin: 0 auto;
    padding: 16px 20px 130px;
}
.back-row {
    margin-bottom: 10px;
}
.back-link {
    font-size: 13.5px;
    color: var(--c-text-2);
    cursor: pointer;
}
.back-link:hover {
    color: var(--brand-primary);
}
.detail-skeleton {
    background: var(--c-bg-panel);
    border: 1px solid var(--c-border);
    border-radius: var(--radius-l);
    padding: 24px;
}

.detail-card,
.comment-card {
    background: var(--c-bg-panel);
    border: 1px solid var(--c-border);
    border-radius: var(--radius-l);
    padding: 24px 26px;
    box-shadow: var(--shadow-1);
    transition: background var(--dur) var(--ease), border-color var(--dur) var(--ease);
}
.comment-card {
    margin-top: 14px;
}

.post-head {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-bottom: 16px;
}
.author-avatar {
    background: var(--brand-primary-soft);
    color: var(--brand-primary);
    font-weight: 600;
    cursor: pointer;
    flex-shrink: 0;
}
.author-info {
    display: flex;
    flex-direction: column;
    gap: 2px;
}
.author-name {
    font-size: var(--text-md);
    font-weight: 500;
    color: var(--c-text-1);
    cursor: pointer;
}
.author-name:hover {
    color: var(--brand-primary);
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
    margin-left: 6px;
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
.owner-actions,
.chat-btn {
    margin-left: auto;
}
.delete-btn {
    color: var(--c-danger);
}

.post-title {
    font-size: var(--text-3xl);
    line-height: 1.4;
    font-weight: 700;
    color: var(--c-text-1);
    margin-bottom: 8px;
    letter-spacing: 0.2px;
}
.post-meta {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 12.5px;
    color: var(--c-text-3);
    margin-bottom: 14px;
    font-variant-numeric: tabular-nums;
}
.post-meta .dot {
    color: var(--c-border-strong);
}

.post-gallery {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
    gap: 10px;
    margin-bottom: 16px;
}
.gallery-item {
    width: 100%;
    height: 200px;
    border-radius: var(--radius-m);
    overflow: hidden;
    border: 1px solid var(--c-border);
    background: var(--c-bg-soft);
    cursor: zoom-in;
}

.post-content {
    font-size: var(--text-lg);
    line-height: 1.8;
    color: var(--c-text-2);
    white-space: pre-wrap;
    word-break: break-word;
}

.post-tags {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    margin-top: 18px;
}
.tag-chip {
    font-size: 12.5px;
    color: var(--brand-primary);
    background: var(--brand-primary-soft);
    border: 1px solid transparent;
    border-radius: var(--radius-pill);
    padding: 3px 11px;
    cursor: pointer;
    transition: background var(--dur) var(--ease), border-color var(--dur) var(--ease);
}
.tag-chip:hover {
    border-color: var(--brand-primary);
}

.action-bar {
    display: flex;
    align-items: center;
    gap: 26px;
    margin-top: 18px;
    padding-top: 14px;
    border-top: 1px solid var(--c-border);
}
.action-btn {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    border: none;
    background: none;
    padding: 2px 0;
    font-size: 13.5px;
    color: var(--c-text-3);
    cursor: pointer;
    font-family: inherit;
    transition: color var(--dur) var(--ease);
}
.action-btn:hover {
    color: var(--brand-primary);
}
.action-btn.active {
    color: var(--brand-primary);
}
.like-symbol,
.fav-symbol {
    font-size: 18px;
    line-height: 1;
}
.action-btn.active .like-symbol {
    color: #ef4444;
}
.fav-symbol {
    color: var(--c-text-3);
}
.action-btn.active .fav-symbol {
    color: #f59e0b;
}
.action-btn.readonly {
    cursor: default;
}

.ai-summary {
    margin-top: 18px;
    border: 1px solid color-mix(in srgb, var(--brand-ai) 18%, var(--c-border));
    background: linear-gradient(135deg, var(--brand-ai-soft) 0%, var(--c-bg-panel) 100%);
    border-radius: var(--radius-m);
    overflow: hidden;
}
.ai-head {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 11px 14px;
    cursor: pointer;
    user-select: none;
}
.ai-badge {
    font-size: 11px;
    font-weight: 700;
    color: #fff;
    background: var(--brand-ai-grad);
    border-radius: 5px;
    padding: 1px 6px;
}
.ai-title {
    font-size: 13.5px;
    font-weight: 600;
    color: var(--c-text-1);
}
.ai-tip {
    font-size: var(--text-xs);
    color: var(--c-text-3);
    margin-left: auto;
}
.arrow {
    font-size: 14px;
    color: var(--c-text-3);
    transition: transform 0.25s;
}
.arrow.expanded {
    transform: rotate(180deg);
}
.ai-body {
    padding: 0 14px 14px;
}
.ai-loading {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: var(--text-sm);
    color: var(--c-text-2);
    padding: 6px 0;
}
.ai-content {
    font-size: 13.5px;
    line-height: 1.7;
    color: var(--c-text-2);
}
.ai-content :deep(p) {
    margin-bottom: 8px;
}
.ai-error {
    font-size: var(--text-sm);
    color: var(--c-danger);
}
.ai-empty {
    font-size: var(--text-sm);
    color: var(--c-text-3);
}

.comment-head {
    display: flex;
    align-items: baseline;
    gap: 8px;
    margin-bottom: 14px;
}
.comment-head h2 {
    font-size: var(--text-lg);
    font-weight: 600;
    color: var(--c-text-1);
}
.comment-total {
    font-size: var(--text-sm);
    color: var(--c-text-3);
    font-variant-numeric: tabular-nums;
}
.comment-editor {
    margin-bottom: 20px;
}
.editor-actions {
    display: flex;
    justify-content: flex-end;
    margin-top: 10px;
}
.comment-login-tip {
    display: flex;
    align-items: center;
    justify-content: space-between;
    background: var(--c-bg-soft);
    border: 1px solid var(--c-border);
    border-radius: var(--radius-m);
    padding: 14px 16px;
    font-size: 13.5px;
    color: var(--c-text-2);
    margin-bottom: 18px;
}
.comment-loading {
    padding: 10px 0;
}
.comment-item {
    display: flex;
    gap: 12px;
    padding: 14px 0;
    border-bottom: 1px solid var(--c-border);
}
.comment-avatar {
    width: 32px;
    height: 32px;
    border-radius: 50%;
    background: var(--brand-primary-soft);
    color: var(--brand-primary);
    font-size: 13px;
    font-weight: 600;
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
}
.comment-main {
    flex: 1;
    min-width: 0;
}
.comment-top {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-bottom: 4px;
}
.comment-user {
    font-size: 13.5px;
    font-weight: 500;
    color: var(--c-text-1);
}
.comment-time {
    font-size: var(--text-xs);
    color: var(--c-text-3);
}
.comment-report {
    margin-left: auto;
    font-size: var(--text-xs);
    color: var(--c-text-3);
    cursor: pointer;
}
.comment-report:hover {
    color: var(--c-danger);
}
.comment-delete {
    margin-left: auto;
    font-size: var(--text-xs);
    color: var(--c-text-3);
    cursor: pointer;
}
.comment-delete:hover {
    color: var(--c-danger);
}
.report-btn {
    margin-left: auto;
}
.report-btn:hover {
    color: var(--c-danger);
}
.report-select {
    width: 100%;
}
.comment-text {
    font-size: 13.5px;
    line-height: 1.65;
    color: var(--c-text-2);
    white-space: pre-wrap;
    word-break: break-word;
}
.comment-pagination {
    display: flex;
    justify-content: center;
    margin-top: 18px;
}

@media (max-width: 640px) {
    .detail-inner {
        padding: 12px 12px 40px;
    }
    .detail-card,
    .comment-card {
        padding: 18px 16px;
    }
    .post-title {
        font-size: var(--text-2xl);
    }
    .ai-tip {
        display: none;
    }
}
</style>
