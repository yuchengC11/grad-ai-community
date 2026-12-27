<template>
    <div class="jobs-page">
        <div class="jobs-inner">
            <div class="page-header jobs-head">
                <div>
                    <h1 class="page-title">招聘信息</h1>
                    <p class="page-desc">由社区管理员整理发布的岗位信息，看到合适的可以直接投递</p>
                </div>
                <el-input
                    v-model="keyword"
                    placeholder="搜索公司 / 岗位 / 地点"
                    clearable
                    class="search-input"
                    @keyup.enter="search"
                >
                    <template #prefix>
                        <el-icon><Search /></el-icon>
                    </template>
                </el-input>
            </div>

            <div v-loading="loading" class="job-grid">
                <article v-for="job in list" :key="job.id" class="job-card" @click="openDetail(job)">
                    <div class="job-card-head">
                        <h3 class="job-title">{{ job.position }}</h3>
                        <span class="job-salary">{{ job.salary || '面议' }}</span>
                    </div>
                    <p class="job-company">{{ job.company }}</p>
                    <p class="job-desc">{{ job.description || '暂无岗位描述' }}</p>
                    <div class="job-card-foot">
                        <span class="job-meta">
                            <el-icon><Location /></el-icon>
                            {{ job.location || '地点待定' }}
                        </span>
                        <el-button
                            v-if="job.sourceUrl"
                            type="primary"
                            link
                            class="card-apply"
                            @click.stop="apply(job)"
                        >
                            立即投递
                            <el-icon><Promotion /></el-icon>
                        </el-button>
                        <span v-else class="job-time">{{ formatTime(job.createTime) }}</span>
                    </div>
                </article>
            </div>

            <div v-if="!loading && !list.length" class="panel empty-panel">
                <el-empty description="暂时还没有招聘信息" />
            </div>

            <div v-if="total > pageSize" class="pagination-wrap">
                <el-pagination
                    v-model:current-page="page"
                    :page-size="pageSize"
                    :total="total"
                    layout="prev, pager, next, total"
                    background
                    @current-change="load"
                />
            </div>
        </div>

    </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Location, Promotion, Search } from '@element-plus/icons-vue'
import { getJobs } from '@/api/content'
import { formatTime } from '@/utils/format'

const router = useRouter()
const pageSize = 12
const loading = ref(false)
const keyword = ref('')
const list = ref([])
const total = ref(0)
const page = ref(1)

const load = async () => {
    loading.value = true
    try {
        const res = await getJobs({
            pageNum: page.value,
            pageSize,
            keyword: keyword.value.trim() || undefined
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

const search = () => {
    page.value = 1
    load()
}

const openDetail = (job) => {
    router.push({ name: 'JobDetail', params: { id: job.id } })
}

const apply = (job) => {
    if (job.sourceUrl) {
        window.open(job.sourceUrl, '_blank', 'noopener,noreferrer')
    }
}

onMounted(load)
</script>

<style scoped>
.jobs-page {
    background: var(--c-bg-soft);
    min-height: 100%;
}
.jobs-inner {
    width: min(max(80vw, 1100px), 1600px, 100%);
    margin: 0 auto;
    padding: 20px 20px 48px;
}
.jobs-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 16px;
    background: var(--c-bg-panel);
    border: 1px solid var(--c-border);
    border-radius: 12px;
    padding: 18px 22px;
    margin-bottom: 16px;
}
.search-input {
    width: 280px;
}
.search-input :deep(.el-input__wrapper) {
    border-radius: 999px;
    background: var(--c-bg-soft);
    box-shadow: none;
    border: 1px solid var(--c-border);
}

.job-grid {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
    gap: 14px;
    min-height: 120px;
}
.job-card {
    background: var(--c-bg-panel);
    border: 1px solid var(--c-border);
    border-radius: 12px;
    padding: 16px 18px;
    cursor: pointer;
    transition: border-color 0.2s, box-shadow 0.2s;
}
.job-card:hover {
    border-color: var(--c-border-strong);
    box-shadow: 0 4px 14px rgba(40, 120, 208, 0.08);
}
.job-card-head {
    display: flex;
    align-items: baseline;
    justify-content: space-between;
    gap: 10px;
}
.job-title {
    font-size: 16px;
    font-weight: 600;
    color: var(--c-text-1);
    margin: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
}
.job-salary {
    font-size: 13.5px;
    font-weight: 600;
    color: var(--brand-green);
    flex-shrink: 0;
}
.job-company {
    margin-top: 4px;
    font-size: 13px;
    color: var(--c-text-2);
}
.job-desc {
    margin-top: 10px;
    font-size: 12.8px;
    line-height: 1.6;
    color: var(--c-text-3);
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
    min-height: 41px;
}
.job-card-foot {
    margin-top: 12px;
    padding-top: 10px;
    border-top: 1px solid var(--c-bg-soft);
    display: flex;
    align-items: center;
    justify-content: space-between;
    font-size: 12px;
    color: var(--c-text-3);
}
.job-meta {
    display: inline-flex;
    align-items: center;
    gap: 4px;
}

.empty-panel {
    padding: 20px;
}
.pagination-wrap {
    display: flex;
    justify-content: center;
    margin-top: 24px;
}

.card-apply {
    font-size: 12.5px;
    font-weight: 600;
    height: auto;
    padding: 0;
}

@media (max-width: 720px) {
    .jobs-head {
        flex-direction: column;
    }
    .search-input {
        width: 100%;
    }
}
</style>
