<template>
    <div class="publish-page">
        <div class="publish-head">
            <h1>{{ isEdit ? '编辑帖子' : '发布帖子' }}</h1>
            <p>分享你的经验、问题或想法，找到一起往前走的人。</p>
        </div>

        <div class="publish-card">
            <el-skeleton v-if="loading" :rows="6" animated />

            <template v-else>
                <section class="form-block">
                    <div class="block-head">
                        <span class="block-title">发布栏目</span>
                        <span class="required">必选</span>
                    </div>
                    <div class="column-row">
                        <button
                            v-for="col in COLUMNS"
                            :key="col.id"
                            type="button"
                            class="column-btn"
                            :class="[col.cls, { active: form.categoryId === col.id }]"
                            @click="selectColumn(col.id)"
                        >{{ col.label }}</button>
                    </div>
                    <p class="hint">
                        <template v-if="currentColumn">帖子将发布到「{{ currentColumn.label }}」栏目。</template>
                        <template v-else>也可以直接点选下方话题，系统会按话题自动归类。</template>
                    </p>
                </section>

                <section class="form-block">
                    <div class="block-head">
                        <span class="block-title">标题</span>
                        <span class="required">必填</span>
                    </div>
                    <el-input
                        v-model="form.title"
                        placeholder="一句话说清楚你想聊什么"
                        maxlength="100"
                        show-word-limit
                        size="large"
                    />
                </section>

                <section class="form-block">
                    <div class="block-head">
                        <span class="block-title">正文</span>
                        <span class="required">必填</span>
                    </div>
                    <el-input
                        v-model="form.content"
                        type="textarea"
                        :rows="11"
                        placeholder="写下完整的内容：背景、经历、问题或建议……"
                        maxlength="5000"
                        show-word-limit
                        resize="none"
                    />
                </section>

                <section class="form-block">
                    <div class="block-head">
                        <span class="block-title">配图</span>
                        <span class="optional">可选</span>
                        <span class="topic-count">已选 {{ form.images.length }} / {{ MAX_IMAGES }}</span>
                    </div>
                    <div class="image-grid">
                        <div v-for="(img, index) in form.images" :key="`${img}-${index}`" class="image-item">
                            <img :src="img" alt="配图" />
                            <span v-if="index === 0" class="cover-tag">封面</span>
                            <button type="button" class="image-remove" @click="removeImage(index)">×</button>
                        </div>
                        <div
                            v-if="form.images.length < MAX_IMAGES"
                            class="image-add"
                            :class="{ loading: coverUploading }"
                            @click="pickFile"
                        >
                            <el-icon class="upload-icon"><Plus /></el-icon>
                            <span class="upload-text">{{ coverUploading ? '上传中…' : '添加图片' }}</span>
                            <span class="upload-sub">最多 {{ MAX_IMAGES }} 张</span>
                        </div>
                    </div>
                    <p class="hint">
                        第一张自动作为帖子封面；支持 jpg / png / webp，单张不超过 5MB，可一次多选。
                    </p>
                    <input
                        ref="fileRef"
                        type="file"
                        accept="image/jpeg,image/png,image/gif,image/webp"
                        multiple
                        class="file-input"
                        @change="handleFileChange"
                    />
                </section>

                <section class="form-block">
                    <div class="block-head">
                        <span class="block-title">话题标签</span>
                        <span class="topic-count">已选 {{ selectedTagIds.length }} / 3</span>
                    </div>
                    <p class="block-sub">可以直接点选预设话题，也可以自己输入创建；最多 3 个，也可以不选。</p>

                    <div class="custom-topic">
                        <div class="custom-topic-row">
                            <el-input
                                v-model="customTagName"
                                placeholder="输入话题名称，例如 华南理工"
                                maxlength="12"
                                clearable
                                class="custom-topic-input"
                                @keyup.enter="handleCreateTag"
                            >
                                <template #prefix><span class="hash-prefix">#</span></template>
                            </el-input>
                            <el-button type="primary" plain :loading="creatingTag" @click="handleCreateTag">
                                添加话题
                            </el-button>
                        </div>

                        <div v-if="tagSuggestions.length" class="tag-suggestions">
                            <span class="suggestion-label">已有话题</span>
                            <button
                                v-for="tag in tagSuggestions"
                                :key="tag.id"
                                type="button"
                                class="topic-chip suggestion"
                                @click="pickSuggestion(tag)"
                            >#{{ tag.name }}</button>
                        </div>

                        <p v-if="normalizedTagName && !sameNameTag" class="hint create-hint">
                            将创建新话题 <strong>#{{ normalizedTagName }}</strong> 并自动选中
                        </p>
                    </div>

                    <div v-if="selectedTags.length" class="selected-topics">
                        <span class="suggestion-label">已选</span>
                        <button
                            v-for="tag in selectedTags"
                            :key="tag.id"
                            type="button"
                            class="topic-chip active"
                            @click="toggleTag(tag)"
                        >#{{ tag.name }}<span class="chip-remove">×</span></button>
                    </div>

                    <div class="topic-groups">
                        <div
                            v-for="group in tagGroups"
                            v-show="group.tags.length && (!form.categoryId || form.categoryId === group.id)"
                            :key="group.id"
                            class="topic-group"
                        >
                            <div class="group-label">{{ group.label }}</div>
                            <div class="topic-list">
                                <button
                                    v-for="tag in group.tags"
                                    :key="tag.id"
                                    type="button"
                                    class="topic-chip"
                                    :class="{ active: isTagSelected(tag.id) }"
                                    @click="toggleTag(tag)"
                                >#{{ tag.name }}</button>
                            </div>
                        </div>
                        <p v-if="!tags.length" class="hint">暂无可用话题</p>
                    </div>

                    <p class="hint">
                        不选话题也可以发布，帖子会出现在首页和栏目页；选了话题还会额外出现在对应话题页。
                    </p>
                </section>

                <div class="form-actions">
                    <el-button @click="cancel">取消</el-button>
                    <el-button type="primary" :loading="submitting" class="submit-btn" @click="handleSubmit">
                        {{ isEdit ? '保存修改' : '发布帖子' }}
                    </el-button>
                </div>
            </template>
        </div>
    </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { addPost, getPostDetail, updatePost, uploadImage } from '@/api/post'
