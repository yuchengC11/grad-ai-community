<template>
    <div>
        <div class="toolbar">
            <el-input
                v-model="keyword"
                placeholder="搜索公司 / 岗位 / 地点"
                clearable
                class="search-input"
                @keyup.enter="search"
            />
            <el-button type="primary" @click="search">搜索</el-button>
            <el-button type="primary" plain class="add-btn" @click="openCreate">发布招聘</el-button>
        </div>

        <el-table :data="list" v-loading="loading" stripe>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="company" label="公司" min-width="140" show-overflow-tooltip />
            <el-table-column prop="position" label="岗位" min-width="140" show-overflow-tooltip />
            <el-table-column prop="salary" label="薪资" width="110" />
            <el-table-column prop="location" label="地点" width="120" show-overflow-tooltip />
            <el-table-column label="状态" width="90">
                <template #default="{ row }">
                    <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
                        {{ row.status === 1 ? '发布中' : '已下线' }}
                    </el-tag>
                </template>
            </el-table-column>
            <el-table-column prop="sort" label="排序" width="70" />
            <el-table-column label="发布时间" width="150">
                <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="160" fixed="right">
                <template #default="{ row }">
                    <el-button type="primary" link @click="openEdit(row)">编辑</el-button>
                    <el-button :type="row.status === 1 ? 'warning' : 'success'" link @click="toggleStatus(row)">
                        {{ row.status === 1 ? '下线' : '上线' }}
                    </el-button>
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

        <el-dialog v-model="dialogVisible" :title="editingId ? '编辑招聘信息' : '发布招聘信息'" width="580px">
            <el-form label-width="82px">
                <el-form-item label="公司名称">
                    <el-input v-model="form.company" maxlength="100" placeholder="例如：字节跳动" />
                </el-form-item>
                <el-form-item label="岗位名称">
                    <el-input v-model="form.position" maxlength="100" placeholder="例如：后端开发工程师" />
                </el-form-item>
                <el-form-item label="薪资范围">
                    <el-input v-model="form.salary" maxlength="50" placeholder="例如：15-25K·14薪" />
                </el-form-item>
                <el-form-item label="工作地点">
                    <el-input v-model="form.location" maxlength="100" placeholder="例如：北京 / 上海" />
                </el-form-item>
                <el-form-item label="岗位描述">
                    <el-input
                        v-model="form.description"
                        type="textarea"
                        :rows="4"
                        maxlength="2000"
                        show-word-limit
                        placeholder="职责、要求、福利等"
                    />
                </el-form-item>
                <el-form-item label="投递链接">
                    <el-input v-model="form.sourceUrl" maxlength="500" placeholder="选填，官网或投递页完整链接" />
                </el-form-item>
                <el-form-item label="排序">
                    <el-input-number v-model="form.sort" :min="0" :max="999" />
                    <span class="form-hint">数字越小越靠前</span>
                </el-form-item>
                <el-form-item label="状态">
                    <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="发布中" />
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
    getAdminJobs,
    addAdminJob,
    updateAdminJob,
    deleteAdminJob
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
const form = reactive({
    company: '',
    position: '',
    salary: '',
    location: '',
    description: '',
    sourceUrl: '',
    sort: 0,
    status: 1
})

const load = async () => {
    loading.value = true
    try {
        const res = await getAdminJobs({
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
    Object.assign(form, {
        company: '',
        position: '',
        salary: '',
        location: '',
        description: '',
        sourceUrl: '',
        sort: 0,
        status: 1
    })
    dialogVisible.value = true
}

const openEdit = (row) => {
    editingId.value = row.id
    Object.assign(form, {
        company: row.company || '',
        position: row.position || '',
        salary: row.salary || '',
        location: row.location || '',
        description: row.description || '',
        sourceUrl: row.sourceUrl || '',
        sort: row.sort ?? 0,
        status: row.status ?? 1
    })
    dialogVisible.value = true
}

const handleSubmit = async () => {
    if (!form.company.trim() || !form.position.trim()) {
        ElMessage.warning('请填写公司名称和岗位名称')
        return
    }
    submitting.value = true
    try {
        const res = editingId.value
            ? await updateAdminJob(editingId.value, { ...form })
            : await addAdminJob({ ...form })
        ElMessage.success(res.data || res.msg || '保存成功')
        dialogVisible.value = false
        await load()
        emit('changed')
    } finally {
        submitting.value = false
    }
}

const toggleStatus = async (row) => {
    const status = row.status === 1 ? 0 : 1
    await updateAdminJob(row.id, { status })
    row.status = status
    ElMessage.success(status === 1 ? '已上线' : '已下线')
    emit('changed')
}

const handleDelete = async (row) => {
    try {
        await ElMessageBox.confirm(`确定删除「${row.company} · ${row.position}」吗？`, '删除招聘信息', {
            type: 'warning',
            confirmButtonText: '删除',
            cancelButtonText: '取消'
        })
    } catch {
        return
    }
    const res = await deleteAdminJob(row.id)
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
