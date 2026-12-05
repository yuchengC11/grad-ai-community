<template>
    <div class="page-container mine-page">
        <section class="panel profile-card">
            <div class="avatar-wrap" @click="openAvatarUpload">
                <el-avatar :size="72" :src="userInfo.avatar || undefined" class="avatar">
                    {{ (userInfo.nickname || 'U').charAt(0) }}
                </el-avatar>
                <span class="avatar-mask">
                    <el-icon><Camera /></el-icon>
                </span>
            </div>

            <div class="profile-info">
                <h1 class="nickname">
                    {{ userInfo.nickname || '未设置昵称' }}
                    <span v-if="isVerified" class="verified-badge">已认证</span>
                </h1>
                <p class="profile-sub">
                    <span>{{ userInfo.school || '未设置学校' }}</span>
                    <span class="dot">·</span>
                    <span>{{ userInfo.major || '未设置专业' }}</span>
                </p>
                <div class="stats">
                    <div class="stat-item">
                        <span class="stat-value">{{ stats.postCount || 0 }}</span>
                        <span class="stat-label">帖子</span>
                    </div>
                    <div class="stat-item">
                        <span class="stat-value">{{ stats.totalLikes || 0 }}</span>
                        <span class="stat-label">获赞</span>
                    </div>
                    <div class="stat-item">
                        <span class="stat-value">{{ stats.commentCount || 0 }}</span>
                        <span class="stat-label">评论</span>
                    </div>
                    <div class="stat-item">
                        <span class="stat-value">{{ userInfo.creditScore ?? 100 }}</span>
                        <span class="stat-label">信用分</span>
                    </div>
                </div>
            </div>

            <el-button class="edit-btn" plain @click="openEditDialog">
                <el-icon><Edit /></el-icon>
                <span>编辑资料</span>
            </el-button>
        </section>

        <section class="panel verify-card">
            <div class="verify-head">
                <span class="verify-icon"><el-icon><Postcard /></el-icon></span>
                <div class="verify-text">
                    <h2>学生认证</h2>
                    <p v-if="isVerified">已认证 · 学号 {{ maskedStudentNo }}</p>
                    <p v-else>提交学号完成认证，认证成功可获得 5 点信用积分</p>
                </div>
                <span v-if="isVerified" class="verify-badge">已认证</span>
            </div>
            <div v-if="!isVerified" class="verify-form">
                <el-input v-model="studentNo" placeholder="请输入 8-12 位学号" maxlength="12" />
                <el-button type="primary" :loading="verifyLoading" :disabled="!studentNo.trim()" @click="submitVerify">
                    立即认证
                </el-button>
            </div>
        </section>

        <section class="panel menu-list">
            <div class="menu-item" @click="$router.push('/my-posts')">
                <span class="menu-icon"><el-icon><Document /></el-icon></span>
                <span>我的帖子</span>
                <el-icon class="arrow"><ArrowRight /></el-icon>
            </div>
            <div class="menu-item" @click="$router.push('/favorites')">
                <span class="menu-icon"><el-icon><Star /></el-icon></span>
                <span>我的收藏</span>
                <el-icon class="arrow"><ArrowRight /></el-icon>
            </div>
            <div class="menu-item" @click="$router.push('/likes')">
                <span class="menu-icon"><el-icon><Pointer /></el-icon></span>
                <span>我的点赞</span>
                <el-icon class="arrow"><ArrowRight /></el-icon>
            </div>
            <div v-if="userInfo.role !== 'ADMIN'" class="menu-item" @click="$router.push('/my-comments')">
                <span class="menu-icon"><el-icon><ChatDotRound /></el-icon></span>
                <span>我的评论</span>
                <el-icon class="arrow"><ArrowRight /></el-icon>
            </div>
            <div v-if="userInfo.role !== 'ADMIN'" class="menu-item" @click="$router.push('/my-reports')">
                <span class="menu-icon"><el-icon><Warning /></el-icon></span>
                <span>我的举报</span>
                <el-icon class="arrow"><ArrowRight /></el-icon>
            </div>
            <div class="menu-item" @click="$router.push('/message')">
                <span class="menu-icon"><el-icon><Bell /></el-icon></span>
                <span>消息中心</span>
                <el-icon class="arrow"><ArrowRight /></el-icon>
            </div>
            <div class="menu-item" @click="openPasswordDialog">
                <span class="menu-icon"><el-icon><Lock /></el-icon></span>
                <span>修改密码</span>
                <el-icon class="arrow"><ArrowRight /></el-icon>
            </div>
            <div class="menu-item danger" @click="logout">
                <span class="menu-icon"><el-icon><SwitchButton /></el-icon></span>
                <span>退出登录</span>
                <el-icon class="arrow"><ArrowRight /></el-icon>
            </div>
        </section>

        <el-dialog v-model="editVisible" title="编辑资料" width="min(480px, 92vw)">
            <el-form ref="editRef" :model="editForm" :rules="editRules" label-width="80px">
                <el-form-item label="昵称" prop="nickname">
                    <el-input v-model="editForm.nickname" />
                </el-form-item>
                <el-form-item label="学校">
                    <el-input v-model="editForm.school" placeholder="请输入学校名称" />
                </el-form-item>
                <el-form-item label="专业">
                    <el-input v-model="editForm.major" placeholder="请输入专业名称" />
                </el-form-item>
                <el-form-item label="兴趣方向">
                    <el-radio-group v-model="editForm.interestTag">
                        <el-radio :label="1">就业</el-radio>
                        <el-radio :label="2">考研</el-radio>
                        <el-radio :label="3">考公</el-radio>
                    </el-radio-group>
                </el-form-item>
            </el-form>
            <template #footer>
                <el-button @click="editVisible = false">取消</el-button>
                <el-button type="primary" :loading="saveLoading" @click="saveEdit">保存</el-button>
            </template>
        </el-dialog>

        <el-dialog v-model="passwordVisible" title="修改密码" width="min(420px, 92vw)">
            <el-form ref="passwordRef" :model="passwordForm" :rules="passwordRules" label-width="86px">
                <el-form-item label="原密码" prop="oldPassword">
                    <el-input v-model="passwordForm.oldPassword" type="password" show-password placeholder="请输入原密码" />
                </el-form-item>
                <el-form-item label="新密码" prop="newPassword">
                    <el-input v-model="passwordForm.newPassword" type="password" show-password placeholder="6-20 位" />
                </el-form-item>
                <el-form-item label="确认新密码" prop="confirmPassword">
                    <el-input v-model="passwordForm.confirmPassword" type="password" show-password placeholder="再次输入新密码" />
                </el-form-item>
            </el-form>
            <template #footer>
                <el-button @click="passwordVisible = false">取消</el-button>
                <el-button type="primary" :loading="passwordSaving" @click="savePassword">确认修改</el-button>
            </template>
        </el-dialog>

        <input
            ref="avatarInput"
            type="file"
            accept="image/*"
            class="file-input"
            @change="handleAvatarUpload"
        />
    </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
    ArrowRight,
    Bell,
    Camera,
    ChatDotRound,
    Document,
    Edit,
    Lock,
    Pointer,
    Postcard,
    Star,
    SwitchButton,
    Warning
} from '@element-plus/icons-vue'
import { getUserInfo, getUserStats, updateUserInfo, uploadAvatar, changePassword, verifyStudent } from '@/api/user'