import { getTagList, createOrGetTag } from '@/api/tag'
import { getCategoryList } from '@/api/category'
import { COLUMNS } from '@/utils/format'

const route = useRoute()
const router = useRouter()

const postId = computed(() => route.params.id)
const isEdit = computed(() => !!postId.value)

const MAX_IMAGES = 5

const form = ref({
    title: '',
    content: '',
    categoryId: null,
    images: []
})
const selectedTagIds = ref([])
const tags = ref([])
const allCategories = ref([])
const loading = ref(false)
const submitting = ref(false)
const coverUploading = ref(false)
const fileRef = ref(null)
const customTagName = ref('')
const creatingTag = ref(false)

const COLUMN_IDS = COLUMNS.map((col) => col.id)

const tagGroups = computed(() =>
    COLUMNS.map((col) => ({
        ...col,
        tags: tags.value.filter((tag) => Number(tag.categoryId) === col.id)
    }))
)

const currentColumn = computed(
    () => COLUMNS.find((col) => col.id === form.value.categoryId) || null
)

const selectColumn = (id) => {
    if (form.value.categoryId === id) return
    form.value.categoryId = id
    selectedTagIds.value = selectedTagIds.value.filter((tagId) => {
        const tag = tags.value.find((item) => item.id === tagId)
        return tag && Number(tag.categoryId) === id
    })
}

const isTagSelected = (id) => selectedTagIds.value.includes(id)

const toggleTag = (tag) => {
    if (isTagSelected(tag.id)) {
        selectedTagIds.value = selectedTagIds.value.filter((id) => id !== tag.id)
        return
    }
    if (selectedTagIds.value.length >= 3) {
        ElMessage.warning('最多选择 3 个话题')
        return
    }
    if (!form.value.categoryId) {
        form.value.categoryId = Number(tag.categoryId)
    }
    selectedTagIds.value = [...selectedTagIds.value, tag.id]
}

