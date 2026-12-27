<template>
    <div class="auth-page" :class="{ 'is-admin': isAdminLogin }">
        <!-- 立体背景：点阵 + 透视网格地面 + 玻璃薄片 -->
        <div class="grid"></div>
        <div class="floor"></div>
        <div class="slab slab-1"></div>
        <div class="slab slab-2"></div>
        <div class="slab slab-3"></div>
        <div class="glow glow-a"></div>
        <div class="glow glow-b"></div>
        <div class="cursor-glow" ref="glowRef"></div>

        <div class="brand">
            <img src="/logo.png" alt="毕业生互助社区" class="brand-logo" />
            <span class="brand-name">{{ isAdminLogin ? 'GradAI 管理控制台' : '毕业生互助社区' }}</span>
        </div>

        <!-- 上岸航线插画 -->
        <div class="art" ref="artRef" aria-hidden="true">
            <svg viewBox="0 0 560 560" fill="none">
                <g class="layer" data-depth="1">
                    <ellipse cx="300" cy="290" rx="236" ry="226" stroke="rgba(120,180,255,0.16)" stroke-width="1.2" />
                    <ellipse cx="300" cy="290" rx="180" ry="176" stroke="rgba(120,180,255,0.12)" stroke-width="1.2" />
                    <ellipse cx="300" cy="290" rx="120" ry="118" stroke="rgba(120,180,255,0.09)" stroke-width="1.2" />
                </g>

                <g class="layer" data-depth="2">
                    <path
                        d="M120 420 C 190 350, 250 300, 330 240 S 430 140, 470 110"
                        stroke="rgba(146,196,255,0.42)"
                        stroke-width="1.6"
                        stroke-dasharray="6 7"
                        stroke-linecap="round"
                    />
                    <circle cx="150" cy="398" r="7" fill="#3b8df5" />
                    <circle cx="150" cy="398" r="15" stroke="rgba(46,134,224,0.45)" stroke-width="1.4" />
                    <rect x="96" y="424" width="82" height="28" rx="14" fill="rgba(226,239,255,0.16)" stroke="rgba(146,196,255,0.35)" />
                    <text x="137" y="443" text-anchor="middle" font-size="12" fill="#dcecff">找工作</text>

                    <circle cx="296" cy="268" r="7" fill="#5aa2ee" />
                    <circle cx="296" cy="268" r="15" stroke="rgba(90,162,238,0.4)" stroke-width="1.4" />
                    <rect x="236" y="322" width="82" height="28" rx="14" fill="rgba(226,239,255,0.16)" stroke="rgba(146,196,255,0.35)" />
                    <text x="277" y="341" text-anchor="middle" font-size="12" fill="#dcecff">考研</text>

                    <circle cx="438" cy="150" r="7" fill="#8fc4ff" />
                    <circle cx="438" cy="150" r="15" stroke="rgba(143,196,255,0.4)" stroke-width="1.4" />
                    <rect x="394" y="88" width="88" height="28" rx="14" fill="rgba(226,239,255,0.16)" stroke="rgba(146,196,255,0.35)" />
                    <text x="438" y="107" text-anchor="middle" font-size="12" fill="#dcecff">考公考编</text>
                </g>

                <g class="layer" data-depth="3">
                    <path d="M330 210 L432 258 L330 306 L228 258 Z" fill="rgba(60,130,230,0.9)" />
                    <path d="M330 210 L432 258 L330 306 Z" fill="rgba(38,100,190,0.95)" />
                    <path d="M298 276 L362 276 L362 316 C 362 330, 298 330, 298 316 Z" fill="rgba(46,134,224,0.75)" />
                    <path d="M330 210 L332 168" stroke="rgba(143,196,255,0.8)" stroke-width="1.4" stroke-linecap="round" />
                    <circle cx="332" cy="164" r="5" fill="#8fc4ff" />
                    <path d="M332 164 L306 176 L306 198" stroke="rgba(143,196,255,0.6)" stroke-width="1.3" stroke-linecap="round" />
                    <circle cx="306" cy="202" r="4" fill="#8fc4ff" opacity="0.9" />
                </g>

                <g class="layer" data-depth="4">
                    <circle cx="196" cy="152" r="2" fill="rgba(180,215,255,0.8)" />
                    <circle cx="248" cy="118" r="1.6" fill="rgba(180,215,255,0.6)" />
                    <circle cx="472" cy="330" r="2" fill="rgba(180,215,255,0.7)" />
                    <circle cx="416" cy="392" r="1.6" fill="rgba(180,215,255,0.55)" />
                    <circle cx="500" cy="230" r="1.4" fill="rgba(180,215,255,0.5)" />
                </g>
            </svg>
        </div>

        <!-- 登录卡 -->
        <div class="auth-card" ref="cardRef">
            <span class="card-tag">{{ isAdminLogin ? '管理后台' : '用户登录' }}</span>
            <h1 class="auth-title">{{ isAdminLogin ? '管理员登录' : '欢迎回来' }}</h1>
            <p class="auth-sub">
                {{ isAdminLogin ? '仅限管理员账号，登录后直接进入管理后台' : '登录你的账号，和同路人一起上岸' }}
            </p>

            <el-form ref="loginRef" :model="form" :rules="rules" label-width="0">
                <div class="field-label">账号<span class="required">*</span></div>
                <el-form-item prop="username">
                    <el-input v-model="form.username" placeholder="请输入账号" size="large">
                        <template #prefix><el-icon><User /></el-icon></template>
                    </el-input>
                </el-form-item>

                <div class="field-label">
                    <span>密码<span class="required">*</span></span>
                    <span class="forgot-link" @click="$router.push('/forgot-password')">忘记密码？</span>
                </div>
                <el-form-item prop="password">
                    <el-input
                        v-model="form.password"
                        type="password"
                        placeholder="请输入密码"
                        size="large"
                        show-password
                        @keyup.enter="handleLogin"
                    >
                        <template #prefix><el-icon><Lock /></el-icon></template>
                    </el-input>
                </el-form-item>

                <el-button type="primary" size="large" class="submit-btn" :loading="loading" @click="handleLogin">
                    立即登录
                </el-button>
            </el-form>

            <p class="footer-tip" v-if="isAdminLogin">
                不是管理员？<span class="link" @click="$router.push('/login')">返回社区登录</span>
            </p>
            <p class="footer-tip" v-else>
                还没有账号？<span class="link" @click="$router.push('/register')">立即注册 →</span>
            </p>
        </div>

        <div class="copyright">© 2026 毕业生互助社区 · GradAI</div>
    </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Lock, User } from '@element-plus/icons-vue'
