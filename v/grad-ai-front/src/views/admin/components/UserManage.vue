<template>
    <div>
        <div class="toolbar">
            <el-input
                v-model="keyword"
                placeholder="搜索账号或昵称"
                clearable
                class="search-input"
                @keyup.enter="search"
            />
            <el-button type="primary" @click="search">搜索</el-button>
        </div>
        <el-table :data="list" v-loading="loading" stripe>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="username" label="账号" width="140" />
            <el-table-column prop="nickname" label="昵称" min-width="120" />
            <el-table-column label="角色" width="100">
                <template #default="{ row }">
                    <el-tag :type="row.role === 'ADMIN' ? 'success' : 'info'" size="small">
                        {{ row.role === 'ADMIN' ? '管理员' : '用户' }}
                    </el-tag>
                </template>
            </el-table-column>
            <el-table-column label="状态" width="100">
                <template #default="{ row }">
                    <el-tag :type="row.status === 'BANNED' ? 'danger' : 'success'" size="small">
                        {{ row.status === 'BANNED' ? '已封禁' : '正常' }}
                    </el-tag>
                </template>
            </el-table-column>
            <el-table-column label="学生认证" width="110">
                <template #default="{ row }">
                    <el-tag :type="row.verifyStatus === 'VERIFIED' ? 'success' : 'info'" size="small">
                        {{ row.verifyStatus === 'VERIFIED' ? '已认证' : '未认证' }}
                    </el-tag>
                </template>
            </el-table-column>
            <el-table-column label="信用分" width="90">
                <template #default="{ row }">
                    <span :class="{ 'credit-low': (row.creditScore ?? 100) < 60 }">
                        {{ row.creditScore ?? 100 }}
                    </span>
                </template>
            </el-table-column>
            <el-table-column label="注册时间" width="150">
                <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="210" fixed="right">
                <template #default="{ row }">
                    <template v-if="row.id !== currentUserId">
                        <el-button
                            :type="row.role === 'ADMIN' ? 'warning' : 'success'"
                            link
                            @click="handleToggleRole(row)"
                        >{{ row.role === 'ADMIN' ? '取消管理员' : '设为管理员' }}</el-button>
                        <el-button
                            :type="row.status === 'BANNED' ? 'success' : 'danger'"
                            link
                            @click="handleToggleStatus(row)"
                        >{{ row.status === 'BANNED' ? '解封' : '封禁' }}</el-button>
                    </template>
                    <span v-else class="muted">当前账号</span>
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
import { ElMessage, ElMessageBox } from 'element-plus'
import { getAdminUsers, updateUserStatus, updateUserRole } from '@/api/admin'
import { formatTime } from '@/utils/format'

const emit = defineEmits(['changed'])
const pageSize = 10
const loading = ref(false)
const keyword = ref('')
const list = ref([])
const total = ref(0)
const page = ref(1)
const currentUserId = Number(localStorage.getItem('userId') || 0)

const load = async () => {
    loading.value = true
    try {
        const res = await getAdminUsers({
            pageNum: page.value,
            pageSize,
            keyword: keyword.value.trim() || undefined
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

const handleToggleStatus = async (row) => {
    const nextStatus = row.status === 'BANNED' ? 'NORMAL' : 'BANNED'
    const actionText = nextStatus === 'BANNED' ? '封禁' : '解封'
    try {
        await ElMessageBox.confirm(`确定${actionText}用户「${row.nickname}」吗？`, `${actionText}用户`, {
            type: 'warning',
            confirmButtonText: actionText,
            cancelButtonText: '取消'
        })
    } catch {
        return
    }
    const res = await updateUserStatus(row.id, nextStatus)
    ElMessage.success(res.msg || '操作成功')
    await load()
    emit('changed')
}

const handleToggleRole = async (row) => {
    const nextRole = row.role === 'ADMIN' ? 'USER' : 'ADMIN'
    const actionText = nextRole === 'ADMIN' ? '设为管理员' : '取消管理员'
    try {
        await ElMessageBox.confirm(
            nextRole === 'ADMIN'
                ? `确定把「${row.nickname}」设为管理员吗？该账号将可以管理全站内容。`
                : `确定取消「${row.nickname}」的管理员权限吗？`,
            actionText,
            { type: 'warning', confirmButtonText: actionText, cancelButtonText: '取消' }
        )
    } catch {
        return
    }
    const res = await updateUserRole(row.id, nextRole)
    ElMessage.success(res.msg || '操作成功')
    await load()
    emit('changed')
}

onMounted(load)
</script>

<style scoped>
.credit-low {
    color: #e5484d;
    font-weight: 600;
}
</style>
