import request from '@/utils/request'

export function aiSummary(postId) {
    return request({
        url: '/ai/post/summary',
        method: 'get',
        params: { postId }
    })
}

export function aiComment(postId, prompt) {
    return request({
        url: '/ai/post/genComment',
        method: 'get',
        params: { postId, prompt }
    })
}

export function aiChat(data) {
    return request({
        url: '/ai/chat',
        method: 'post',
        data
    })
}

// SSE 真流式对话：后端 /ai/stream 用 POST 推流，EventSource 只支持 GET，
// 所以用 fetch + ReadableStream 手动解析 "data: ..." 分片。
// onChunk(fullText) 每收到一片就回调一次，参数是累计全文，方便直接渲染。
export async function aiChatStream(data, { onChunk, signal } = {}) {
    const token = localStorage.getItem('token')
    const resp = await fetch('/api/ai/stream', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json',
            ...(token ? { Authorization: token } : {})
        },
        body: JSON.stringify(data),
        signal
    })

    if (!resp.ok || !resp.body) {
        throw new Error(`AI 服务响应异常（HTTP ${resp.status}）`)
    }

    const reader = resp.body.getReader()
    const decoder = new TextDecoder('utf-8')
    let buffer = ''
    let fullText = ''
    let finished = false

    while (!finished) {
        const { done, value } = await reader.read()
        if (done) break
        buffer += decoder.decode(value, { stream: true })

        // SSE 事件以空行分隔，逐事件取出所有 data 行并合并成一片
        let sepIndex
        while ((sepIndex = buffer.indexOf('\n\n')) !== -1) {
            const rawEvent = buffer.slice(0, sepIndex)
            buffer = buffer.slice(sepIndex + 2)
            const dataLines = rawEvent
                .split('\n')
                .filter((line) => line.startsWith('data:'))
            if (!dataLines.length) continue
            // 一个事件内多行 data 属于同一分片，用换行还原后只渲染一次，保证连贯
            const chunk = dataLines.map((line) => line.slice(5)).join('\n')
            if (chunk === '[DONE]') {
                finished = true
                break
            }
            fullText += chunk
            onChunk && onChunk(fullText)
        }
    }
    // 收尾：连接关闭时缓冲区可能残留最后一个事件，补齐避免丢字
    if (!finished && buffer.trim()) {
        const dataLines = buffer
            .split('\n')
            .filter((line) => line.startsWith('data:'))
        const chunk = dataLines.map((line) => line.slice(5)).join('\n')
        if (chunk && chunk !== '[DONE]') {
            fullText += chunk
            onChunk && onChunk(fullText)
        }
    }
    return fullText
}