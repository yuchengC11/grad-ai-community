<template>
    <div class="home-page">
        <div class="home-inner">
            <section v-if="banners.length" class="banner-wrap">
                <el-carousel height="200px" :interval="5000" arrow="hover">
                    <el-carousel-item v-for="item in banners" :key="item.id">
                        <img
                            :src="item.imageUrl"
                            :alt="item.title || '社区活动'"
                            class="banner-img"
                            @click="openBanner(item)"
                        />
                    </el-carousel-item>
                </el-carousel>
            </section>

            <section class="hero">
                <h1 class="hero-title">{{ hero.title }}</h1>
                <p class="hero-sub">{{ hero.sub }}</p>
                <span class="hero-meta">已有 {{ total }} 篇相关经验</span>
            </section>

            <div class="category-chips">
                <span
                    v-for="tab in CATEGORY_TABS"
                    :key="tab.key"
                    class="category-chip"
                    :class="{ active: currentTab === tab.key }"
                    @click="switchCategory(tab.key)"
                >{{ tab.label }}</span>
            </div>

            <div class="home-layout">
                <main class="feed">
                    <div class="feed-toolbar">
                        <div class="feed-title">
                            <span class="feed-name">{{ currentTabLabel }}</span>
                            <span class="feed-count">{{ total }} 篇</span>
                        </div>
                        <div class="sort-switch">
                            <button
                                class="sort-btn"
                                :class="{ active: sort === 'new' }"
                                @click="changeSort('new')"
                            >最新</button>
                            <button
                                class="sort-btn"
                                :class="{ active: sort === 'hot' }"
                                @click="changeSort('hot')"
                            >最热</button>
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
                            <el-empty description="这里还没有帖子，来发第一篇吧" />
                            <el-button type="primary" @click="goPublish">发布帖子</el-button>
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
                </main>

                <aside class="sidebar">
                    <section class="side-card">
                        <header class="side-head">
                            <h3>热门话题</h3>
                            <span class="side-sub">按使用量排序</span>
                        </header>
                        <ul v-if="hotTags.length" class="hot-list">
                            <li
                                v-for="(tag, index) in hotTags"
                                :key="tag.id"
                                class="hot-item"
                                @click="$router.push(`/tag/${tag.id}`)"
                            >
                                <span class="hot-rank" :class="{ top: index < 3 }">{{ index + 1 }}</span>
                                <span class="hot-name">#{{ tag.name }}</span>
                                <span class="hot-count">{{ tag.useCount || 0 }}</span>
                            </li>
                        </ul>
                        <p v-else class="side-empty">暂时还没有热门话题</p>
                    </section>

                    <section class="side-card ai-card">
                        <div class="ai-head">
                            <span class="ai-badge">AI</span>
                            <div class="ai-copy">
                                <h3>AI 助手</h3>
                                <p>不知道下一步怎么走？让 AI 帮你梳理</p>
                            </div>
                        </div>
                        <el-button class="ai-btn" @click="$router.push('/ai/chat')">去问问 AI</el-button>
                    </section>

                    <section class="side-card notice-card">
                        <header class="side-head">
                            <h3>社区公告</h3>
                        </header>
                        <ul v-if="announcements.length" class="notice-list">
                            <li v-for="item in announcements" :key="item.id">
                                <span class="notice-title">{{ item.title }}</span>
                                <span class="notice-content">{{ item.content }}</span>
                            </li>
                        </ul>
                        <p v-else class="side-empty">暂无公告</p>
                    </section>

                    <section class="side-card">
                        <header class="side-head">
                            <h3>最新招聘</h3>
                            <span class="side-more" @click="$router.push('/jobs')">查看全部</span>
                        </header>
                        <ul v-if="jobs.length" class="job-list">
                            <li
                                v-for="job in jobs"
                                :key="job.id"
                                class="job-item"
                                @click="$router.push('/jobs')"
                            >
                                <div class="job-main">
                                    <span class="job-position">{{ job.position }}</span>
                                    <span class="job-company">{{ job.company }}{{ job.location ? ' · ' + job.location : '' }}</span>
                                </div>
                                <span class="job-salary">{{ job.salary || '面议' }}</span>
                            </li>
                        </ul>
                        <p v-else class="side-empty">暂无招聘信息</p>
                    </section>
                </aside>
            </div>
        </div>
    </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import PostCard from '@/components/PostCard.vue'
