import { createRouter, createWebHistory } from 'vue-router'
import MainLayout from '@/layout/MainLayout.vue'
import { getUserInfo } from '@/api/user'

const routes = [
    {
        path: '/login',
        name: 'Login',
        component: () => import('@/views/user/Login.vue')
    },
    {
        path: '/register',
        name: 'Register',
        component: () => import('@/views/user/Register.vue')
    },
    {
        path: '/forgot-password',
        name: 'ForgotPassword',
        component: () => import('@/views/user/ForgotPassword.vue')
    },
    {
        // 管理员专用登录页：与社区登录分开，登录后直接进入管理后台
        path: '/admin/login',
        name: 'AdminLogin',
        component: () => import('@/views/user/Login.vue'),
        meta: { adminLogin: true }
    },
    {
        // 管理后台与社区完全分离：独立顶级路由，不渲染社区导航
        path: '/admin',
        name: 'Admin',
        component: () => import('@/views/admin/Index.vue'),
        meta: { requireAuth: true, requireAdmin: true }
    },
    {
        path: '/',
        component: MainLayout,
        redirect: '/home',
        children: [
            { path: 'home', name: 'Home', component: () => import('@/views/home/Index.vue') },
            { path: 'message', name: 'Message', component: () => import('@/views/message/Index.vue') },
            { path: 'favorites', name: 'Favorites', component: () => import('@/views/favorites/Index.vue') },
            { path: 'likes', name: 'Likes', component: () => import('@/views/likes/Index.vue') },
            { path: 'mine', name: 'Mine', component: () => import('@/views/mine/Index.vue') },
            { path: 'post/detail/:id', name: 'PostDetail', component: () => import('@/views/post/Detail.vue'), props: true },
            { path: 'post/add', name: 'PostAdd', component: () => import('@/views/post/Add.vue'), meta: { requireAuth: true } },
            { path: 'post/edit/:id', name: 'PostEdit', component: () => import('@/views/post/Add.vue'), props: true, meta: { requireAuth: true } },
            { path: 'tag/:id', name: 'TagPosts', component: () => import('@/views/tag/Index.vue'), props: true },
            { path: 'ai/chat', name: 'AiChat', component: () => import('@/views/ai/Chat.vue') },
            { path: 'my-posts', name: 'MyPosts', component: () => import('@/views/mine/MyPosts.vue') },
            { path: 'my-reports', name: 'MyReports', component: () => import('@/views/report/Index.vue') },
            { path: 'my-comments', name: 'MyComments', component: () => import('@/views/comment/MyComments.vue') },
            { path: 'search', name: 'Search', component: () => import('@/views/search/Index.vue') },
            { path: 'jobs', name: 'Jobs', component: () => import('@/views/jobs/Index.vue') },
            { path: 'jobs/detail/:id', name: 'JobDetail', component: () => import('@/views/jobs/Detail.vue'), props: true },
            { path: 'user/:id', name: 'UserProfile', component: () => import('@/views/user/Profile.vue'), props: true },
            { path: 'chat', name: 'Chat', component: () => import('@/views/chat/Index.vue') },
            {
                path: ':pathMatch(.*)*',
                name: 'NotFound',
                component: () => import('@/views/NotFound.vue')
            }
        ]
    }
]

const router = createRouter({
    history: createWebHistory(),
    routes
})

router.beforeEach(async (to, from, next) => {
    const token = localStorage.getItem('token')
    if (to.path === '/login' || to.path === '/register' || to.path === '/admin/login') {
        if (!token) {
            next()
            return
        }
        // 已登录时按角色分流：管理员直接进后台，普通用户回社区
        if (to.path === '/admin/login') {
            next('/admin')
            return
        }
        let info = {}
        try {
            info = JSON.parse(localStorage.getItem('userInfo') || '{}')
        } catch {
            info = {}
        }
        next(info.role === 'ADMIN' ? '/admin' : '/home')
        return
    }
    // 管理后台：必须是 ADMIN 角色
    if (to.meta.requireAdmin) {
        if (!token) {
            next({ path: '/login', query: { redirect: to.fullPath } })
            return
        }
        let info = {}
        try {
            info = JSON.parse(localStorage.getItem('userInfo') || '{}')
        } catch {
            info = {}
        }
        // 角色以服务端为准：只信任 localStorage 会在角色变更后把人挡在门外
        try {
            const res = await getUserInfo()
            if (res.data) {
                info = res.data
                localStorage.setItem('userInfo', JSON.stringify(info))
            }
        } catch {
            // 接口异常时退回本地缓存，避免网络抖动误伤
        }
        if (info.role !== 'ADMIN') {
            next('/home')
            return
        }
        next()
        return
    }
    // 需要登录的页面
    const needAuth = ['/mine', '/message', '/favorites', '/likes', '/my-posts', '/my-reports', '/my-comments', '/chat', '/ai/chat', '/post/add', '/post/edit']
    const requiresAuth = to.meta.requireAuth || needAuth.some((prefix) => to.path.startsWith(prefix))
    if (requiresAuth) {
        if (token) {
            next()
        } else {
            next({ path: '/login', query: { redirect: to.fullPath } })
        }
        return
    }
    next()
})

export default router
