<template>
    <div class="page-container">
        <div class="page-header">
            <h1 class="page-title">我的帖子</h1>
            <p class="page-desc">共发布 {{ total }} 篇帖子</p>
        </div>

        <template v-if="loading">
            <div v-for="i in 3" :key="i" class="skeleton-card">
                <el-skeleton :rows="3" animated />
            </div>
        </template>
        <template v-else>
            <PostCard v-for="item in list" :key="item.id" :post="item">
                <template #actions>
                    <button class="owner-btn" @click.stop="$router.push(`/post/edit/${item.id}`)">编辑</button>
                    <button class="owner-btn danger" @click.stop="handleDelete(item.id)">删除</button>
                </template>
            </PostCard>
            <div v-if="!list.length" class="empty-panel panel">
                <el-empty description="还没有发布过帖子" :image-size="82" />
                <el-button type="primary" @click="$router.push('/post/add')">去发布</el-button>
            </div>
        </template>

        <div v-if="total > pageSize" class="pagination-wrap">
            <el-pagination
                v-model:current-page="pageNum"
                :page-size="pageSize"
                :total="total"
                layout="prev, pager, next"
                background
                @current-change="getList"
            />
        </div>
    </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PostCard from '@/components/PostCard.vue'
import { deletePost, getMyPosts } from '@/api/post'

const list = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const loading = ref(false)

const getList = async () => {
    loading.value = true
    try {
        const res = await getMyPosts({ pageNum: pageNum.value, pageSize: pageSize.value })
        list.value = res.data?.records || []
        total.value = res.data?.total || 0
    } catch {
        ElMessage.error('加载我的帖子失败')
        list.value = []
        total.value = 0
    } finally {
        loading.value = false
    }
}

const handleDelete = async (postId) => {
    try {
        await ElMessageBox.confirm('删除后不可恢复，确定删除这篇帖子吗？', '提示', {
            confirmButtonText: '删除',
            cancelButtonText: '取消',
            type: 'warning'
        })
    } catch {
        return
    }
    try {
        await deletePost(postId)
        ElMessage.success('删除成功')
        list.value = list.value.filter((item) => item.id !== postId)
        total.value = Math.max(0, total.value - 1)
        if (list.value.length === 0 && pageNum.value > 1) {
            pageNum.value--
            getList()
        }
    } catch {
        // 错误提示已由请求拦截器统一处理
    }
}

onMounted(getList)
</script>

<style scoped>
.skeleton-card {
    background: var(--c-bg-panel);
    border-radius: 12px;
    padding: 20px;
    margin-bottom: 12px;
}
.empty-panel {
    padding: 26px 20px 36px;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 8px;
}
.owner-btn {
    border: none;
    background: none;
    padding: 2px 0;
    font-size: 12.5px;
    color: var(--c-text-2);
    cursor: pointer;
    font-family: inherit;
    transition: color 0.2s;
}
.owner-btn:hover {
    color: var(--brand-primary);
}
.owner-btn.danger {
    color: var(--c-danger);
}
.pagination-wrap {
    display: flex;
    justify-content: center;
    margin-top: 20px;
}
</style>
