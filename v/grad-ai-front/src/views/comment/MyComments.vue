<template>
    <div class="page-container">
        <div class="page-header">
            <h1 class="page-title">我的评论</h1>
            <p class="page-desc">共 {{ total }} 条评论</p>
        </div>

        <template v-if="loading">
            <div v-for="i in 3" :key="i" class="skeleton-card panel">
                <el-skeleton :rows="3" animated />
            </div>
        </template>
        <template v-else>
            <div v-for="item in list" :key="item.id" class="comment-card panel">
                <div class="comment-head">
                    <span
                        class="comment-target"
                        :class="{ clickable: item.postTitle !== '帖子已删除' }"
                        @click="openPost(item)"
                    >《{{ item.postTitle || '帖子已删除' }}》</span>
                    <span class="comment-time">{{ formatTime(item.createTime) }}</span>
                </div>
                <p class="comment-content">{{ item.content }}</p>
                <div class="comment-actions">
                    <el-button text size="small" class="delete-btn" @click="handleDelete(item)">删除</el-button>
                </div>
            </div>
            <div v-if="!list.length" class="empty-panel panel">
                <el-empty description="还没有发表过评论" :image-size="82" />
            </div>
        </template>

        <div v-if="total > pageSize" class="pagination-wrap">
            <el-pagination
                v-model:current-page="pageNum"
                :page-size="pageSize"
                :total="total"
                layout="prev, pager, next"
                background
                @current-change="load"
            />
        </div>
    </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { deleteComment, getMyComments } from '@/api/comment'
import { formatTime } from '@/utils/format'

const router = useRouter()
const list = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const loading = ref(false)

const openPost = (item) => {
    if (item.postTitle === '帖子已删除') return
    router.push(`/post/detail/${item.postId}`)
}

const load = async () => {
    loading.value = true
    try {
        const res = await getMyComments({ pageNum: pageNum.value, pageSize: pageSize.value })
        list.value = res.data?.records || []
        total.value = res.data?.total || 0
    } catch {
        ElMessage.error('加载评论失败')
        list.value = []
        total.value = 0
    } finally {
        loading.value = false
    }
}

const handleDelete = async (item) => {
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
        await load()
    } catch {
        // 错误提示已由请求拦截器统一处理
    }
}

onMounted(load)
</script>

<style scoped>
.skeleton-card {
    padding: 20px;
    margin-bottom: 12px;
}
.comment-card {
    padding: 16px 18px;
    margin-bottom: 12px;
}
.comment-head {
    display: flex;
    align-items: baseline;
    justify-content: space-between;
    gap: 12px;
}
.comment-target {
    font-size: 13.5px;
    color: var(--c-text-2);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
}
.comment-target.clickable {
    color: var(--brand-primary);
    cursor: pointer;
}
.comment-target.clickable:hover {
    text-decoration: underline;
}
.comment-time {
    flex-shrink: 0;
    font-size: 12.5px;
    color: var(--c-text-3);
}
.comment-content {
    margin-top: 10px;
    font-size: 14.5px;
    color: var(--c-text-1);
    line-height: 1.7;
    word-break: break-word;
}
.comment-actions {
    display: flex;
    justify-content: flex-end;
    margin-top: 6px;
}
.delete-btn {
    color: var(--c-text-3);
}
.delete-btn:hover {
    color: var(--c-danger);
}
.empty-panel {
    padding: 26px 20px 36px;
}
.pagination-wrap {
    display: flex;
    justify-content: center;
    margin-top: 20px;
}
</style>
