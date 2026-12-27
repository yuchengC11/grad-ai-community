<template>
    <div class="tag-page">
        <div class="tag-inner">
            <div class="tag-banner">
                <div class="tag-copy">
                    <span class="tag-eyebrow">话题</span>
                    <h1 class="tag-name">#{{ tagInfo?.name || '话题' }}</h1>
                    <p class="tag-meta">
                        <template v-if="tagInfo">
                            共 {{ total }} 篇帖子 · {{ tagInfo.useCount || 0 }} 次使用
                        </template>
                        <template v-else>正在加载话题…</template>
                    </p>
                </div>
                <el-button type="primary" class="join-btn" @click="goPublish">参与讨论</el-button>
            </div>

            <div class="feed-toolbar">
                <span class="feed-name">话题帖子</span>
                <div class="sort-switch">
                    <button class="sort-btn" :class="{ active: sort === 'new' }" @click="changeSort('new')">最新</button>
                    <button class="sort-btn" :class="{ active: sort === 'hot' }" @click="changeSort('hot')">最热</button>
                </div>
            </div>

            <template v-if="loading">
                <div v-for="i in 3" :key="i" class="skeleton-card">
                    <el-skeleton :rows="3" animated />
                </div>
            </template>

            <template v-else>
                <PostCard v-for="item in list" :key="item.id" :post="item" />
                <div v-if="!list.length" class="empty-wrap">
                    <el-empty :description="notFound ? '话题不存在或已停用' : '这个话题下还没有帖子'" />
                    <el-button v-if="!notFound" type="primary" @click="goPublish">发布第一篇</el-button>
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
    </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import PostCard from '@/components/PostCard.vue'
import { getTagList, getTagPosts } from '@/api/tag'

const route = useRoute()
const router = useRouter()

const tagId = computed(() => route.params.id)
const tagInfo = ref(null)
const list = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const sort = ref('new')
const loading = ref(false)
const notFound = ref(false)

const loadTagInfo = async () => {
    try {
        const res = await getTagList()
        tagInfo.value = (res.data || []).find((tag) => String(tag.id) === String(tagId.value)) || null
    } catch {
        tagInfo.value = null
    }
}

const getList = async () => {
    loading.value = true
    notFound.value = false
    try {
        const res = await getTagPosts(tagId.value, {
            pageNum: pageNum.value,
            pageSize: pageSize.value,
            sort: sort.value
        })
        list.value = res.data?.records || []
        total.value = res.data?.total || 0
    } catch {
        list.value = []
        total.value = 0
        notFound.value = true
    } finally {
        loading.value = false
    }
}

const changeSort = (value) => {
    if (sort.value === value) return
    sort.value = value
    pageNum.value = 1
    getList()
}

const goPublish = () => {
    if (!localStorage.getItem('token')) {
        ElMessage.warning('请先登录再发布')
        router.push({ path: '/login', query: { redirect: `/post/add?tagId=${tagId.value}` } })
        return
    }
    router.push({ path: '/post/add', query: { tagId: tagId.value, categoryId: tagInfo.value?.categoryId } })
}

const reload = () => {
    pageNum.value = 1
    sort.value = 'new'
    loadTagInfo()
    getList()
    window.scrollTo({ top: 0 })
}

watch(() => route.params.id, (id) => {
    if (id) reload()
})

onMounted(reload)
</script>

<style scoped>
.tag-page {
    background: var(--c-bg-soft);
    min-height: 100%;
}
.tag-inner {
    max-width: 860px;
    margin: 0 auto;
    padding: 20px 20px 50px;
}

.tag-banner {
    background: var(--c-bg-panel);
    border: 1px solid var(--c-border);
    border-radius: 14px;
    padding: 26px 28px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 20px;
    position: relative;
    overflow: hidden;
}
.tag-banner::before {
    content: '';
    position: absolute;
    inset: 0;
    background: var(--brand-primary-soft);
    opacity: 0.6;
    pointer-events: none;
}
.tag-copy {
    position: relative;
}
.tag-eyebrow {
    font-size: 12.5px;
    font-weight: 600;
    color: var(--brand-primary);
    letter-spacing: 0.5px;
}
.tag-name {
    font-size: 26px;
    font-weight: 700;
    color: var(--c-text-1);
    margin: 6px 0;
    word-break: break-word;
}
.tag-meta {
    font-size: 13px;
    color: var(--c-text-2);
}
.join-btn {
    position: relative;
    border-radius: 999px;
    padding: 9px 20px;
    flex-shrink: 0;
}

.feed-toolbar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin: 18px 0 12px;
    padding: 0 2px;
}
.feed-name {
    font-size: 16px;
    font-weight: 600;
    color: var(--c-text-1);
}
.sort-switch {
    display: flex;
    background: var(--c-bg-panel);
    border: 1px solid var(--c-border);
    border-radius: 999px;
    padding: 3px;
}
.sort-btn {
    border: none;
    background: transparent;
    font-size: 13px;
    color: var(--c-text-2);
    padding: 4px 14px;
    border-radius: 999px;
    cursor: pointer;
    font-family: inherit;
    transition: background 0.2s, color 0.2s;
}
.sort-btn.active {
    background: var(--brand-primary);
    color: #fff;
    font-weight: 500;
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
    display: flex;
    flex-direction: column;
    align-items: center;
}
.pagination-wrap {
    display: flex;
    justify-content: center;
    margin-top: 20px;
}

@media (max-width: 600px) {
    .tag-inner {
        padding: 12px 12px 40px;
    }
    .tag-banner {
        padding: 20px;
        flex-direction: column;
        align-items: flex-start;
    }
    .tag-name {
        font-size: 22px;
    }
}
</style>
