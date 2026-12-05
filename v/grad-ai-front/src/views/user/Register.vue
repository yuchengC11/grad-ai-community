<template>
    <div class="auth-page">
        <div class="auth-card">
            <div class="brand">
                <img src="/logo.png" alt="毕业生互助社区" class="brand-logo" />
                <span class="brand-name">毕业生互助社区</span>
            </div>

            <h1 class="auth-title">注册账号</h1>
            <p class="auth-sub">创建账号，加入毕业生互助社区</p>

            <el-form ref="regRef" :model="form" :rules="rules" label-width="0">
                <el-form-item prop="username">
                    <el-input v-model="form.username" placeholder="账号（4-16 位）" size="large" />
                </el-form-item>
                <el-form-item prop="nickname">
                    <el-input v-model="form.nickname" placeholder="昵称（2-10 位）" size="large" />
                </el-form-item>
                <el-form-item prop="password">
                    <el-input
                        v-model="form.password"
                        type="password"
                        placeholder="密码（6-20 位）"
                        size="large"
                        show-password
                    />
                </el-form-item>
                <el-form-item prop="interestTag">
                    <div class="interest-row">
                        <button
                            v-for="item in interests"
                            :key="item.value"
                            type="button"
                            class="interest-btn"
                            :class="{ active: form.interestTag === item.value }"
                            @click="form.interestTag = item.value"
                        >{{ item.label }}</button>
                    </div>
                </el-form-item>
                <el-button type="primary" size="large" class="submit-btn" :loading="loading" @click="handleReg">
                    注册
                </el-button>
            </el-form>

            <p class="footer-tip">
                已有账号？<span class="link" @click="$router.push('/login')">去登录</span>
            </p>
        </div>
    </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { register } from '@/api/user'

const router = useRouter()
const regRef = ref(null)
const loading = ref(false)

const interests = [
    { value: '1', label: '就业' },
    { value: '2', label: '考研' },
    { value: '3', label: '考公' }
]

const form = ref({
    username: '',
    nickname: '',
    password: '',
    interestTag: '1'
})

const rules = {
    username: [
        { required: true, message: '请输入账号', trigger: 'blur' },
        { min: 4, max: 16, message: '账号 4-16 位', trigger: 'blur' }
    ],
    nickname: [
        { required: true, message: '请输入昵称', trigger: 'blur' },
        { min: 2, max: 10, message: '昵称 2-10 位', trigger: 'blur' }
    ],
    password: [
        { required: true, message: '请输入密码', trigger: 'blur' },
        { min: 6, max: 20, message: '密码 6-20 位', trigger: 'blur' }
    ],
    interestTag: [{ required: true, message: '请选择兴趣方向', trigger: 'change' }]
}

const handleReg = () => {
    regRef.value.validate(async (valid) => {
        if (!valid) return
        loading.value = true
        try {
            await register(form.value)
            ElMessage.success('注册成功，请登录')
            router.push('/login')
        } finally {
            loading.value = false
        }
    })
}
</script>

<style scoped>
.auth-page {
    min-height: 100vh;
    background: #f6f7f9;
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 20px;
}
.auth-card {
    width: 400px;
    max-width: 100%;
    background: #fff;
    border: 1px solid #eef0f2;
    border-radius: 16px;
    padding: 32px;
    box-shadow: 0 10px 30px rgba(17, 24, 39, 0.04);
}
.brand {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    margin-bottom: 22px;
}
.brand-logo {
    width: 30px;
    height: 30px;
    object-fit: contain;
    border-radius: 8px;
}
.brand-name {
    font-size: 15px;
    font-weight: 600;
    color: #111827;
}
.auth-title {
    text-align: center;
    font-size: 22px;
    font-weight: 700;
    color: #111827;
    margin-bottom: 6px;
}
.auth-sub {
    text-align: center;
    font-size: 12.5px;
    color: #9ca3af;
    margin-bottom: 22px;
}
.interest-row {
    display: flex;
    gap: 8px;
    width: 100%;
}
.interest-btn {
    flex: 1;
    border: 1px solid #e5e7eb;
    background: #fff;
    color: #4b5563;
    font-size: 13.5px;
    padding: 8px 0;
    border-radius: 8px;
    cursor: pointer;
    font-family: inherit;
    transition: all 0.2s;
}
.interest-btn:hover {
    border-color: #c3d9f3;
}
.interest-btn.active {
    background: var(--brand-primary-soft);
    border-color: var(--brand-primary);
    color: var(--brand-primary);
    font-weight: 500;
}
.submit-btn {
    width: 100%;
    margin-top: 8px;
    border-radius: 10px;
}
.footer-tip {
    text-align: center;
    margin-top: 18px;
    font-size: 13px;
    color: #6b7280;
}
.link {
    color: var(--brand-primary);
    cursor: pointer;
    font-weight: 500;
}
.link:hover {
    color: var(--brand-primary-dark);
}
:deep(.el-input__wrapper) {
    border-radius: 10px;
}
</style>
