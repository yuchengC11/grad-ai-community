<template>
    <div class="page-container">
        <div class="page-header">
            <h1 class="page-title">我的收藏</h1>
            <p class="page-desc">共 {{ total }} 篇收藏的帖子</p>
        </div>

        <template v-if="loading">
            <div v-for="i in 3" :key="i" class="skeleton-card">
                <el-skeleton :rows="3" animated />
            </div>
        </template>
        <template v-else>
            <PostCard v-for="item in list" :key="item.id" :post="item" />
            <div v-if="!list.length" class="empty-panel panel">
                <el-empty description="还没有收藏的帖子" :image-size="82" />
            </div>
        </template>

        <div v-if="total > pageSize" class="pagination-wrap">
            <el-pagination
                v-model:current-page="pageNum"
                :page-size="pageSize"
                :total="total"
                layout="prev, pager, next"
                background
                @current-change="handlePageChange"
            />
        </div>
    </div>
</template>

<script setup>
import { onActivated, onBeforeUnmount, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import PostCard from '@/components/PostCard.vue'
import { getFavorites } from '@/api/favorite'

const list = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const loading = ref(false)

const getList = async (force = false) => {
    if (!force && list.value.length > 0) return
    loading.value = true
    try {
        const res = await getFavorites({ pageNum: pageNum.value, pageSize: pageSize.value })
        list.value = res.data?.records || []
        total.value = res.data?.total || 0
        sessionStorage.removeItem('favorites_need_refresh')
    } catch {
        ElMessage.error('加载收藏失败')
        list.value = []
        total.value = 0
    } finally {
        loading.value = false
    }
}

const handleVisibilityChange = () => {
    if (!document.hidden && sessionStorage.getItem('favorites_need_refresh') === '1') {
        getList(true)
    }
}

// 翻页时忽略缓存逻辑，强制刷新
const handlePageChange = () => {
    getList(true)
}

onMounted(() => {
    getList(true)
    document.addEventListener('visibilitychange', handleVisibilityChange)
})
onActivated(() => getList(true))
onBeforeUnmount(() => document.removeEventListener('visibilitychange', handleVisibilityChange))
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