const router = useRouter()

const userInfo = ref({})
const stats = ref({})
const editVisible = ref(false)
const saveLoading = ref(false)
const editRef = ref(null)
const avatarInput = ref(null)

// 学生认证
const studentNo = ref('')
const verifyLoading = ref(false)
const isVerified = computed(() => userInfo.value.verifyStatus === 'VERIFIED')
const maskedStudentNo = computed(() => {
    const no = userInfo.value.studentNo || ''
    return no.length >= 6 ? `${no.slice(0, 3)}****${no.slice(-2)}` : no
})

const submitVerify = async () => {
    verifyLoading.value = true
    try {
        const res = await verifyStudent(studentNo.value.trim())
        ElMessage.success(res.msg || '学生认证成功')
        studentNo.value = ''
        await fetchUserInfo()
    } finally {
        verifyLoading.value = false
    }
}

const editForm = ref({
    nickname: '',
    school: '',
    major: '',
    interestTag: 1
})

const editRules = {
    nickname: [
        { required: true, message: '昵称不能为空', trigger: 'blur' },
        { min: 2, max: 10, message: '昵称长度为 2-10 位', trigger: 'blur' }
    ]
}

// 修改密码
const passwordVisible = ref(false)
const passwordSaving = ref(false)
const passwordRef = ref(null)
const passwordForm = ref({ oldPassword: '', newPassword: '', confirmPassword: '' })

