<template>
    <div class="search-page">
        <div class="search-inner">
            <div class="search-head">
                <h1>搜索结果</h1>
                <p v-if="keyword">“{{ keyword }}” 共 {{ total }} 篇帖子</p>
                <p v-else>在上方搜索框输入关键词，查找帖子与话题</p>
            </div>

            <div v-if="!keyword" class="history-panel">
                <div class="history-head">
                    <span class="history-title">最近搜索</span>
                    <button v-if="history.length" class="history-clear" @click="handleClearHistory">清空记录</button>
                </div>
                <div v-if="history.length" class="history-tags">
                    <span
                        v-for="item in history"
                        :key="item"
                        class="history-tag"
                        @click="searchFromHistory(item)"
                    >{{ item }}</span>
                </div>
                <p v-else class="history-empty">还没有搜索记录，试试搜索感兴趣的话题吧</p>
            </div>

            <template v-if="loading">
                <div v-for="i in 3" :key="i" class="skeleton-card">
                    <el-skeleton :rows="3" animated />
                </div>
            </template>

            <template v-else>
                <PostCard v-for="item in list" :key="item.id" :post="item" />
                <div v-if="keyword && !list.length" class="empty-wrap">
                    <el-empty description="没有找到相关帖子，换个关键词试试" />
                </div>
            </template>

            <div v-if="total > pageSize" class="pagination-wrap">
                <el-pagination
                    v-model:current-page="pageNum"
                    :page-size="pageSize"
                    :total="total"
                    layout="prev, pager, next"
                    background
                    @current-change="doSearch"
                />
            </div>
        </div>
    </div>
</template>

<script setup>
import { onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import PostCard from '@/components/PostCard.vue'
import { searchPosts } from '@/api/post'
import { addSearchHistory, clearSearchHistory, getSearchHistory } from '@/utils/searchHistory'

const route = useRoute()
const router = useRouter()

const keyword = ref('')
const history = ref(getSearchHistory())
const list = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const loading = ref(false)

const doSearch = async () => {
    const kw = keyword.value.trim()
    if (!kw) {
        ElMessage.warning('请输入搜索关键词')
        return
    }
    router.replace({ query: { keyword: kw } })
    history.value = addSearchHistory(kw)
    loading.value = true
    try {
        const res = await searchPosts({
            keyword: kw,
            pageNum: pageNum.value,
            pageSize: pageSize.value
        })
        list.value = res.data?.records || []
        total.value = res.data?.total || 0
    } catch {
        list.value = []
        total.value = 0
    } finally {
        loading.value = false
    }
}

const searchFromHistory = (item) => {
    router.replace({ path: '/search', query: { keyword: item } })
}

const handleClearHistory = () => {
    clearSearchHistory()
    history.value = []
    ElMessage.success('已清空搜索记录')
}

const syncFromRoute = () => {
    keyword.value = route.query.keyword || ''
    pageNum.value = 1
    if (keyword.value) doSearch()
    else {
        list.value = []
        total.value = 0
    }
}

watch(() => route.query.keyword, syncFromRoute)
onMounted(syncFromRoute)
</script>

<style scoped>
.search-page {
    background: var(--c-bg-soft);
    min-height: 100%;
}
.search-inner {
    max-width: 860px;
    margin: 0 auto;
    padding: 20px 20px 50px;
}
.search-head {
    margin-bottom: 16px;
}
.search-head h1 {
    font-size: 20px;
    font-weight: 700;
    color: var(--c-text-1);
    margin-bottom: 4px;
}
.search-head p {
    font-size: 13px;
    color: var(--c-text-2);
}
.history-panel {
    background: var(--c-bg-panel);
    border: 1px solid var(--c-border);
    border-radius: 12px;
    padding: 16px 18px;
    margin-bottom: 14px;
}
.history-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
}
.history-title {
    font-size: 14px;
    font-weight: 600;
    color: var(--c-text-1);
}
.history-clear {
    border: none;
    background: none;
    padding: 0;
    font-size: 12.5px;
    color: var(--c-text-3);
    cursor: pointer;
    font-family: inherit;
}
.history-clear:hover {
    color: var(--c-danger);
}
.history-tags {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    margin-top: 12px;
}
.history-tag {
    font-size: 13px;
    color: var(--c-text-2);
    background: var(--c-bg-soft);
    border: 1px solid var(--c-border);
    border-radius: 999px;
    padding: 4px 14px;
    cursor: pointer;
    transition: all 0.2s;
}
.history-tag:hover {
    color: var(--brand-primary);
    border-color: var(--c-border-strong);
    background: var(--brand-primary-soft);
}
.history-empty {
    margin-top: 10px;
    font-size: 13px;
    color: var(--c-text-3);
}
.skeleton-card {
    background: var(--c-bg-panel);
    border-radius: 12px;
    padding: 20px;
    margin-bottom: 12px;
}
.empty-wrap {
    background: var(--c-bg-panel);
    border: 1px solid var(--c-border);
    border-radius: 12px;
    padding: 30px 20px 40px;
}
.pagination-wrap {
    display: flex;
    justify-content: center;
    margin-top: 20px;
}
@media (max-width: 600px) {
    .search-inner {
        padding: 14px 12px 40px;
    }
}
</style>
