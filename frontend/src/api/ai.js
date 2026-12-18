import request from '@/utils/request'
import { useUserStore } from '@/stores/user'
import {
  withFallback,
  mockRecommend,
  mockChat,
  mockGenerateDescription,
  mockAiSessions,
  mockAiSessionMessages
} from './mock'

/**
 * AI 接口。后端已实现 /api/ai/*（规则解析 + 可选 LLM 润色）。
 * 仍保留 withFallback：后端不可用或未配置 AI_API_KEY 时降级为本地规则推荐，
 * 避免每个问题弹一次系统错误。
 */
export const recommend = (data) =>
  withFallback(
    () => request.post('/ai/recommend', data, { silent: true }),
    () => mockRecommend(data)
  )

export const chat = (data) =>
  withFallback(
    () => request.post('/ai/chat', data, { silent: true }),
    () => mockChat(data)
  )

export const generateDescription = (data) =>
  withFallback(
    () => request.post('/ai/generate-description', data, { silent: true }),
    () => mockGenerateDescription(data)
  )

/** AI 会话列表（最近消息倒序）；演示/降级返回空数组，页面保持欢迎语 */
export const listAiSessions = (limit = 20) =>
  withFallback(
    () => request.get('/ai/sessions', { params: { limit }, silent: true }),
    () => mockAiSessions()
  )

/** 指定会话的最近消息（正序）；演示/降级返回空数组 */
export const getSessionMessages = (sessionId) =>
  withFallback(
    () => request.get(`/ai/sessions/${encodeURIComponent(sessionId)}/messages`, { silent: true }),
    () => mockAiSessionMessages()
  )

/**
 * 流式对话（SSE）：POST /ai/chat/stream。
 * handlers: { onIntent(payload), onDelta(text), onDone(response), onError(message) }
 * onDone 的 payload 与 /ai/chat 的 data 结构一致（含 reply/products/llmAvailable/clarify）。
 * 网络异常、非 2xx、流未正常收尾都会 reject，由调用方回退到非流式 chat()。
 * 401 时与 request.js 行为一致：登出并跳转登录页。
 */
export async function chatStream(data, handlers = {}) {
  const userStore = useUserStore()
  const headers = { 'Content-Type': 'application/json' }
  if (userStore.token) {
    headers.Authorization = `Bearer ${userStore.token}`
  }

  // 客户端总超时 45s（大于后端 emitter 60s 内的正常收尾时长），超时中断以便回退链路尽快触发
  const controller = new AbortController()
  const timeoutId = setTimeout(() => controller.abort(), 45_000)

  try {
    const response = await fetch('/api/ai/chat/stream', {
      method: 'POST',
      headers,
      body: JSON.stringify(data),
      signal: controller.signal
    })

    if (response.status === 401) {
      userStore.logout()
      if (window.location.pathname !== '/login') {
        window.location.href = '/login'
      }
      const error = new Error('登录已过期，请重新登录')
      error.status = 401
      throw error
    }
    if (!response.ok || !response.body) {
      const error = new Error(`AI 流式接口异常：HTTP ${response.status}`)
      error.status = response.status
      throw error
    }

    const reader = response.body.getReader()
    const decoder = new TextDecoder()
    let buffer = ''
    let receivedDone = false

    const handleBlock = (block) => {
      let event = 'message'
      const dataLines = []
      for (const line of block.split('\n')) {
        if (line.startsWith('event:')) {
          event = line.slice(6).trim()
        } else if (line.startsWith('data:')) {
          dataLines.push(line.slice(5).trim())
        }
      }
      if (!dataLines.length) return
      let payload
      try {
        payload = JSON.parse(dataLines.join('\n'))
      } catch {
        return
      }
      if (event === 'delta') {
        handlers.onDelta?.(payload.text || '')
      } else if (event === 'intent') {
        handlers.onIntent?.(payload)
      } else if (event === 'done') {
        receivedDone = true
        handlers.onDone?.(payload)
      } else if (event === 'error') {
        throw new Error(payload?.message || 'AI 服务暂时不可用')
      }
    }

    while (true) {
      const { done, value } = await reader.read()
      if (done) break
      buffer += decoder.decode(value, { stream: true })
      let idx
      while ((idx = buffer.indexOf('\n\n')) >= 0) {
        const block = buffer.slice(0, idx)
        buffer = buffer.slice(idx + 2)
        handleBlock(block)
      }
    }

    if (!receivedDone) {
      throw new Error('AI 流式响应未正常结束')
    }
  } finally {
    clearTimeout(timeoutId)
  }
}