const validateConfirm = (rule, value, callback) => {
    if (!value) {
        callback(new Error('请再次输入新密码'))
    } else if (value !== passwordForm.value.newPassword) {
        callback(new Error('两次输入的新密码不一致'))
    } else {
        callback()
    }
}
const passwordRules = {
    oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
    newPassword: [
        { required: true, message: '请输入新密码', trigger: 'blur' },
        { min: 6, max: 20, message: '新密码长度需为 6-20 位', trigger: 'blur' }
    ],
    confirmPassword: [{ required: true, validator: validateConfirm, trigger: 'blur' }]
}

const openPasswordDialog = () => {
    passwordForm.value = { oldPassword: '', newPassword: '', confirmPassword: '' }
    passwordVisible.value = true
}

const savePassword = () => {
    passwordRef.value.validate(async (valid) => {
        if (!valid) return
        passwordSaving.value = true
        try {
            const res = await changePassword({
                oldPassword: passwordForm.value.oldPassword,
                newPassword: passwordForm.value.newPassword
            })
            ElMessage.success(res.data || '密码修改成功')
            passwordVisible.value = false
        } finally {
            passwordSaving.value = false
        }
    })
}

const loadStats = async (id) => {
    if (!id) return
    try {
        const res = await getUserStats(id)
        stats.value = res.data || {}
    } catch {
        stats.value = {}
    }
}

const fetchUserInfo = async () => {
    try {
        const res = await getUserInfo()
        userInfo.value = res.data || {}
        // 同步本地缓存，避免认证状态等字段过期
        localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
        editForm.value = { ...res.data }
        loadStats(res.data?.id)
    } catch {
        const local = localStorage.getItem('userInfo')
        if (local) userInfo.value = JSON.parse(local)
    }
}

const openEditDialog = () => {
    editForm.value = { ...userInfo.value }
    editVisible.value = true
}

const saveEdit = () => {
    editRef.value.validate(async (valid) => {
        if (!valid) return
        saveLoading.value = true
        try {
            await updateUserInfo(editForm.value)
            ElMessage.success('保存成功')
            editVisible.value = false
            await fetchUserInfo()
        } finally {
            saveLoading.value = false
        }
    })
}

const openAvatarUpload = () => avatarInput.value?.click()

const handleAvatarUpload = async (event) => {
    const file = event.target.files?.[0]
    event.target.value = ''
    if (!file) return
    if (!file.type.startsWith('image/')) {
        ElMessage.error('请上传图片文件')
        return
    }
    if (file.size > 2 * 1024 * 1024) {
        ElMessage.error('图片大小不能超过 2MB')
        return
    }
    try {
        const data = new FormData()
        data.append('avatar', file)
        const res = await uploadAvatar(data)
        userInfo.value.avatar = res.data
        localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
        ElMessage.success('头像更新成功')
    } catch {
        ElMessage.error('头像上传失败，请重试')
    }
}

const logout = async () => {
    try {
        await ElMessageBox.confirm('确定要退出登录吗？', '提示', {
            confirmButtonText: '退出',
            cancelButtonText: '取消'
        })
    } catch {
        return
    }
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
    localStorage.removeItem('userId')
    router.push('/login')
}

onMounted(fetchUserInfo)
</script>

<style scoped>
.mine-page {
    max-width: 760px;
}

