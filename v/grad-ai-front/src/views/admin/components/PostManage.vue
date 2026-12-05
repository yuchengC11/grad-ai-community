<template>
    <div>
        <div class="toolbar">
            <el-input
                v-model="keyword"
                placeholder="搜索帖子标题"
                clearable
                class="search-input"
                @keyup.enter="search"
            />
            <el-button type="primary" @click="search">搜索</el-button>
        </div>
        <el-table :data="list" v-loading="loading" stripe>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column label="标题" min-width="180">
                <template #default="{ row }">
                    <span class="link-text" @click="openPost(row.id)">{{ row.title }}</span>
                </template>
            </el-table-column>
            <el-table-column prop="content" label="内容摘要" min-width="200" show-overflow-tooltip />
            <el-table-column prop="nickname" label="作者" width="110" />
            <el-table-column prop="viewCount" label="浏览" width="70" />
            <el-table-column prop="likeCount" label="点赞" width="70" />
            <el-table-column prop="commentCount" label="评论" width="70" />
            <el-table-column label="发布时间" width="150">
                <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="110" fixed="right">
                <template #default="{ row }">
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
    </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getAdminPosts, deleteAdminPost } from '@/api/admin'
import { formatTime } from '@/utils/format'

const emit = defineEmits(['changed'])
const router = useRouter()
const pageSize = 10
const loading = ref(false)
const keyword = ref('')
const list = ref([])
const total = ref(0)
const page = ref(1)

const load = async () => {
    loading.value = true
    try {
        const res = await getAdminPosts({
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

const openPost = (id) => {
    if (id) router.push(`/post/detail/${id}`)
}

const handleDelete = async (row) => {
    try {
        await ElMessageBox.confirm(`确定删除帖子「${row.title}」吗？该操作不可恢复。`, '删除帖子', {
            type: 'warning',
            confirmButtonText: '删除',
            cancelButtonText: '取消'
        })
    } catch {
        return
    }
    const res = await deleteAdminPost(row.id)
    ElMessage.success(res.msg || '删除成功')
    await load()
    emit('changed')
}

onMounted(load)
</script>
