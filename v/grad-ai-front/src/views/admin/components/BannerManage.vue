<template>
    <div>
        <div class="toolbar">
            <span class="toolbar-tip">轮播图按「投放位置」展示在对应栏目顶部，每个位置最多展示 5 张，建议尺寸 1200 × 320。</span>
            <el-button type="primary" plain class="add-btn" @click="openCreate">添加轮播图</el-button>
        </div>

        <el-table :data="list" v-loading="loading" stripe>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column label="图片" width="150">
                <template #default="{ row }">
                    <el-image :src="row.imageUrl" fit="cover" class="banner-thumb" :preview-src-list="[row.imageUrl]" preview-teleported />
                </template>
            </el-table-column>
            <el-table-column prop="title" label="标题" min-width="140" show-overflow-tooltip />
            <el-table-column prop="linkUrl" label="跳转链接" min-width="180" show-overflow-tooltip />
            <el-table-column label="投放位置" width="110">
                <template #default="{ row }">
                    <el-tag size="small" :type="row.categoryId ? 'success' : 'info'">
                        {{ categoryLabel(row.categoryId) }}
                    </el-tag>
                </template>
            </el-table-column>
            <el-table-column label="状态" width="90">
                <template #default="{ row }">
                    <el-switch :model-value="row.status === 1" @change="(val) => toggleStatus(row, val)" />
                </template>
            </el-table-column>
            <el-table-column prop="sort" label="排序" width="70" />
            <el-table-column label="操作" width="130" fixed="right">
                <template #default="{ row }">
                    <el-button type="primary" link @click="openEdit(row)">编辑</el-button>
                    <el-button type="danger" link @click="handleDelete(row)">删除</el-button>
                </template>
            </el-table-column>
        </el-table>

        <el-dialog v-model="dialogVisible" :title="editingId ? '编辑轮播图' : '添加轮播图'" width="520px">
            <el-form label-width="82px">
                <el-form-item label="轮播图片">
                    <div v-if="!form.imageUrl" class="cover-uploader" :class="{ loading: uploading }" @click="pickFile">
                        <span class="upload-text">{{ uploading ? '上传中…' : '点击上传图片' }}</span>
                        <span class="upload-sub">支持 jpg / png / webp，不超过 5MB</span>
                    </div>
                    <div v-else class="cover-preview">
                        <img :src="form.imageUrl" alt="轮播预览" />
                        <button type="button" class="cover-remove" @click="form.imageUrl = ''">更换图片</button>
                    </div>
                    <input
                        ref="fileRef"
                        type="file"
                        accept="image/jpeg,image/png,image/gif,image/webp"
                        class="file-input"
                        @change="handleFileChange"
                    />
                </el-form-item>
                <el-form-item label="标题">
                    <el-input v-model="form.title" maxlength="100" placeholder="选填，用于后台识别" />
                </el-form-item>
                <el-form-item label="跳转链接">
                    <el-input v-model="form.linkUrl" maxlength="500" placeholder="例如 /tag/3 或 https://..." />
                </el-form-item>
                <el-form-item label="投放位置">
                    <el-select v-model="form.categoryId" class="position-select">
                        <el-option label="首页通用" :value="0" />
                        <el-option label="找工作" :value="10" />
                        <el-option label="考研" :value="11" />
                        <el-option label="考公考编" :value="12" />
                    </el-select>
                    <span class="form-hint">只在所选栏目顶部出现</span>
                </el-form-item>
                <el-form-item label="排序">
                    <el-input-number v-model="form.sort" :min="0" :max="999" />
                    <span class="form-hint">数字越小越靠前</span>
                </el-form-item>
                <el-form-item label="启用">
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
    getAdminBanners,
    addAdminBanner,
    updateAdminBanner,
    deleteAdminBanner
} from '@/api/admin'
import { uploadImage } from '@/api/post'

const emit = defineEmits(['changed'])
const loading = ref(false)
const submitting = ref(false)
const uploading = ref(false)
const list = ref([])