// ============ 自定义话题 ============
const normalizeTagName = (value) => (value || '').trim().replace(/^#+/, '').trim()

const normalizedTagName = computed(() => normalizeTagName(customTagName.value))

// 已存在的同名话题：直接复用，不重复建库
const sameNameTag = computed(() => {
    const name = normalizedTagName.value
    if (!name) return null
    return tags.value.find((tag) => tag.name === name) || null
})

// 输入联想：跨栏目匹配，避免同名话题被栏目割裂
const tagSuggestions = computed(() => {
    const keyword = normalizedTagName.value
    if (!keyword) return []
    return tags.value
        .filter((tag) => tag.name.includes(keyword) && tag.name !== keyword && !isTagSelected(tag.id))
        .slice(0, 6)
})

const selectedTags = computed(() => tags.value.filter((tag) => isTagSelected(tag.id)))

const pickSuggestion = (tag) => {
    toggleTag(tag)
    customTagName.value = ''
}

const handleCreateTag = async () => {
    const name = normalizedTagName.value
    if (!name) {
        ElMessage.warning('请输入话题名称')
        return
    }
    if (name.length > 12) {
        ElMessage.warning('话题名称最多 12 个字')
        return
    }
    if (!form.value.categoryId) {
        ElMessage.warning('请先选择发布栏目，再创建话题')
        return
    }
    // 已存在同名话题：直接选中，避免创建重复标签
    if (sameNameTag.value) {
        pickSuggestion(sameNameTag.value)
        return
    }
    if (selectedTagIds.value.length >= 3) {
        ElMessage.warning('最多选择 3 个话题')
        return
    }

    creatingTag.value = true
    try {
        const res = await createOrGetTag({ name, categoryId: form.value.categoryId })
        const tag = res.data?.tag
        if (!tag) return
        if (!tags.value.some((item) => item.id === tag.id)) {
            tags.value.push(tag)
        }
        if (!isTagSelected(tag.id)) {
            selectedTagIds.value = [...selectedTagIds.value, tag.id]
        }
        customTagName.value = ''
        ElMessage.success(res.data?.created ? `已创建话题 #${tag.name}` : `已选中话题 #${tag.name}`)
    } catch {
        // 错误提示已由请求拦截器统一处理
    } finally {
        creatingTag.value = false
    }
}

const pickFile = () => {
    if (coverUploading.value) return
    fileRef.value?.click()
}
const removeImage = (index) => {
    form.value.images.splice(index, 1)
}

const handleFileChange = async (event) => {
    const files = Array.from(event.target.files || [])
    // 重置 input，保证连续选同一张图也能触发 change
    event.target.value = ''
    if (!files.length) return

    const remain = MAX_IMAGES - form.value.images.length
    if (remain <= 0) {
        ElMessage.warning(`最多上传 ${MAX_IMAGES} 张图片`)
        return
    }

    // 追加而不是替换；超出上限的部分忽略
    const picked = files.slice(0, remain)
    if (files.length > remain) {
        ElMessage.warning(`最多上传 ${MAX_IMAGES} 张图片，已忽略多出的 ${files.length - remain} 张`)
    }

    coverUploading.value = true
    let success = 0
    try {
        for (const file of picked) {
            if (file.size > 5 * 1024 * 1024) {
                ElMessage.warning(`${file.name} 超过 5MB，已跳过`)
                continue
            }
            const data = new FormData()
            data.append('file', file)
            try {
                const res = await uploadImage(data)
                if (res.data) {
                    form.value.images.push(res.data)
                    success += 1
                }
            } catch {
                // 单张失败不阻塞其余图片，错误提示已由请求拦截器统一处理
            }
        }
    } finally {
        coverUploading.value = false
    }
    if (success) ElMessage.success(`已添加 ${success} 张图片`)
}

const resolveColumnId = (categoryId) => {
    if (COLUMN_IDS.includes(categoryId)) return categoryId
    const category = allCategories.value.find((item) => item.id === categoryId)
    if (category && COLUMN_IDS.includes(category.parentId)) return category.parentId
    return null
}

const loadPost = async () => {
    loading.value = true
    try {
        const res = await getPostDetail(postId.value)
        const post = res.data
        form.value.title = post.title || ''
        form.value.content = post.content || ''
        const images = Array.isArray(post.images) && post.images.length
            ? post.images
            : (post.coverImage ? [post.coverImage] : [])
        form.value.images = [...images]
        form.value.categoryId = resolveColumnId(post.categoryId)
        selectedTagIds.value = (post.tags || []).map((tag) => tag.id)
    } catch {
        router.replace('/my-posts')
    } finally {
        loading.value = false
    }
}

const handleSubmit = async () => {
    if (!form.value.categoryId) {
        ElMessage.warning('请选择发布栏目')
        return
    }
    if (!form.value.title.trim()) {
        ElMessage.warning('请输入标题')
        return
    }
    if (!form.value.content.trim()) {
        ElMessage.warning('请输入正文内容')
        return
    }

    const payload = {
        title: form.value.title.trim(),
        content: form.value.content.trim(),
        categoryId: form.value.categoryId,
        tagIds: selectedTagIds.value,
        images: form.value.images,
        coverImage: form.value.images[0] || ''
    }

    submitting.value = true
    try {
        if (isEdit.value) {
            await updatePost(postId.value, payload)
            ElMessage.success('修改已保存')
            router.replace(`/post/detail/${postId.value}`)
        } else {
            await addPost(payload)
            ElMessage.success('发布成功')
            router.replace('/my-posts')
        }
    } catch {
        // 错误提示已由请求拦截器统一处理
    } finally {
        submitting.value = false
    }
}

const cancel = () => router.back()

onMounted(async () => {
    const [categoryRes, tagRes] = await Promise.all([
        getCategoryList().catch(() => null),
        getTagList().catch(() => null)
    ])
    allCategories.value = categoryRes?.data || []
    tags.value = tagRes?.data || []
    if (isEdit.value) {
        await loadPost()
        return
    }
    // 从话题页带过来：预选栏目和话题
    const queryCategory = Number(route.query.categoryId)
    if (COLUMN_IDS.includes(queryCategory)) {
        form.value.categoryId = queryCategory
    }
    const queryTag = Number(route.query.tagId)
    if (queryTag) {
        const tag = tags.value.find((item) => item.id === queryTag)
        if (tag) {
            if (!form.value.categoryId) form.value.categoryId = Number(tag.categoryId)
            if (Number(tag.categoryId) === form.value.categoryId) {
                selectedTagIds.value = [tag.id]
            }
        }
    }
})
</script>

<style scoped>
.publish-page {
    max-width: 860px;
    margin: 0 auto;
    padding: 26px 20px 150px;
}
.publish-head {
    margin-bottom: 16px;
}
.publish-head h1 {
    font-size: 22px;
    font-weight: 700;
    color: var(--c-text-1);
    margin-bottom: 6px;
}
.publish-head p {
    font-size: 13.5px;
    color: var(--c-text-2);
}

.publish-card {
    background: var(--c-bg-panel);
    border: 1px solid var(--c-border);
    border-radius: 14px;
    padding: 8px 24px 24px;
}

.form-block {
    padding: 20px 0;
    border-bottom: 1px solid var(--c-bg-soft);
}
.block-head {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 12px;
}
.block-title {
    font-size: 14.5px;
    font-weight: 600;
    color: var(--c-text-1);
}
.required {
    font-size: 11.5px;
    color: var(--c-danger);
    background: color-mix(in srgb, var(--c-danger) 12%, transparent);
    border-radius: 4px;
    padding: 1px 6px;
}
.optional {
    font-size: 11.5px;
    color: var(--c-text-3);
    background: var(--c-bg-soft);
    border-radius: 4px;
    padding: 1px 6px;
}
.topic-count {
    margin-left: auto;
    font-size: 12px;
    color: var(--c-text-3);
}
.block-sub {
    font-size: 12.5px;
    color: var(--c-text-3);
    margin-bottom: 12px;
}
.hint {
    margin-top: 10px;
    font-size: 12.5px;
    color: var(--c-text-3);
    line-height: 1.6;
}

.column-row {
    display: flex;
    flex-wrap: wrap;
    gap: 10px;
}
.column-btn {
    border: 1px solid var(--c-border);
    background: var(--c-bg-panel);
    color: var(--c-text-2);
    font-size: 14px;
    padding: 8px 20px;
    border-radius: 10px;
    cursor: pointer;
    font-family: inherit;
    transition: all 0.2s;
}
.column-btn:hover {
    border-color: var(--c-border-strong);
    background: var(--c-bg-soft);
}
.column-btn.active.job {
    color: var(--brand-green);
    border-color: var(--brand-green);
    background: var(--brand-green-soft);
    font-weight: 500;
}
.column-btn.active.kaoyan {
    color: var(--brand-primary);
    border-color: var(--brand-primary);
    background: var(--brand-primary-soft);
    font-weight: 500;
}
.column-btn.active.gongkao {
    color: var(--c-warning);
    border-color: var(--c-warning);
    background: color-mix(in srgb, var(--c-warning) 12%, transparent);
    font-weight: 500;
}

.image-grid {
    display: flex;
    flex-wrap: wrap;
    gap: 12px;
}
.image-item,
.image-add {
    width: 148px;
    height: 112px;
    border-radius: 10px;
    overflow: hidden;
}
.image-item {
    position: relative;
    border: 1px solid var(--c-border);
    background: var(--c-bg-soft);
}
.image-item img {
    display: block;
    width: 100%;
    height: 100%;
    object-fit: cover;
}
.cover-tag {
    position: absolute;
    left: 8px;
    top: 8px;
    font-size: 11px;
    color: #fff;
    background: rgba(22, 163, 74, 0.9);
    border-radius: 999px;
    padding: 2px 8px;
}
.image-remove {
    position: absolute;
    right: 6px;
    top: 6px;
    width: 20px;
    height: 20px;
    line-height: 18px;
    border: none;
    border-radius: 50%;
    background: rgba(17, 24, 39, 0.65);
    color: #fff;
    font-size: 14px;
    cursor: pointer;
    padding: 0;
    font-family: inherit;
}
.image-remove:hover {
    background: rgba(220, 38, 38, 0.9);
}
.image-add {
    border: 1px dashed var(--c-border-strong);
    background: var(--c-bg-soft);
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 4px;
    cursor: pointer;
    transition: border-color 0.2s, background 0.2s;
}
.image-add:hover {
    border-color: var(--brand-primary);
    background: var(--brand-primary-soft);
}
.image-add.loading {
    pointer-events: none;
    opacity: 0.6;
}
.upload-icon {
    font-size: 20px;
    color: var(--c-text-3);
}
.upload-text {
    font-size: 12.5px;
    color: var(--c-text-2);
}
.upload-sub {
    font-size: 11px;
    color: var(--c-text-3);
}
.file-input {
    display: none;
}

.custom-topic {
    margin-bottom: 14px;
}
.custom-topic-row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;
}
.custom-topic-input {
    max-width: 320px;
}
.hash-prefix {
    color: var(--c-text-3);
    font-weight: 600;
}
.tag-suggestions {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;
    margin-top: 10px;
}
.suggestion-label {
    flex-shrink: 0;
    font-size: 12px;
    color: var(--c-text-3);
}
.topic-chip.suggestion {
    border-style: dashed;
}
.create-hint strong {
    color: var(--brand-primary);
    font-weight: 600;
}
.selected-topics {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;
    margin-bottom: 14px;
    padding: 10px 12px;
    background: var(--brand-primary-soft);
    border: 1px solid var(--c-border);
    border-radius: 10px;
}
.chip-remove {
    margin-left: 6px;
    opacity: 0.75;
}