import { login } from '@/api/user'

const router = useRouter()
const route = useRoute()

const loginRef = ref(null)
const loading = ref(false)
const cardRef = ref(null)
const artRef = ref(null)
const glowRef = ref(null)

// 管理员登录页（/admin/login）与社区登录页复用同一组件，仅文案和跳转不同
const isAdminLogin = computed(() => route.meta.adminLogin === true)

const form = ref({
    username: '',
    password: ''
})

const rules = {
    username: [
        { required: true, message: '请输入账号', trigger: 'blur' },
        { min: 4, max: 16, message: '账号长度 4-16 位', trigger: 'blur' }
    ],
    password: [
        { required: true, message: '请输入密码', trigger: 'blur' },
        { min: 6, max: 20, message: '密码长度 6-20 位', trigger: 'blur' }
    ]
}

const handleLogin = () => {
    loginRef.value.validate(async (valid) => {
        if (!valid) return
        loading.value = true
        try {
            const res = await login(form.value)
            const user = res.data.userInfo
            // 管理员登录页只接受管理员账号
            if (isAdminLogin.value && user.role !== 'ADMIN') {
                ElMessage.error('该账号不是管理员，请使用管理员账号登录')
                return
            }
            localStorage.setItem('token', res.data.token)
            localStorage.setItem('userId', user.id)
            localStorage.setItem('userInfo', JSON.stringify(user))
            ElMessage.success('登录成功')
            if (route.query.redirect) {
                router.push(route.query.redirect)
            } else if (isAdminLogin.value || user.role === 'ADMIN') {
                // 管理员登录后直接进入管理后台，不再先进社区
                router.push('/admin')
            } else {
                router.push('/home')
            }
        } finally {
            loading.value = false
        }
    })
}

// 鼠标视差：背景网格不动，插画按层深、卡片按角度轻微跟随
let rafId = 0
let lastEvent = null
const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches

const applyParallax = () => {
    rafId = 0
    const event = lastEvent
    if (!event || reducedMotion) return

    const cx = event.clientX / window.innerWidth - 0.5
    const cy = event.clientY / window.innerHeight - 0.5

    if (glowRef.value) {
        glowRef.value.style.left = event.clientX + 'px'
        glowRef.value.style.top = event.clientY + 'px'
    }

    if (artRef.value) {
        artRef.value.querySelectorAll('.layer').forEach((layer) => {
            const depth = Number(layer.getAttribute('data-depth')) || 1
            layer.style.transform = `translate(${(-cx * depth * 7).toFixed(1)}px, ${(-cy * depth * 5).toFixed(1)}px)`
        })
    }

    if (cardRef.value) {
        const base = window.innerWidth <= 860 ? 'translate(-50%, -50%)' : 'translateY(-50%)'
        cardRef.value.style.transform = `${base} rotateY(${(cx * 3).toFixed(2)}deg) rotateX(${(-cy * 2).toFixed(2)}deg)`
    }
}