import { getPostList } from '@/api/post'
import { getHotTags } from '@/api/tag'
import { getAnnouncements, getBanners, getJobs } from '@/api/content'
import { COLUMNS } from '@/utils/format'

const route = useRoute()
const router = useRouter()

const TAB_META = {
    home: {
        label: '首页',
        eyebrow: '毕业生互助社区',
        title: '毕业这一路，经验有人分享',
        sub: '求职、考研、考公，找到适合自己的下一步。'
    },
    jiuye: {
        label: '求职',
        eyebrow: '求职',
        title: '内推、面经、简历与 Offer',
        sub: '把求职路上的信息和经验分享出来，让下一个人少走弯路。'
    },
    kaoyan: {
        label: '考研',
        eyebrow: '考研',
        title: '初试复试，一起坚持到底',
        sub: '院校信息、备考资料、复习节奏，和研友互相打气。'
    },
    gongkao: {
        label: '考公',
        eyebrow: '考公',
        title: '选岗、笔试、面试，一次上岸',
        sub: '岗位选择、备考方法、上岸经验，都可以在这里交流。'
    }
}

const CATEGORY_TABS = [
    { key: 'home', label: '全部' },
    { key: 'jiuye', label: '求职' },
    { key: 'kaoyan', label: '考研' },
    { key: 'gongkao', label: '考公' }
]

const TAB_COLUMN_ID = COLUMNS.reduce((map, col) => {
    map[col.key] = col.id
    return map
}, {})

const currentTab = computed(() => TAB_META[route.query.tab] ? route.query.tab : 'home')
const hero = computed(() => TAB_META[currentTab.value])
const currentTabLabel = computed(() => (currentTab.value === 'home' ? '全部帖子' : `${TAB_META[currentTab.value].label}经验`))

const switchCategory = (key) => {
    if (currentTab.value === key) return
    router.push({ path: '/home', query: { tab: key } })
}

const list = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const loading = ref(false)
const sort = ref('new')
const hotTags = ref([])
const banners = ref([])
const announcements = ref([])
const jobs = ref([])

const getList = async () => {
    loading.value = true
    try {
        const params = {
            pageNum: pageNum.value,
            pageSize: pageSize.value,
            sort: sort.value
        }
        const columnId = TAB_COLUMN_ID[currentTab.value]
        if (columnId) params.parentCategoryId = columnId

        const res = await getPostList(params)
        list.value = res.data?.records || []
        total.value = res.data?.total || 0
    } catch {
        list.value = []
        total.value = 0
    } finally {
        loading.value = false
    }
}

const loadHotTags = async () => {
    try {
        const res = await getHotTags()
        hotTags.value = res.data || []
    } catch {
        hotTags.value = []
    }
}

const loadBanners = async () => {
    try {
        // 首页只展示「首页通用位」，栏目页展示对应栏目的轮播
        const columnId = TAB_COLUMN_ID[currentTab.value]
        const res = await getBanners(columnId ? { categoryId: columnId } : undefined)
        banners.value = (res.data || []).slice(0, 5)
    } catch {
        banners.value = []
    }
}

const loadAnnouncements = async () => {
    try {
        const res = await getAnnouncements()
        announcements.value = (res.data || []).slice(0, 5)
    } catch {
        announcements.value = []
    }
}

const loadJobs = async () => {
    try {
        const res = await getJobs({ pageNum: 1, pageSize: 4 })
        jobs.value = res.data?.records || []
    } catch {
        jobs.value = []
    }
}

const openBanner = (item) => {
    const url = (item.linkUrl || '').trim()
    if (!url) return
    if (url.startsWith('/')) {
        router.push(url)
    } else {
        window.open(url, '_blank', 'noopener')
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
        router.push({ path: '/login', query: { redirect: '/post/add' } })
        return
    }
    router.push('/post/add')
}

