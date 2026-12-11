import request from '@/utils/request'
import { withFallback, mockRecommend, mockChat, mockGenerateDescription } from './mock'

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
