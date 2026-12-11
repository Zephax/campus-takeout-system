import request from '@/utils/request'
import {
  withFallback,
  mockListCarts,
  mockAddCartItem,
  mockUpdateCartItem,
  mockDeleteCartItem
} from './mock'

/**
 * 购物车接口。用户身份由后端从 JWT 解析，前端不传 userId。
 * 增删改接口均返回该店铺最新的购物车视图，前端直接整块替换。
 */
export const getCart = () =>
  withFallback(
    () => request.get('/cart'),
    () => mockListCarts()
  )

export const addCartItem = (data) =>
  withFallback(
    () => request.post('/cart/items', data),
    () => mockAddCartItem(data)
  )

export const updateCartItem = (itemId, quantity) =>
  withFallback(
    () => request.put(`/cart/items/${itemId}`, { quantity }),
    () => mockUpdateCartItem(itemId, quantity)
  )

export const deleteCartItem = (itemId) =>
  withFallback(
    () => request.delete(`/cart/items/${itemId}`),
    () => mockDeleteCartItem(itemId)
  )
