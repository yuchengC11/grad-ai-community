<template>
    <div class="auth-page">
        <div class="auth-glow auth-glow-a"></div>
        <div class="auth-glow auth-glow-b"></div>
        <div class="auth-shell">
            <!-- 左侧品牌渐变视觉区 -->
            <aside class="auth-visual">
                <div class="visual-grid"></div>
                <div class="visual-top">
                    <img src="/logo.png" alt="毕业生互助社区" class="brand-logo" />
                    <span class="brand-name">毕业生互助社区</span>
                </div>
                <div class="visual-copy">
                    <span class="visual-tag">GRAD · AI · COMMUNITY</span>
                    <h2>和同路人一起，<br />把下一步走稳</h2>
                    <p>求职、考研、考公的经验都在这里，还有 AI 学长随时答疑。</p>
                    <ul class="visual-points">
                        <li><span class="point-dot">✦</span> 真实经验分享，少走弯路</li>
                        <li><span class="point-dot">✦</span> 分方向互助，找到同路人</li>
                        <li><span class="point-dot">✦</span> AI 智能问答，随时有回应</li>
                    </ul>
                </div>
                <div class="visual-orbit orbit-1"></div>
                <div class="visual-orbit orbit-2"></div>
                <div class="visual-foot">毕业不是终点，是新的起点</div>
            </aside>

            <!-- 右侧表单卡 -->
            <div class="auth-card">
            <div class="card-head">
                <span class="card-tag">JOIN US</span>
                <h1 class="auth-title">注册账号</h1>
                <p class="auth-sub">创建账号，加入毕业生互助社区</p>
            </div>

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
                        placeholder="密码（6-12 位，含大小写字母和数字）"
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
    </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { register } from '@/api/user'
import { passwordValidator } from '@/utils/passwordRule'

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
    password: [passwordValidator],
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
/* ===== 注册页：左侧品牌渐变视觉区 + 右侧表单卡 ===== */
.auth-page {
    position: relative;
    min-height: 100vh;
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 32px 20px;
    overflow: hidden;
    background: radial-gradient(circle at 18% 20%, var(--brand-primary-soft), transparent 55%),
        radial-gradient(circle at 85% 85%, var(--brand-cyan-soft), transparent 50%),
        var(--c-bg-page);
}
.auth-glow {
    position: absolute;
    border-radius: 50%;
    filter: blur(70px);
    pointer-events: none;
    opacity: 0.5;
}
.auth-glow-a {
    width: 420px;
    height: 420px;
    left: -140px;
    top: -120px;
    background: var(--brand-primary);
}
.auth-glow-b {
    width: 360px;
    height: 360px;
    right: -120px;
    bottom: -140px;
    background: var(--brand-cyan);
}
html.dark .auth-glow {
    opacity: 0.22;
}

.auth-shell {
    position: relative;
    z-index: 1;
    width: min(940px, 100%);
    display: grid;
    grid-template-columns: 1fr 1fr;
    border-radius: var(--radius-xl);
    overflow: hidden;
    background: var(--c-bg-panel);
    border: 1px solid var(--c-border);
    box-shadow: var(--shadow-3);
}

