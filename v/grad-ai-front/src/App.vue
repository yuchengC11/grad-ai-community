<template>
    <router-view />
</template>

<script setup>
</script>

<style>
:root {
    /* 品牌色：青蓝主色 + 柔和绿辅助 + AI 紫色点缀 */
    --brand-primary: #2878d0;
    --brand-primary-dark: #1e5fa8;
    --brand-primary-soft: #e8f1fc;
    --brand-green: #246b52;
    --brand-green-soft: #e7f1ec;
    --brand-ai: #7963c8;
    --brand-ai-soft: #f0edfb;
    --brand-bg: #f7f8fa;

    --el-color-primary: #2878d0;
    --el-color-primary-light-3: #5b9be0;
    --el-color-primary-light-5: #8fbaea;
    --el-color-primary-light-7: #c3d9f3;
    --el-color-primary-light-8: #d9e8f8;
    --el-color-primary-light-9: #eef5fd;
    --el-color-primary-dark-2: #1e5fa8;
    --el-border-radius-base: 10px;
}

* {
    margin: 0;
    padding: 0;
    box-sizing: border-box;
}
html, body, #app {
    width: 100%;
    height: 100%;
}
body {
    background: var(--brand-bg);
    color: #1f2937;
    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", "PingFang SC",
        "Hiragino Sans GB", "Microsoft YaHei", sans-serif;
    -webkit-font-smoothing: antialiased;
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
    font-size: 20px;
    font-weight: 700;
    color: #111827;
}
.page-desc {
    margin-top: 4px;
    font-size: 13px;
    color: #6b7280;
}
.panel {
    background: #fff;
    border: 1px solid #eceff3;
    border-radius: 14px;
}

@media (max-width: 640px) {
    .page-container {
        padding: 14px 12px 40px;
    }
}
</style>
