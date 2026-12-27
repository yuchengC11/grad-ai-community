<template>
    <div class="page-container">
        <div class="panel notfound">
            <p class="code">404</p>
            <h1 class="title">页面走丢了</h1>
            <p class="desc">你访问的页面不存在，或者已经被删除。</p>
            <div class="actions">
                <button class="primary-btn" @click="$router.push('/home')">回到首页</button>
                <button class="ghost-btn" @click="$router.back()">返回上一页</button>
            </div>
        </div>
    </div>
</template>

<script setup>
</script>

<style scoped>
.notfound {
    padding: 64px 24px;
    text-align: center;
}
.code {
    font-size: 56px;
    font-weight: 800;
    color: var(--brand-primary);
    line-height: 1;
    letter-spacing: 2px;
}
.title {
    margin-top: 14px;
    font-size: 20px;
    font-weight: 700;
    color: var(--c-text-1);
}
.desc {
    margin-top: 8px;
    font-size: 13.5px;
    color: var(--c-text-2);
}
.actions {
    margin-top: 24px;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 10px;
}
.primary-btn {
    border: none;
    background: var(--brand-primary);
    color: #fff;
    font-size: 13.5px;
    font-family: inherit;
    padding: 9px 20px;
    border-radius: 8px;
    cursor: pointer;
    transition: background 0.2s;
}
.primary-btn:hover {
    background: var(--brand-primary-dark);
}
.ghost-btn {
    border: 1px solid var(--c-border);
    background: var(--c-bg-panel);
    color: var(--c-text-2);
    font-size: 13.5px;
    font-family: inherit;
    padding: 9px 20px;
    border-radius: 8px;
    cursor: pointer;
    transition: all 0.2s;
}
.ghost-btn:hover {
    border-color: var(--brand-primary);
    color: var(--brand-primary);
}
</style>
