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
                        <span class="job-time">{{ formatTime(job.createTime) }}</span>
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

        <el-dialog v-model="detailVisible" :title="current?.position || '招聘详情'" width="560px">
            <template v-if="current">
                <div class="detail-head">
                    <span class="detail-company">{{ current.company }}</span>
                    <span class="detail-salary">{{ current.salary || '面议' }}</span>
                </div>
                <p class="detail-meta">
                    <el-icon><Location /></el-icon>
                    {{ current.location || '地点待定' }}
                    <span class="dot">·</span>
                    {{ formatTime(current.createTime) }}
                </p>
                <div class="detail-desc">{{ current.description || '暂无岗位描述' }}</div>
                <a
                    v-if="current.sourceUrl"
                    :href="current.sourceUrl"
                    target="_blank"
                    rel="noopener"
                    class="detail-link"
                >查看原招聘信息 / 立即投递</a>
            </template>
        </el-dialog>
    </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { Location, Search } from '@element-plus/icons-vue'
import { getJobs } from '@/api/content'
import { formatTime } from '@/utils/format'

const pageSize = 12
const loading = ref(false)
const keyword = ref('')
const list = ref([])
const total = ref(0)
const page = ref(1)
const detailVisible = ref(false)
const current = ref(null)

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
    current.value = job
    detailVisible.value = true
}

onMounted(load)
</script>

<style scoped>
.jobs-page {
    background: #f6f7f9;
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
    background: #fff;
    border: 1px solid #eef0f2;
    border-radius: 12px;
    padding: 18px 22px;
    margin-bottom: 16px;
}
.search-input {
    width: 280px;
}
.search-input :deep(.el-input__wrapper) {
    border-radius: 999px;
    background: #f6f7f9;
    box-shadow: none;
    border: 1px solid #eef0f2;
}

.job-grid {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
    gap: 14px;
    min-height: 120px;
}
.job-card {
    background: #fff;
    border: 1px solid #eef0f2;
    border-radius: 12px;
    padding: 16px 18px;
    cursor: pointer;
    transition: border-color 0.2s, box-shadow 0.2s;
}
.job-card:hover {
    border-color: #c3d9f3;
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
    color: #111827;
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
    color: #6b7280;
}
.job-desc {
    margin-top: 10px;
    font-size: 12.8px;
    line-height: 1.6;
    color: #9ca3af;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
    min-height: 41px;
}
.job-card-foot {
    margin-top: 12px;
    padding-top: 10px;
    border-top: 1px solid #f3f4f6;
    display: flex;
    align-items: center;
    justify-content: space-between;
    font-size: 12px;
    color: #9ca3af;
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

.detail-head {
    display: flex;
    align-items: baseline;
    justify-content: space-between;
    gap: 12px;
}
.detail-company {
    font-size: 15px;
    font-weight: 600;
    color: #111827;
}
.detail-salary {
    font-size: 15px;
    font-weight: 600;
    color: var(--brand-green);
}
.detail-meta {
    margin-top: 6px;
    font-size: 12.5px;
    color: #9ca3af;
    display: flex;
    align-items: center;
    gap: 4px;
}
.detail-meta .dot {
    margin: 0 4px;
}
.detail-desc {
    margin-top: 14px;
    font-size: 13.5px;
    line-height: 1.8;
    color: #374151;
    white-space: pre-wrap;
    max-height: 320px;
    overflow-y: auto;
}
.detail-link {
    display: inline-block;
    margin-top: 16px;
    color: var(--brand-primary);
    font-size: 13.5px;
}
.detail-link:hover {
    text-decoration: underline;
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