.profile-card {
    display: flex;
    align-items: center;
    gap: 20px;
    padding: 24px;
    position: relative;
    overflow: hidden;
}
.profile-card::before {
    content: '';
    position: absolute;
    inset: 0;
    background: var(--brand-primary-soft);
    opacity: 0.55;
    pointer-events: none;
}
.avatar-wrap,
.profile-info,
.edit-btn {
    position: relative;
}
.avatar-wrap {
    cursor: pointer;
    border-radius: 50%;
    flex-shrink: 0;
    position: relative;
}
.avatar {
    background: var(--brand-primary-soft);
    color: var(--brand-primary);
    font-size: 24px;
    font-weight: 600;
    border: 2px solid #fff;
    box-shadow: 0 0 0 1px #d9e8f8;
}
.avatar-mask {
    position: absolute;
    right: -2px;
    bottom: -2px;
    width: 24px;
    height: 24px;
    border-radius: 50%;
    background: var(--brand-primary);
    color: #fff;
    font-size: 13px;
    display: flex;
    align-items: center;
    justify-content: center;
    border: 2px solid #fff;
}
.profile-info {
    flex: 1;
    min-width: 0;
}
.nickname {
    font-size: 20px;
    font-weight: 700;
    color: #111827;
    margin-bottom: 5px;
}
.profile-sub {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 13px;
    color: #6b7280;
    margin-bottom: 12px;
    flex-wrap: wrap;
}
.profile-sub .dot {
    color: #d1d5db;
}
.stats {
    display: flex;
    gap: 26px;
}
.stat-item {
    display: flex;
    align-items: baseline;
    gap: 5px;
}
.stat-value {
    font-size: 16px;
    font-weight: 600;
    color: #111827;
}
.stat-label {
    font-size: 12px;
    color: #9ca3af;
}
.edit-btn {
    margin-left: auto;
    align-self: flex-start;
    border-radius: 999px;
    flex-shrink: 0;
}

.verified-badge {
    margin-left: 8px;
    padding: 2px 8px;
    border-radius: 999px;
    background: #e8f7ee;
    color: #246b52;
    font-size: 11px;
    font-weight: 600;
    vertical-align: middle;
}

.verify-card {
    margin-top: 14px;
    padding: 18px 20px;
}
.verify-head {
    display: flex;
    align-items: center;
    gap: 12px;
}
.verify-icon {
    width: 34px;
    height: 34px;
    border-radius: 10px;
    background: var(--brand-primary-soft);
    color: var(--brand-primary);
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 17px;
    flex-shrink: 0;
}
.verify-text {
    flex: 1;
    min-width: 0;
}
.verify-text h2 {
    font-size: 15px;
    font-weight: 600;
    color: #111827;
    margin-bottom: 3px;
}
.verify-text p {
    font-size: 12.5px;
    color: #6b7280;
}
.verify-badge {
    padding: 4px 10px;
    border-radius: 999px;
    background: #e8f7ee;
    color: #246b52;
    font-size: 12px;
    font-weight: 600;
}
.verify-form {
    display: flex;
    gap: 10px;
    margin-top: 14px;
}
.verify-form .el-input {
    max-width: 260px;
}

.menu-list {
    margin-top: 14px;
    overflow: hidden;
}
.menu-item {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 15px 20px;
    font-size: 14px;
    color: #374151;
    border-bottom: 1px solid #f5f6f7;
    cursor: pointer;
    transition: background 0.2s;
}
.menu-item:last-child {
    border-bottom: none;
}
.menu-item:hover {
    background: #fafbfc;
}
.menu-icon {
    width: 30px;
    height: 30px;
    border-radius: 9px;
    background: var(--brand-primary-soft);
    color: var(--brand-primary);
    display: inline-flex;
    align-items: center;
    justify-content: center;
    font-size: 16px;
    flex-shrink: 0;
}
.menu-item.danger {
    color: #ef4444;
}
.menu-item.danger .menu-icon {
    background: #fef2f2;
    color: #ef4444;
}
.arrow {
    margin-left: auto;
    color: #c7ccd4;
    font-size: 15px;
}
.file-input {
    display: none;
}

@media (max-width: 640px) {
    .profile-card {
        flex-wrap: wrap;
        gap: 14px;
        padding: 18px;
    }
    .edit-btn {
        margin-left: 0;
        align-self: center;
    }
    .stats {
        gap: 18px;
    }
}
</style>
