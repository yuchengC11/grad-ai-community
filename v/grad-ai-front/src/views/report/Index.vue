<template>
    <div class="page-container">
        <div class="page-header">
            <h1 class="page-title">我的举报</h1>
            <p class="page-desc">共 {{ total }} 条举报记录</p>
        </div>

        <template v-if="loading">
            <div v-for="i in 3" :key="i" class="skeleton-card">
                <el-skeleton :rows="3" animated />
            </div>
        </template>
        <template v-else>
            <div v-for="item in list" :key="item.id" class="report-card panel">
                <div class="report-top">
                    <el-tag :type="statusTagType(item.status)" size="small">{{ statusText(item.status) }}</el-tag>
                    <span class="report-type">{{ targetTypeText(item.targetType) }}</span>
                    <span class="report-time">{{ formatTime(item.createTime) }}</span>
                </div>
                <p
                    class="report-target"
                    :class="{ clickable: canOpenTarget(item) }"
                    @click="openTarget(item)"
                >{{ item.targetSummary || '内容已删除' }}</p>
                <p class="report-reason">
                    举报原因：{{ item.reason }}
                    <span v-if="item.detail" class="report-detail">（{{ item.detail }}）</span>
                </p>
                <p v-if="item.status === 'PENDING'" class="report-pending">管理员正在核实中…</p>
                <p v-else class="report-handle">
                    处理结果：{{ item.handleRemark || '已处理' }}
                    <span v-if="item.handleTime" class="report-detail">· {{ formatTime(item.handleTime) }}</span>
                </p>
            </div>
            <div v-if="!list.length" class="empty-panel panel">
                <el-empty description="还没有举报记录" :image-size="82" />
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
import { ElMessage } from 'element-plus'
import { getMyReports } from '@/api/content'
import { formatTime } from '@/utils/format'

const router = useRouter()
const list = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const loading = ref(false)

const statusText = (status) => {
    if (status === 'RESOLVED') return '已处理'
    if (status === 'DISMISSED') return '未通过'
    return '待处理'
}
const statusTagType = (status) => {
    if (status === 'RESOLVED') return 'success'
    if (status === 'DISMISSED') return 'info'
    return 'warning'
}

const targetTypeText = (type) => {
    if (type === 'POST') return '帖子'
    if (type === 'USER') return '用户'
    return '评论'
}

const canOpenTarget = (item) => {
    if (item.targetType === 'POST') return item.targetSummary !== '帖子已删除'
    if (item.targetType === 'USER') return item.targetSummary !== '用户已注销'
    return false
}

const openTarget = (item) => {
    if (!canOpenTarget(item)) return
    if (item.targetType === 'USER') {
        router.push(`/user/${item.targetId}`)
        return
    }
    router.push(`/post/detail/${item.targetId}`)
}

const load = async () => {
    loading.value = true
    try {
        const res = await getMyReports({ pageNum: pageNum.value, pageSize: pageSize.value })
        list.value = res.data?.records || []
        total.value = res.data?.total || 0
    } catch {
        ElMessage.error('加载举报记录失败')
        list.value = []
        total.value = 0
    } finally {
        loading.value = false
    }
}

onMounted(load)
</script>

<style scoped>
.skeleton-card {
    background: var(--c-bg-panel);
    border-radius: 12px;
    padding: 20px;
    margin-bottom: 12px;
}
.report-card {
    padding: 16px 18px;
    margin-bottom: 12px;
}
.report-top {
    display: flex;
    align-items: center;
    gap: 10px;
}
.report-type {
    font-size: 12.5px;
    color: var(--c-text-2);
}
.report-time {
    margin-left: auto;
    font-size: 12.5px;
    color: var(--c-text-3);
}
.report-target {
    margin-top: 10px;
    font-size: 15px;
    font-weight: 600;
    color: var(--c-text-1);
    line-height: 1.5;
}
.report-target.clickable {
    color: var(--brand-primary);
    cursor: pointer;
}
.report-target.clickable:hover {
    text-decoration: underline;
}
.report-reason {
    margin-top: 6px;
    font-size: 13.5px;
    color: var(--c-text-2);
    line-height: 1.6;
}
.report-detail {
    color: var(--c-text-3);
}
.report-pending {
    margin-top: 8px;
    font-size: 13px;
    color: var(--c-warning);
}
.report-handle {
    margin-top: 8px;
    font-size: 13px;
    color: var(--brand-green);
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
