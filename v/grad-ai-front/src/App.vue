<template>
    <router-view />
</template>

<script setup>
</script>

<style>
/* 设计令牌（含亮/暗主题）定义在 styles/tokens.css，通过 html.dark 切换 */

* {
    margin: 0;
    padding: 0;
    box-sizing: border-box;
}
html, body, #app {
    width: 100%;
    height: 100%;
}
html {
    color-scheme: light;
}
html.dark {
    color-scheme: dark;
}
body {
    background: var(--c-bg-page);
    color: var(--c-text-1);
    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", "PingFang SC",
        "Hiragino Sans GB", "Microsoft YaHei", sans-serif;
    -webkit-font-smoothing: antialiased;
    transition: background var(--dur) var(--ease), color var(--dur) var(--ease);
}

/* 统一页面容器与标题 */
.page-container {
    /* 桌面端约占视口 80%，最窄 1100px、最宽 1600px，小屏不溢出 */
    width: min(max(80vw, 1100px), 1600px, 100%);
    margin: 0 auto;
    padding: 24px 20px 60px;
}
.page-header {
    margin-bottom: 16px;
}
.page-title {
    font-size: var(--text-2xl);
    font-weight: 700;
    color: var(--c-text-1);
}
.page-desc {
    margin-top: 4px;
    font-size: var(--text-sm);
    color: var(--c-text-2);
}
.panel {
    background: var(--c-bg-panel);
    border: 1px solid var(--c-border);
    border-radius: var(--radius-l);
    box-shadow: var(--shadow-1);
    transition: background var(--dur) var(--ease), border-color var(--dur) var(--ease);
}

@media (max-width: 640px) {
    .page-container {
        padding: 14px 12px 40px;
    }
}
</style>