/* ---- 左侧视觉区 ---- */
.auth-visual {
    position: relative;
    overflow: hidden;
    padding: 38px 36px 30px;
    display: flex;
    flex-direction: column;
    justify-content: space-between;
    background: var(--brand-primary-grad);
    color: #fff;
}
.visual-grid {
    position: absolute;
    inset: 0;
    background-image: radial-gradient(rgba(255, 255, 255, 0.22) 1px, transparent 1px);
    background-size: 24px 24px;
    mask-image: linear-gradient(to bottom, rgba(0, 0, 0, 0.7), transparent 85%);
    pointer-events: none;
}
.visual-orbit {
    position: absolute;
    border: 1px solid rgba(255, 255, 255, 0.2);
    border-radius: 50%;
    pointer-events: none;
}
.orbit-1 {
    width: 320px;
    height: 320px;
    right: -130px;
    top: 28%;
}
.orbit-2 {
    width: 220px;
    height: 220px;
    right: -80px;
    top: 36%;
    background: rgba(255, 255, 255, 0.05);
}
.visual-top,
.visual-copy,
.visual-foot {
    position: relative;
}
.visual-top {
    display: flex;
    align-items: center;
    gap: 10px;
}
.brand-logo {
    width: 34px;
    height: 34px;
    object-fit: contain;
    border-radius: 10px;
    background: rgba(255, 255, 255, 0.18);
    padding: 3px;
}
.brand-name {
    font-size: 16px;
    font-weight: 600;
    letter-spacing: 0.3px;
}
.visual-tag {
    display: inline-block;
    font-size: 11px;
    letter-spacing: 2px;
    font-weight: 600;
    padding: 4px 10px;
    border-radius: 6px;
    background: rgba(255, 255, 255, 0.18);
    margin-bottom: 18px;
}
.visual-copy h2 {
    font-size: 30px;
    line-height: 1.4;
    font-weight: 700;
    margin-bottom: 12px;
}
.visual-copy p {
    font-size: 13.5px;
    line-height: 1.7;
    color: rgba(255, 255, 255, 0.85);
    max-width: 320px;
}
.visual-points {
    list-style: none;
    margin-top: 26px;
    display: flex;
    flex-direction: column;
    gap: 11px;
}
.visual-points li {
    display: flex;
    align-items: center;
    gap: 10px;
    font-size: 13px;
    color: rgba(255, 255, 255, 0.92);
}
.point-dot {
    width: 20px;
    height: 20px;
    border-radius: 50%;
    background: rgba(255, 255, 255, 0.2);
    display: inline-flex;
    align-items: center;
    justify-content: center;
    font-size: 11px;
    flex-shrink: 0;
}
.visual-foot {
    font-size: 12px;
    color: rgba(255, 255, 255, 0.65);
    letter-spacing: 0.5px;
}

/* ---- 右侧表单卡 ---- */
.auth-card {
    padding: 44px 40px 36px;
    background: var(--c-bg-panel);
}
.card-head {
    margin-bottom: 24px;
}
.card-tag {
    display: inline-block;
    padding: 4px 10px;
    border-radius: 6px;
    background: var(--brand-primary-soft);
    color: var(--brand-primary);
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 1.6px;
    margin-bottom: 14px;
}
.auth-title {
    font-size: 26px;
    font-weight: 700;
    color: var(--c-text-1);
    margin-bottom: 6px;
}
.auth-sub {
    font-size: 13px;
    color: var(--c-text-3);
}
.interest-row {
    display: flex;
    gap: 8px;
    width: 100%;
}
.interest-btn {
    flex: 1;
    border: 1px solid var(--c-border);
    background: var(--c-bg-panel);
    color: var(--c-text-2);
    font-size: 13.5px;
    padding: 9px 0;
    border-radius: var(--radius-s);
    cursor: pointer;
    font-family: inherit;
    transition: all var(--dur) var(--ease);
}
.interest-btn:hover {
    border-color: var(--brand-primary);
    color: var(--brand-primary);
}
.interest-btn.active {
    background: var(--brand-primary-soft);
    border-color: var(--brand-primary);
    color: var(--brand-primary);
    font-weight: 600;
    box-shadow: 0 2px 8px rgba(46, 124, 230, 0.12);
}
.submit-btn {
    width: 100%;
    margin-top: 8px;
    border-radius: var(--radius-s);
    background: var(--brand-primary-grad);
    border: none;
    font-weight: 600;
    letter-spacing: 1px;
    box-shadow: var(--shadow-2);
    transition: transform var(--dur) var(--ease), box-shadow var(--dur) var(--ease);
}
.submit-btn:hover {
    transform: translateY(-2px);
    box-shadow: var(--shadow-3);
}
.footer-tip {
    text-align: center;
    margin-top: 20px;
    font-size: 13px;
    color: var(--c-text-3);
}
.link {
    color: var(--brand-primary);
    cursor: pointer;
    font-weight: 600;
}
.link:hover {
    color: var(--brand-primary-dark);
}
:deep(.el-input__wrapper) {
    border-radius: var(--radius-s);
    background: var(--c-bg-soft);
    box-shadow: 0 0 0 1px var(--c-border) inset;
}
:deep(.el-input__wrapper.is-focus) {
    background: var(--c-bg-panel);
    box-shadow: 0 0 0 1px var(--brand-primary) inset;
}

@media (max-width: 860px) {
    .auth-shell {
        width: min(440px, 100%);
        grid-template-columns: 1fr;
    }
    .auth-visual {
        display: none;
    }
    .auth-card {
        padding: 34px 28px 28px;
    }
}
</style>