watch(
    () => route.query.tab,
    () => {
        pageNum.value = 1
        sort.value = 'new'
        getList()
        loadBanners()
        window.scrollTo({ top: 0, behavior: 'smooth' })
    }
)

onMounted(() => {
    getList()
    loadHotTags()
    loadBanners()
    loadAnnouncements()
    loadJobs()
})
</script>

<style scoped>
.home-page {
    background: var(--brand-bg);
    min-height: 100%;
}
.home-inner {
    width: min(max(80vw, 1100px), 1600px, 100%);
    margin: 0 auto;
    padding: 20px 20px 40px;
}

.hero {
    background: linear-gradient(120deg, #edf4fd 0%, #f7fbff 100%);
    border-radius: 16px;
    padding: 28px 30px;
    position: relative;
    overflow: hidden;
}
.hero::after {
    content: '';
    position: absolute;
    right: -40px;
    top: -60px;
    width: 180px;
    height: 180px;
    border-radius: 50%;
    background: rgba(40, 120, 208, 0.08);
    pointer-events: none;
}
.hero-title {
    font-size: 26px;
    line-height: 1.35;
    color: #0f172a;
    font-weight: 700;
    margin-bottom: 8px;
    position: relative;
}
.hero-sub {
    font-size: 14px;
    color: #5b6b82;
    line-height: 1.6;
    max-width: 640px;
    position: relative;
}
.hero-meta {
    display: inline-block;
    margin-top: 14px;
    font-size: 12.5px;
    color: var(--brand-primary-dark);
    background: #fff;
    border-radius: 999px;
    padding: 4px 11px;
    position: relative;
}

.category-chips {
    display: flex;
    align-items: center;
    gap: 10px;
    flex-wrap: wrap;
    margin: 16px 2px 0;
}
.category-chip {
    font-size: 13.5px;
    color: #4b5563;
    background: #fff;
    border: 1px solid #e7ebf0;
    border-radius: 999px;
    padding: 7px 16px;
    cursor: pointer;
    transition: color 0.2s, background 0.2s, border-color 0.2s;
}
.category-chip:hover {
    color: var(--brand-primary);
    border-color: #c3d9f3;
}
.category-chip.active {
    background: var(--brand-primary);
    border-color: var(--brand-primary);
    color: #fff;
    font-weight: 500;
}

.home-layout {
    display: grid;
    grid-template-columns: minmax(0, 1fr) 292px;
    gap: 18px;
    margin-top: 18px;
    align-items: start;
}

.feed-toolbar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 12px;
    padding: 0 2px;
}
.feed-title {
    display: flex;
    align-items: baseline;
    gap: 10px;
}
.feed-name {
    font-size: 17px;
    font-weight: 600;
    color: #111827;
}
.feed-count {
    font-size: 12.5px;
    color: #9ca3af;
}
.sort-switch {
    display: flex;
    background: #fff;
    border: 1px solid #ebedf0;
    border-radius: 999px;
    padding: 3px;
}
.sort-btn {
    border: none;
    background: transparent;
    font-size: 13px;
    color: #6b7280;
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
    background: #fff;
    border-radius: 12px;
    padding: 20px;
    margin-bottom: 12px;
}
.empty-wrap {
    background: #fff;
    border: 1px solid #eef0f2;
    border-radius: 12px;
    padding: 30px 20px 40px;
    display: flex;
    flex-direction: column;
    align-items: center;
}

.pagination-wrap {
    display: flex;
    justify-content: center;
    margin: 20px 0 4px;
}

