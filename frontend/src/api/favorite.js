import request from '@/utils/request'
import {
  withFallback,
  mockListFavorites,
  mockFavoriteIds,
  mockToggleFavorite
} from './mock'

/**
 * 收藏接口：店铺与菜品统一收藏。
 * 用户身份由后端从 JWT 解析，前端不传 userId。
 * - GET  /favorites       收藏列表
 * - GET  /favorites/ids   当前用户已收藏的店铺/菜品 id 集合
 * - POST /favorites/toggle 收藏/取消收藏（切换）
 */
export const getFavorites = () =>
  withFallback(
    () => request.get('/favorites'),
    () => mockListFavorites()
  )

export const getFavoriteIds = () =>
  withFallback(
    () => request.get('/favorites/ids'),
    () => mockFavoriteIds()
  )

export const toggleFavorite = (data) =>
  withFallback(
    () => request.post('/favorites/toggle', data),
    () => mockToggleFavorite(data)
  )