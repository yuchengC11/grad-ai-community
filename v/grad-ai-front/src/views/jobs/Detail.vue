<template>
    <div class="job-detail-page">
        <div class="detail-inner">
            <div class="back-bar">
                <el-button link @click="goBack">
                    <el-icon><ArrowLeft /></el-icon>
                    返回招聘列表
                </el-button>
            </div>

            <div v-loading="loading" class="detail-panel">
                <template v-if="job">
                    <header class="detail-hero">
                        <div class="hero-main">
                            <h1 class="hero-title">{{ job.position }}</h1>
                            <p class="hero-company">{{ job.company }}</p>
                        </div>
                        <span class="hero-salary">{{ job.salary || '面议' }}</span>
                    </header>

                    <div class="detail-meta">
                        <span class="meta-item">
                            <el-icon><Location /></el-icon>
                            {{ job.location || '地点待定' }}
                        </span>
                        <span class="meta-item">
                            <el-icon><Clock /></el-icon>
                            发布于 {{ formatTime(job.createTime) }}
                        </span>
                    </div>

                    <section class="detail-section">
                        <h2 class="section-title">岗位说明</h2>
                        <div class="section-body">{{ job.description || '暂无岗位描述，请查看原始招聘信息。' }}</div>
                    </section>

                    <div class="apply-block">
                        <el-button
                            v-if="job.sourceUrl"
                            type="primary"
                            size="large"
                            class="apply-btn"
                            @click="apply"
                        >
                            <el-icon><Promotion /></el-icon>
                            立即投递
                        </el-button>
                        <el-button v-else size="large" disabled class="apply-btn">暂无投递链接</el-button>
                        <a
                            v-if="job.sourceUrl"
                            :href="job.sourceUrl"
                            target="_blank"
                            rel="noopener noreferrer"
                            class="source-link"
                        >查看原招聘信息</a>
                        <p class="apply-tip">点击「立即投递」将在新标签页打开招聘方原始页面，投递操作由招聘方完成。</p>
                    </div>
                </template>

                <div v-else-if="!loading" class="not-found">
                    <el-empty description="这条招聘信息不存在或已下线" />
                    <el-button type="primary" @click="goBack">返回招聘列表</el-button>
                </div>
            </div>
        </div>
    </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, Clock, Location, Promotion } from '@element-plus/icons-vue'
import { getJobDetail } from '@/api/content'
import { formatTime } from '@/utils/format'

const route = useRoute()
const router = useRouter()

const loading = ref(true)
const job = ref(null)

const load = async () => {
    loading.value = true
    try {
        const res = await getJobDetail(route.params.id)
        job.value = res.data || null
    } catch {
        job.value = null
    } finally {
        loading.value = false
    }
}

const goBack = () => {
    if (window.history.length > 1) {
        router.back()
    } else {
        router.push('/jobs')
    }
}

const apply = () => {
    if (job.value?.sourceUrl) {
        window.open(job.value.sourceUrl, '_blank', 'noopener,noreferrer')
    }
}

onMounted(load)
</script>

<style scoped>
.job-detail-page {
    background: var(--c-bg-soft);
    min-height: 100%;
}
.detail-inner {
    width: min(max(80vw, 900px), 1200px, 100%);
    margin: 0 auto;
    padding: 20px 20px 56px;
}
.back-bar {
    margin-bottom: 14px;
}
.detail-panel {
    background: var(--c-bg-panel);
    border: 1px solid var(--c-border);
    border-radius: 14px;
    padding: 28px 30px 32px;
}
.detail-hero {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 16px;
    padding-bottom: 18px;
    border-bottom: 1px solid var(--c-border);
}
.hero-title {
    margin: 0;
    font-size: 22px;
    line-height: 1.4;
    font-weight: 700;
    color: var(--c-text-1);
}
.hero-company {
    margin: 8px 0 0;
    font-size: 14.5px;
    color: var(--c-text-2);
}
.hero-salary {
    flex-shrink: 0;
    font-size: 18px;
    font-weight: 700;
    color: var(--brand-green);
}
.detail-meta {
    display: flex;
    flex-wrap: wrap;
    gap: 8px 22px;
    margin-top: 16px;
    font-size: 13px;
    color: var(--c-text-3);
}
.meta-item {
    display: inline-flex;
    align-items: center;
    gap: 5px;
}
.detail-section {
    margin-top: 26px;
}
.section-title {
    margin: 0 0 10px;
    font-size: 15px;
    font-weight: 600;
    color: var(--c-text-1);
}
.section-body {
    font-size: 14px;
    line-height: 1.9;
    color: var(--c-text-2);
    white-space: pre-wrap;
}
.apply-block {
    margin-top: 30px;
    padding-top: 22px;
    border-top: 1px solid var(--c-border);
}
.apply-btn {
    min-width: 160px;
    font-weight: 600;
}
.source-link {
    display: inline-block;
    margin-left: 16px;
    font-size: 13px;
    color: var(--brand-primary);
}
.source-link:hover {
    text-decoration: underline;
}
.apply-tip {
    margin: 12px 0 0;
    font-size: 12px;
    color: var(--c-text-3);
}
.not-found {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 12px;
    padding: 40px 0;
}

@media (max-width: 720px) {
    .detail-panel {
        padding: 20px 18px 26px;
    }
    .detail-hero {
        flex-direction: column;
    }
    .hero-title {
        font-size: 19px;
    }
    .source-link {
        display: block;
        margin: 12px 0 0;
    }
}
</style>