const onMouseMove = (event) => {
    lastEvent = event
    if (!rafId) rafId = requestAnimationFrame(applyParallax)
}

onMounted(() => {
    window.addEventListener('mousemove', onMouseMove, { passive: true })
})

onBeforeUnmount(() => {
    window.removeEventListener('mousemove', onMouseMove)
    if (rafId) cancelAnimationFrame(rafId)
})
</script>

<style scoped>
.auth-page {
    position: relative;
    min-height: 100vh;
    overflow: hidden;
    background: linear-gradient(160deg, #07182f 0%, #0a2a4e 42%, #0f4a86 100%);
}

.grid {
    position: absolute;
    inset: 0;
    background-image: radial-gradient(rgba(140, 190, 255, 0.12) 1px, transparent 1px);
    background-size: 26px 26px;
    mask-image: radial-gradient(circle at 40% 46%, #000 24%, transparent 74%);
    z-index: 0;
}

/* 透视网格地面，制造空间进深 */
.floor {
    position: absolute;
    left: 50%;
    bottom: -20vh;
    width: 240vw;
    height: 95vh;
    transform: translateX(-50%) perspective(720px) rotateX(64deg);
    background-image:
        linear-gradient(rgba(120, 180, 255, 0.16) 1px, transparent 1px),
        linear-gradient(90deg, rgba(120, 180, 255, 0.16) 1px, transparent 1px);
    background-size: 64px 64px;
    mask-image: linear-gradient(to top, rgba(0, 0, 0, 0.85) 0%, rgba(0, 0, 0, 0.45) 42%, transparent 78%);
    z-index: 0;
}

/* 空间里的半透明玻璃薄片，前后错落 */
.slab {
    position: absolute;
    border-radius: 20px;
    background: linear-gradient(135deg, rgba(120, 175, 255, 0.16), rgba(50, 110, 210, 0.05));
    border: 1px solid rgba(150, 200, 255, 0.2);
    box-shadow: 0 26px 56px rgba(4, 16, 34, 0.35), inset 0 1px 0 rgba(200, 225, 255, 0.22);
    z-index: 1;
    will-change: transform;
}

.slab-1 {
    width: 300px;
    height: 196px;
    left: 9%;
    top: 13%;
    transform: perspective(900px) rotateY(20deg) rotateX(9deg);
    animation: drift1 10s ease-in-out infinite;
}

.slab-2 {
    width: 210px;
    height: 146px;
    left: 31%;
    bottom: 11%;
    transform: perspective(900px) rotateY(-18deg) rotateX(11deg);
    animation: drift2 12s ease-in-out infinite;
}

.slab-3 {
    width: 160px;
    height: 112px;
    right: 24%;
    top: 10%;
    transform: perspective(900px) rotateY(-24deg) rotateX(7deg);
    animation: drift1 14s ease-in-out infinite;
    opacity: 0.8;
}

@keyframes drift1 {
    0%, 100% { translate: 0 0; }
    50% { translate: 0 -16px; }
}

@keyframes drift2 {
    0%, 100% { translate: 0 0; }
    50% { translate: 0 14px; }
}

.glow {
    position: absolute;
    border-radius: 50%;
    pointer-events: none;
    z-index: 0;
}

.glow-a {
    width: 620px;
    height: 620px;
    right: -120px;
    top: -160px;
    background: radial-gradient(circle, rgba(56, 132, 255, 0.35), transparent 66%);
}

.glow-b {
    width: 520px;
    height: 520px;
    left: -140px;
    bottom: -180px;
    background: radial-gradient(circle, rgba(28, 99, 189, 0.32), transparent 68%);
}

.cursor-glow {
    position: absolute;
    width: 460px;
    height: 460px;
    border-radius: 50%;
    background: radial-gradient(circle, rgba(110, 170, 255, 0.18), transparent 66%);
    transform: translate(-50%, -50%);
    pointer-events: none;
    z-index: 1;
}

.brand {
    position: absolute;
    top: 36px;
    left: 46px;
    z-index: 4;
    display: flex;
    align-items: center;
    gap: 11px;
}

.brand-logo {
    width: 36px;
    height: 36px;
    object-fit: contain;
    border-radius: 10px;
    box-shadow: 0 8px 20px rgba(10, 40, 90, 0.45);
}

.brand-name {
    font-size: 17px;
    font-weight: 600;
    color: #fff;
    letter-spacing: 0.5px;
    text-shadow: 0 2px 10px rgba(4, 16, 34, 0.5);
}

/* 上岸航线插画 */
.art {
    position: absolute;
    left: 4%;
    top: 50%;
    width: 560px;
    height: 560px;
    transform: translateY(-50%);
    z-index: 2;
}

.art svg {
    width: 100%;
    height: 100%;
}

.layer {
    transition: transform 1.1s cubic-bezier(0.22, 1, 0.36, 1);
}

/* 登录卡 */
.auth-card {
    position: absolute;
    right: 8%;
    top: 50%;
    width: 436px;
    padding: 34px 38px 30px;
    border-radius: 18px;
    background: rgba(255, 255, 255, 0.97);
    box-shadow: 0 40px 90px rgba(3, 14, 30, 0.5), 0 4px 14px rgba(3, 14, 30, 0.2);
    z-index: 3;
    transform: translateY(-50%);
    transition: transform 0.18s ease-out;
}

.card-tag {
    display: inline-block;
    padding: 4px 10px;
    border-radius: 6px;
    background: #eaf1fb;
    color: #2e7ce6;
    font-size: 11px;
    font-weight: 600;
    letter-spacing: 1.6px;
}

.auth-title {
    margin: 14px 0 8px;
    font-size: 30px;
    font-weight: 700;
    color: #0f172a;
    letter-spacing: 0.6px;
}

.auth-sub {
    margin-bottom: 26px;
    font-size: 14px;
    color: #6b7280;
}

.field-label {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 4px;
    margin-bottom: 8px;
    font-size: 13px;
    font-weight: 500;
    color: #374151;
}

.forgot-link {
    margin-left: auto;
    font-size: 12.5px;
    font-weight: 400;
    color: #2e7ce6;
    cursor: pointer;
}

.forgot-link:hover {
    color: #1e63c2;
    text-decoration: underline;
}

.field-label .required {
    color: #e5484d;
}

:deep(.el-form-item) {
    margin-bottom: 16px;
}

:deep(.el-form-item:last-of-type) {
    margin-bottom: 0;
}

:deep(.el-input__wrapper) {
    height: 47px;
    border-radius: 10px;
    background: #fbfcfe;
    box-shadow: 0 0 0 1px #e3e8ef inset;
    padding: 0 14px;
}

:deep(.el-input__wrapper.is-focus),
:deep(.el-input__wrapper:hover) {
    box-shadow: 0 0 0 1px #3b8df5 inset, 0 0 0 3px rgba(46, 134, 224, 0.13);
    background: #fff;
}

:deep(.el-input__inner) {
    font-size: 14px;
    color: #0f172a;
}

:deep(.el-input__prefix) {
    color: #9aa3af;
}

.submit-btn {
    width: 100%;
    height: 48px;
    margin-top: 24px;
    border: none;
    border-radius: 10px;
    background: linear-gradient(135deg, #3b8df5, #1e63c2);
    color: #fff;
    font-size: 15px;
    font-weight: 600;
    letter-spacing: 2px;
    box-shadow: 0 10px 24px rgba(40, 120, 208, 0.34);
}

.submit-btn:hover {
    background: linear-gradient(135deg, #3b8df5, #1e63c2);
    transform: translateY(-1px);
    box-shadow: 0 14px 30px rgba(40, 120, 208, 0.42);
}

.footer-tip {
    margin-top: 22px;
    text-align: center;
    font-size: 13px;
    color: #8a94a6;
}

.link {
    color: #2e7ce6;
    cursor: pointer;
    font-weight: 600;
    margin-left: 4px;
}

.link:hover {
    color: #1e63c2;
}

.copyright {
    position: absolute;
    left: 46px;
    bottom: 30px;
    z-index: 4;
    font-size: 12px;
    letter-spacing: 0.4px;
    color: rgba(255, 255, 255, 0.6);
}

/* 管理端登录：插画更克制，避免和社区页完全一样 */
.is-admin .art {
    opacity: 0.55;
}

@media (max-width: 1180px) {
    .art {
        left: -180px;
        opacity: 0.45;
    }
}

@media (max-width: 860px) {
    .art {
        display: none;
    }
    .slab-2,
    .slab-3 {
        display: none;
    }
    .auth-card {
        left: 50%;
        right: auto;
        transform: translate(-50%, -50%);
        width: calc(100% - 48px);
        max-width: 436px;
    }
    .brand {
        left: 24px;
        top: 20px;
    }
    .copyright {
        left: 24px;
        bottom: 16px;
    }
}
</style>
