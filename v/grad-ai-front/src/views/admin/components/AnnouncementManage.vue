<template>
    <div>
        <div class="toolbar">
            <el-input
                v-model="keyword"
                placeholder="搜索公告标题"
                clearable
                class="search-input"
                @keyup.enter="search"
            />
            <el-button type="primary" @click="search">搜索</el-button>
            <el-button type="primary" plain class="add-btn" @click="openCreate">发布公告</el-button>
        </div>

        <el-table :data="list" v-loading="loading" stripe>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="title" label="标题" min-width="180" show-overflow-tooltip />
            <el-table-column prop="content" label="内容" min-width="260" show-overflow-tooltip />
            <el-table-column label="状态" width="90">
                <template #default="{ row }">
                    <el-switch
                        :model-value="row.status === 1"
                        @change="(val) => toggleStatus(row, val)"
                    />
                </template>
            </el-table-column>
            <el-table-column prop="sort" label="排序" width="80" />
            <el-table-column label="更新时间" width="150">
                <template #default="{ row }">{{ formatTime(row.updateTime || row.createTime) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="130" fixed="right">
                <template #default="{ row }">
                    <el-button type="primary" link @click="openEdit(row)">编辑</el-button>
                    <el-button type="danger" link @click="handleDelete(row)">删除</el-button>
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

        <el-dialog v-model="dialogVisible" :title="editingId ? '编辑公告' : '发布公告'" width="520px">
            <el-form label-width="72px">
                <el-form-item label="标题">
                    <el-input v-model="form.title" maxlength="120" show-word-limit placeholder="公告标题" />
                </el-form-item>
                <el-form-item label="内容">
                    <el-input
                        v-model="form.content"
                        type="textarea"
                        :rows="5"
                        maxlength="1000"
                        show-word-limit
                        placeholder="公告正文，首页侧栏会展示"
                    />
                </el-form-item>
                <el-form-item label="排序">
                    <el-input-number v-model="form.sort" :min="0" :max="999" />
                    <span class="form-hint">数字越小越靠前</span>
                </el-form-item>
                <el-form-item label="展示">
                    <el-switch v-model="form.status" :active-value="1" :inactive-value="0" />
                </el-form-item>
            </el-form>
            <template #footer>
                <el-button @click="dialogVisible = false">取消</el-button>
                <el-button type="primary" :loading="submitting" @click="handleSubmit">保存</el-button>
            </template>
        </el-dialog>
    </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
    getAdminAnnouncements,
    addAdminAnnouncement,
    updateAdminAnnouncement,
    deleteAdminAnnouncement
} from '@/api/admin'
import { formatTime } from '@/utils/format'

const emit = defineEmits(['changed'])
const pageSize = 10
const loading = ref(false)
const submitting = ref(false)
const keyword = ref('')
const list = ref([])
const total = ref(0)
const page = ref(1)

const dialogVisible = ref(false)
const editingId = ref(null)
const form = reactive({ title: '', content: '', sort: 0, status: 1 })

const load = async () => {
    loading.value = true
    try {
        const res = await getAdminAnnouncements({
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

const openCreate = () => {
    editingId.value = null
    Object.assign(form, { title: '', content: '', sort: 0, status: 1 })
    dialogVisible.value = true
}

const openEdit = (row) => {
    editingId.value = row.id
    Object.assign(form, {
        title: row.title || '',
        content: row.content || '',
        sort: row.sort ?? 0,
        status: row.status ?? 1
    })
    dialogVisible.value = true
}

const handleSubmit = async () => {
    if (!form.title.trim()) {
        ElMessage.warning('请填写公告标题')
        return
    }
    if (!form.content.trim()) {
        ElMessage.warning('请填写公告内容')
        return
    }
    submitting.value = true
    try {
        const res = editingId.value
            ? await updateAdminAnnouncement(editingId.value, { ...form })
            : await addAdminAnnouncement({ ...form })
        ElMessage.success(res.data || res.msg || '保存成功')
        dialogVisible.value = false
        await load()
        emit('changed')
    } finally {
        submitting.value = false
    }
}

const toggleStatus = async (row, visible) => {
    const status = visible ? 1 : 0
    await updateAdminAnnouncement(row.id, { status })
    row.status = status
    ElMessage.success(status === 1 ? '公告已展示' : '公告已隐藏')
    emit('changed')
}

const handleDelete = async (row) => {
    try {
        await ElMessageBox.confirm(`确定删除公告「${row.title}」吗？`, '删除公告', {
            type: 'warning',
            confirmButtonText: '删除',
            cancelButtonText: '取消'
        })
    } catch {
        return
    }
    const res = await deleteAdminAnnouncement(row.id)
    ElMessage.success(res.data || res.msg || '删除成功')
    await load()
    emit('changed')
}

onMounted(load)
</script>

<style scoped>
.add-btn {
    margin-left: auto;
}
.form-hint {
    margin-left: 10px;
    font-size: 12px;
    color: var(--c-text-3);
}
</style>
