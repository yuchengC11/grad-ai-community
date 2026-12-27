<template>
    <div>
        <div class="toolbar">
            <el-select v-model="statusFilter" class="status-select" @change="search">
                <el-option label="待处理" value="PENDING" />
                <el-option label="已处理" value="RESOLVED" />
                <el-option label="已驳回" value="DISMISSED" />
                <el-option label="全部" value="" />
            </el-select>
        </div>

        <el-table :data="list" v-loading="loading" stripe>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="reporterNickname" label="举报人" width="110" />
            <el-table-column label="类型" width="80">
                <template #default="{ row }">
                    <el-tag size="small" :type="targetTagType(row.targetType)">
                        {{ targetTypeText(row.targetType) }}
                    </el-tag>
                </template>
            </el-table-column>
            <el-table-column label="被举报内容" min-width="220">
                <template #default="{ row }">
                    <span
                        v-if="row.targetType === 'POST'"
                        class="link-text"
                        @click="openPost(row.targetId)"
                    >{{ row.targetSummary }}</span>
                    <span v-else class="summary-text">{{ row.targetSummary }}</span>
                </template>
            </el-table-column>
            <el-table-column prop="targetUserNickname" label="内容作者" width="110" />
            <el-table-column prop="reason" label="举报原因" width="130" show-overflow-tooltip />
            <el-table-column prop="detail" label="补充说明" min-width="140" show-overflow-tooltip />
            <el-table-column label="状态" width="90">
                <template #default="{ row }">
                    <el-tag :type="statusTagType(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
                </template>
            </el-table-column>
            <el-table-column label="举报时间" width="150">
                <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="180" fixed="right">
                <template #default="{ row }">
                    <template v-if="row.status === 'PENDING'">
                        <el-button
                            v-if="row.targetType === 'USER'"
                            type="success"
                            link
                            @click="handleResolveUser(row)"
                        >标记已处理</el-button>
                        <el-button v-else type="danger" link @click="handleDeleteTarget(row)">删除内容</el-button>
                        <el-button type="info" link @click="handleDismiss(row)">驳回</el-button>
                    </template>
                    <span v-else class="muted">{{ row.handleRemark || '已处理' }}</span>
                </template>
            </el-table-column>
        </el-table>

        <el-pagination
            v-model:current-page="page"
            :page-size="pageSize"
            :total="total"
            layout="prev, pager, next, total"
            class="pager"
            @current-change="load"
        />
    </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getAdminReports, handleAdminReport } from '@/api/admin'
import { formatTime } from '@/utils/format'

const emit = defineEmits(['changed'])
const router = useRouter()
const pageSize = 10
const loading = ref(false)
const statusFilter = ref('PENDING')
const list = ref([])
const total = ref(0)
const page = ref(1)

const load = async () => {
    loading.value = true
    try {
        const res = await getAdminReports({
            pageNum: page.value,
            pageSize,
            status: statusFilter.value || undefined
        })
        list.value = res.data?.records || []
        total.value = res.data?.total || 0
    } finally {
        loading.value = false
    }
}

const search = () => {
    page.value = 1
    load()
}

const openPost = (id) => {
    if (id) router.push(`/post/detail/${id}`)
}

const targetTypeText = (type) => {
    if (type === 'POST') return '帖子'
    if (type === 'USER') return '用户'
    return '评论'
}

const targetTagType = (type) => {
    if (type === 'POST') return 'primary'
    if (type === 'USER') return 'warning'
    return 'info'
}

const statusText = (status) => {
    if (status === 'RESOLVED') return '已处理'
    if (status === 'DISMISSED') return '已驳回'
    return '待处理'
}
const statusTagType = (status) => {
    if (status === 'RESOLVED') return 'success'
    if (status === 'DISMISSED') return 'info'
    return 'warning'
}

const handleDeleteTarget = async (row) => {
    let remark
    try {
        const { value } = await ElMessageBox.prompt(
            `确定判定举报属实，并删除该${targetTypeText(row.targetType)}吗？删除后不可恢复。下方说明会展示给举报人。`,
            '处理举报',
            {
                type: 'warning',
                confirmButtonText: '删除并处理',
                cancelButtonText: '取消',
                inputType: 'textarea',
                inputValue: '举报属实，已删除违规内容',
                inputPlaceholder: '处理说明（举报人可见）',
                inputValidator: () => true
            }
        )
        remark = (value || '').trim()
    } catch {
        return
    }
    const res = await handleAdminReport(row.id, 'RESOLVED', true, remark || '举报属实，已删除违规内容')
    ElMessage.success(res.data || res.msg || '已处理')
    await load()
    emit('changed')
}

const handleResolveUser = async (row) => {
    let remark
    try {
        const { value } = await ElMessageBox.prompt(
            '确定判定该用户举报属实吗？可在下方填写处理说明（举报人可见），如需封禁请前往用户管理。',
            '处理举报',
            {
                type: 'warning',
                confirmButtonText: '标记已处理',
                cancelButtonText: '取消',
                inputType: 'textarea',
                inputValue: '举报属实，已对该用户进行处理',
                inputPlaceholder: '处理说明（举报人可见）',
                inputValidator: () => true
            }
        )
        remark = (value || '').trim()
    } catch {
        return
    }
    const res = await handleAdminReport(row.id, 'RESOLVED', false, remark || '举报属实，已对该用户进行处理')
    ElMessage.success(res.data || res.msg || '已处理')
    await load()
    emit('changed')
}

const handleDismiss = async (row) => {
    let remark
    try {
        const { value } = await ElMessageBox.prompt(
            '确定驳回该举报吗？下方说明会展示给举报人。',
            '驳回举报',
            {
                confirmButtonText: '驳回',
                cancelButtonText: '取消',
                inputType: 'textarea',
                inputValue: '举报不成立',
                inputPlaceholder: '处理说明（举报人可见）',
                inputValidator: () => true
            }
        )
        remark = (value || '').trim()
    } catch {
        return
    }
    const res = await handleAdminReport(row.id, 'DISMISSED', false, remark || '举报不成立')
    ElMessage.success(res.data || res.msg || '已驳回')
    await load()
    emit('changed')
}

onMounted(load)
</script>

<style scoped>
.status-select {
    width: 150px;
}
.link-text {
    color: var(--brand-primary);
    cursor: pointer;
}
.link-text:hover {
    text-decoration: underline;
}
.summary-text {
    color: var(--c-text-2);
}
.muted {
    color: var(--c-text-3);
    font-size: 12.5px;
}
</style>
