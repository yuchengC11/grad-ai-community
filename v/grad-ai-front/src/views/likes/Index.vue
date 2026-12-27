<template>
    <div class="page-container">
        <div class="page-header">
            <h1 class="page-title">我的点赞</h1>
            <p class="page-desc">共 {{ total }} 篇点赞过的帖子</p>
        </div>

        <template v-if="loading">
            <div v-for="i in 3" :key="i" class="skeleton-card">
                <el-skeleton :rows="3" animated />
            </div>
        </template>
        <template v-else>
            <PostCard v-for="item in list" :key="item.id" :post="item" />
            <div v-if="!list.length" class="empty-panel panel">
                <el-empty description="还没有点赞的帖子" :image-size="82" />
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
import { onActivated, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import PostCard from '@/components/PostCard.vue'
import { getLikedPosts } from '@/api/post'

const list = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const loading = ref(false)

const getList = async () => {
    loading.value = true
    try {
        const res = await getLikedPosts({
            pageNum: pageNum.value,
            pageSize: pageSize.value
        })
        total.value = res.data?.total || 0
        // 过滤掉已取消点赞但 MySQL 尚未同步的残留
        list.value = (res.data?.records || []).filter((item) => item.hasLiked !== false)
    } catch {
        ElMessage.error('加载点赞列表失败')
        list.value = []
        total.value = 0
    } finally {
        loading.value = false
    }
}

onMounted(getList)
onActivated(getList)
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
}
.pagination-wrap {
    display: flex;
    justify-content: center;
    margin-top: 20px;
}
</style>
