import request from '@/utils/request'
import { withFallback, mockRecommend, mockChat, mockGenerateDescription } from './mock'

/**
 * AI 接口。后端 /api/ai/* 尚未实现（ai 包只有 .gitkeep），
 * 相关请求静默失败并降级为本地规则推荐，避免每个问题弹一次系统错误。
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
