<template>
    <div class="reset-page">
        <div class="grid"></div>
        <div class="glow glow-a"></div>
        <div class="glow glow-b"></div>

        <div class="brand">
            <img src="/logo.png" alt="毕业生互助社区" class="brand-logo" />
            <span class="brand-name">毕业生互助社区</span>
        </div>

        <div class="reset-card">
            <span class="card-tag">密码找回</span>
            <h1 class="reset-title">通过学号找回密码</h1>
            <p class="reset-sub">仅已完成学生认证的账号可重置密码</p>

            <el-form ref="formRef" :model="form" :rules="rules" label-width="0">
                <div class="field-label">账号<span class="required">*</span></div>
                <el-form-item prop="username">
                    <el-input v-model="form.username" placeholder="请输入账号" size="large" />
                </el-form-item>

                <div class="field-label">认证学号<span class="required">*</span></div>
                <el-form-item prop="studentNo">
                    <el-input v-model="form.studentNo" placeholder="请输入认证时提交的学号" size="large" maxlength="12" />
                </el-form-item>

                <div class="field-label">新密码<span class="required">*</span></div>
                <el-form-item prop="newPassword">
                    <el-input v-model="form.newPassword" type="password" show-password placeholder="6-20 位" size="large" />
                </el-form-item>

                <div class="field-label">确认新密码<span class="required">*</span></div>
                <el-form-item prop="confirmPassword">
                    <el-input
                        v-model="form.confirmPassword"
                        type="password"
                        show-password
                        placeholder="再次输入新密码"
                        size="large"
                        @keyup.enter="submit"
                    />
                </el-form-item>

                <el-button type="primary" size="large" class="submit-btn" :loading="loading" @click="submit">
                    重置密码
                </el-button>
            </el-form>

            <p class="footer-tip">
                <span class="link" @click="$router.push('/login')">返回登录</span>
            </p>
        </div>

        <div class="copyright">© 2026 毕业生互助社区 · GradAI</div>
    </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { resetPassword } from '@/api/user'

const router = useRouter()
const formRef = ref(null)
const loading = ref(false)

const form = ref({
    username: '',
    studentNo: '',
    newPassword: '',
    confirmPassword: ''
})

const validateConfirm = (rule, value, callback) => {
    if (!value) {
        callback(new Error('请再次输入新密码'))
    } else if (value !== form.value.newPassword) {
        callback(new Error('两次输入的新密码不一致'))
    } else {
        callback()
    }
}

const rules = {
    username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
    studentNo: [
        { required: true, message: '请输入认证学号', trigger: 'blur' },
        { pattern: /^\d{8,12}$/, message: '学号需为 8-12 位数字', trigger: 'blur' }
    ],
    newPassword: [
        { required: true, message: '请输入新密码', trigger: 'blur' },
        { min: 6, max: 20, message: '新密码长度需为 6-20 位', trigger: 'blur' }
    ],
    confirmPassword: [{ required: true, validator: validateConfirm, trigger: 'blur' }]
}

const submit = () => {
    formRef.value.validate(async (valid) => {
        if (!valid) return
        loading.value = true
        try {
            const res = await resetPassword({
                username: form.value.username.trim(),
                studentNo: form.value.studentNo.trim(),
                newPassword: form.value.newPassword
            })
            ElMessage.success(res.msg || '密码重置成功')
            router.push('/login')
        } finally {
            loading.value = false
        }
    })
}
</script>

<style scoped>
.reset-page {
    position: relative;
    min-height: 100vh;
    overflow: hidden;
    display: flex;
    align-items: center;
    justify-content: center;
    background: linear-gradient(160deg, #07182f 0%, #0a2a4e 42%, #0f4a86 100%);
}

.grid {
    position: absolute;
    inset: 0;
    background-image: radial-gradient(rgba(140, 190, 255, 0.12) 1px, transparent 1px);
    background-size: 26px 26px;
    mask-image: radial-gradient(circle at 50% 50%, #000 26%, transparent 74%);
}

.glow {
    position: absolute;
    border-radius: 50%;
    pointer-events: none;
}

.glow-a {
    width: 560px;
    height: 560px;
    right: -140px;
    top: -160px;
    background: radial-gradient(circle, rgba(56, 132, 255, 0.32), transparent 66%);
}

.glow-b {
    width: 460px;
    height: 460px;
    left: -160px;
    bottom: -160px;
    background: radial-gradient(circle, rgba(28, 99, 189, 0.3), transparent 68%);
}

.brand {
    position: absolute;
    top: 36px;
    left: 46px;
    display: flex;
    align-items: center;
    gap: 11px;
}

.brand-logo {
    width: 36px;
    height: 36px;
    object-fit: contain;
    border-radius: 10px;
}

.brand-name {
    font-size: 17px;
    font-weight: 600;
    color: #fff;
    letter-spacing: 0.5px;
}

.reset-card {
    position: relative;
    width: 436px;
    padding: 34px 38px 30px;
    border-radius: 18px;
    background: rgba(255, 255, 255, 0.97);
    box-shadow: 0 40px 90px rgba(3, 14, 30, 0.5), 0 4px 14px rgba(3, 14, 30, 0.2);
}

.card-tag {
    display: inline-block;
    padding: 4px 10px;
    border-radius: 6px;
    background: #eaf1fb;
    color: #2878d0;
    font-size: 11px;
    font-weight: 600;
    letter-spacing: 1.6px;
}

.reset-title {
    margin: 14px 0 8px;
    font-size: 26px;
    font-weight: 700;
    color: #0f172a;
}

.reset-sub {
    margin-bottom: 24px;
    font-size: 13px;
    color: #6b7280;
}

.field-label {
    display: flex;
    align-items: center;
    gap: 4px;
    margin-bottom: 8px;
    font-size: 13px;
    font-weight: 500;
    color: #374151;
}

.field-label .required {
    color: #e5484d;
}

:deep(.el-form-item) {
    margin-bottom: 14px;
}

:deep(.el-input__wrapper) {
    height: 45px;
    border-radius: 10px;
    background: #fbfcfe;
    box-shadow: 0 0 0 1px #e3e8ef inset;
    padding: 0 14px;
}

:deep(.el-input__wrapper.is-focus) {
    box-shadow: 0 0 0 1px #2e86e0 inset, 0 0 0 3px rgba(46, 134, 224, 0.13);
    background: #fff;
}

.submit-btn {
    width: 100%;
    height: 48px;
    margin-top: 12px;
    border: none;
    border-radius: 10px;
    background: linear-gradient(135deg, #2e86e0, #1c63bd);
    font-weight: 600;
    letter-spacing: 2px;
    box-shadow: 0 10px 24px rgba(40, 120, 208, 0.34);
}

.footer-tip {
    margin-top: 18px;
    text-align: center;
    font-size: 13px;
    color: #8a94a6;
}

.link {
    color: #2878d0;
    cursor: pointer;
    font-weight: 600;
}

.copyright {
    position: absolute;
    left: 46px;
    bottom: 30px;
    font-size: 12px;
    color: rgba(255, 255, 255, 0.6);
}

@media (max-width: 640px) {
    .brand {
        left: 24px;
        top: 20px;
    }
    .reset-card {
        width: calc(100% - 48px);
        padding: 26px 22px 24px;
    }
    .copyright {
        left: 24px;
        bottom: 16px;
    }
}
</style>