const dialogVisible = ref(false)
const editingId = ref(null)
const fileRef = ref(null)
const form = reactive({ title: '', imageUrl: '', linkUrl: '', categoryId: 0, sort: 0, status: 1 })

const categoryLabel = (id) => {
    if (id === 10) return '找工作'
    if (id === 11) return '考研'
    if (id === 12) return '考公考编'
    return '首页通用'
}

const load = async () => {
    loading.value = true
    try {
        const res = await getAdminBanners()
        list.value = res.data || []
    } finally {
        loading.value = false
    }
}

const pickFile = () => {
    if (uploading.value) return
    fileRef.value?.click()
}

const handleFileChange = async (event) => {
    const file = event.target.files?.[0]
    event.target.value = ''
    if (!file) return
    if (file.size > 5 * 1024 * 1024) {
        ElMessage.warning('图片不能超过 5MB')
        return
    }
    uploading.value = true
    try {
        const data = new FormData()
        data.append('file', file)
        const res = await uploadImage(data)
        form.imageUrl = res.data
        ElMessage.success('图片上传成功')
    } catch {
        // 错误提示已由 request 拦截器处理
    } finally {
        uploading.value = false
    }
}

const openCreate = () => {
    editingId.value = null
    Object.assign(form, { title: '', imageUrl: '', linkUrl: '', categoryId: 0, sort: 0, status: 1 })
    dialogVisible.value = true
}

const openEdit = (row) => {
    editingId.value = row.id
    Object.assign(form, {
        title: row.title || '',
        imageUrl: row.imageUrl || '',
        linkUrl: row.linkUrl || '',
        categoryId: row.categoryId ?? 0,
        sort: row.sort ?? 0,
        status: row.status ?? 1
    })
    dialogVisible.value = true
}

const handleSubmit = async () => {
    if (!form.imageUrl) {
        ElMessage.warning('请先上传轮播图片')
        return
    }
    submitting.value = true
    try {
        const res = editingId.value
            ? await updateAdminBanner(editingId.value, { ...form })
            : await addAdminBanner({ ...form })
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
    await updateAdminBanner(row.id, { status })
    row.status = status
    ElMessage.success(status === 1 ? '已启用' : '已停用')
    emit('changed')
}

const handleDelete = async (row) => {
    try {
        await ElMessageBox.confirm('确定删除这张轮播图吗？', '删除轮播图', {
            type: 'warning',
            confirmButtonText: '删除',
            cancelButtonText: '取消'
        })
    } catch {
        return
    }
    const res = await deleteAdminBanner(row.id)
    ElMessage.success(res.data || res.msg || '删除成功')
    await load()
    emit('changed')
}

onMounted(load)
</script>

<style scoped>
.toolbar {
    align-items: center;
}
.toolbar-tip {
    font-size: 12.5px;
    color: var(--c-text-3);
}
.add-btn {
    margin-left: auto;
}
.position-select {
    width: 160px;
}
.form-hint {
    margin-left: 10px;
    font-size: 12px;
    color: var(--c-text-3);
}
.banner-thumb {
    width: 112px;
    height: 46px;
    border-radius: 6px;
    display: block;
}
.cover-uploader {
    width: 100%;
    height: 110px;
    border: 1px dashed var(--c-border-strong);
    border-radius: 10px;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 6px;
    cursor: pointer;
    background: var(--c-bg-soft);
    transition: border-color 0.2s;
}
.cover-uploader:hover {
    border-color: var(--brand-primary);
}
.upload-text {
    font-size: 13.5px;
    color: var(--c-text-2);
}
.upload-sub {
    font-size: 11.5px;
    color: var(--c-text-3);
}
.cover-preview {
    position: relative;
    width: 100%;
}
.cover-preview img {
    width: 100%;
    height: 130px;
    object-fit: cover;
    border-radius: 10px;
    display: block;
}
.cover-remove {
    position: absolute;
    right: 8px;
    bottom: 8px;
    border: none;
    background: rgba(17, 24, 39, 0.72);
    color: #fff;
    font-size: 12px;
    padding: 5px 10px;
    border-radius: 999px;
    cursor: pointer;
}
.file-input {
    display: none;
}
</style>