.sidebar {
    position: sticky;
    top: 80px;
    display: flex;
    flex-direction: column;
    gap: 14px;
}
.side-card {
    background: #fff;
    border: 1px solid #eef0f2;
    border-radius: 12px;
    padding: 16px 16px 12px;
}
.side-head {
    display: flex;
    align-items: baseline;
    justify-content: space-between;
    margin-bottom: 10px;
}
.side-head h3 {
    font-size: 14.5px;
    font-weight: 600;
    color: #111827;
}
.side-sub {
    font-size: 11.5px;
    color: #9ca3af;
}
.hot-list {
    list-style: none;
}
.hot-item {
    display: flex;
    align-items: center;
    gap: 9px;
    padding: 7px 4px;
    border-radius: 8px;
    cursor: pointer;
    transition: background 0.2s;
}
.hot-item:hover {
    background: #f6f7f9;
}
.hot-rank {
    width: 18px;
    height: 18px;
    border-radius: 5px;
    background: #f3f4f6;
    color: #9ca3af;
    font-size: 11px;
    font-weight: 600;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
}
.hot-rank.top {
    background: var(--brand-primary-soft);
    color: var(--brand-primary);
}
.hot-name {
    font-size: 13.5px;
    color: #374151;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
}
.hot-count {
    margin-left: auto;
    font-size: 12px;
    color: #9ca3af;
}
.side-empty {
    font-size: 13px;
    color: #9ca3af;
    padding: 10px 4px;
}
.notice-list {
    list-style: none;
    display: flex;
    flex-direction: column;
    gap: 10px;
}
.notice-list li {
    position: relative;
    padding-left: 13px;
    font-size: 12.5px;
    line-height: 1.6;
    color: #6b7280;
}
.notice-list li::before {
    content: '';
    position: absolute;
    left: 0;
    top: 7px;
    width: 5px;
    height: 5px;
    border-radius: 50%;
    background: #8fbaea;
}
.notice-title {
    display: block;
    font-size: 13px;
    font-weight: 600;
    color: #374151;
    margin-bottom: 2px;
}
.notice-content {
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
    word-break: break-word;
}

.banner-wrap {
    margin-bottom: 16px;
    border-radius: 14px;
    overflow: hidden;
    border: 1px solid #eef0f2;
    background: #fff;
}
.banner-img {
    width: 100%;
    height: 200px;
    object-fit: cover;
    display: block;
    cursor: pointer;
}

.side-more {
    font-size: 11.5px;
    color: var(--brand-primary);
    cursor: pointer;
}
.side-more:hover {
    text-decoration: underline;
}

.job-list {
    list-style: none;
    display: flex;
    flex-direction: column;
    gap: 2px;
}
.job-item {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 8px 4px;
    border-radius: 8px;
    cursor: pointer;
    transition: background 0.2s;
}
.job-item:hover {
    background: #f6f7f9;
}
.job-main {
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 2px;
}
.job-position {
    font-size: 13.5px;
    color: #374151;
    font-weight: 500;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
}
.job-company {
    font-size: 11.5px;
    color: #9ca3af;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
}
.job-salary {
    margin-left: auto;
    flex-shrink: 0;
    font-size: 12px;
    color: var(--brand-green);
    font-weight: 600;
}

.ai-card {
    background: linear-gradient(135deg, #f5f2ff 0%, #ffffff 100%);
    border-color: #e7e1f8;
}
.ai-head {
    display: flex;
    align-items: flex-start;
    gap: 10px;
}
.ai-badge {
    width: 30px;
    height: 30px;
    border-radius: 9px;
    background: var(--brand-ai);
    color: #fff;
    font-size: 12px;
    font-weight: 600;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
}
.ai-copy h3 {
    font-size: 14.5px;
    font-weight: 600;
    color: #1f2937;
}
.ai-copy p {
    margin-top: 3px;
    font-size: 12px;
    color: #7b728f;
    line-height: 1.5;
}
.ai-btn {
    width: 100%;
    margin-top: 12px;
    border-radius: 999px;
    background: var(--brand-ai);
    border-color: var(--brand-ai);
    color: #fff;
}
.ai-btn:hover {
    background: #6a54bb;
    border-color: #6a54bb;
    color: #fff;
}

@media (max-width: 960px) {
    .home-layout {
        grid-template-columns: minmax(0, 1fr);
    }
    .sidebar {
        position: static;
        display: grid;
        grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
    }
    .hero {
        flex-direction: column;
        align-items: flex-start;
    }
    .hero-topics {
        justify-content: flex-start;
        max-width: 100%;
    }
}
@media (max-width: 640px) {
    .home-inner {
        padding: 12px 12px 30px;
    }
    .hero {
        padding: 20px;
    }
    .hero-title {
        font-size: 20px;
    }
}
</style>