.topic-groups {
    display: flex;
    flex-direction: column;
    gap: 14px;
}
.topic-group {
    display: flex;
    align-items: flex-start;
    gap: 14px;
}
.group-label {
    flex-shrink: 0;
    width: 60px;
    font-size: 12.5px;
    color: var(--c-text-3);
    padding-top: 6px;
}
.topic-list {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
}
.topic-chip {
    border: 1px solid var(--c-border);
    background: var(--c-bg-panel);
    color: var(--c-text-2);
    font-size: 13px;
    padding: 5px 12px;
    border-radius: 999px;
    cursor: pointer;
    font-family: inherit;
    transition: all 0.2s;
}
.topic-chip:hover {
    border-color: var(--c-border-strong);
    color: var(--brand-primary);
}
.topic-chip.active {
    background: var(--brand-primary);
    border-color: var(--brand-primary);
    color: #fff;
}

.form-actions {
    display: flex;
    justify-content: flex-end;
    gap: 10px;
    padding-top: 20px;
    padding-right: 64px;
}
.submit-btn {
    padding-left: 26px;
    padding-right: 26px;
}

@media (max-width: 640px) {
    .publish-page {
        padding: 16px 12px 40px;
    }
    .publish-card {
        padding: 4px 16px 18px;
    }
    .topic-group {
        flex-direction: column;
        gap: 6px;
    }
    .group-label {
        padding-top: 0;
    }
    .image-item,
    .image-add {
        flex: 1 1 calc(50% - 6px);
        width: auto;
    }
    .custom-topic-input {
        max-width: 100%;
    }
}
</style>
