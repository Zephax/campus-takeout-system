import request from '@/utils/request'
import {
  withFallback,
  mockCreateOrder,
  mockListOrders,
  mockOrderDetail,
  mockCancelOrder,
  mockPayOrder,
  mockConfirmOrder,
  mockReviewOrder,
  mockMyReviews
} from './mock'

/** 订单状态与后端 OrderStatus 枚举保持一致，直接使用 code 字符串。 */
export const ORDER_STATUS = {
  PENDING_PAYMENT: { text: '待支付', type: 'warning' },
  PENDING_ACCEPT: { text: '待接单', type: 'primary' },
  PREPARING: { text: '制作中', type: 'warning' },
  COMPLETED: { text: '已完成', type: 'success' },
  CANCELLED: { text: '已取消', type: 'info' },
  REJECTED: { text: '商家拒单', type: 'danger' }
}

export const DELIVERY_TYPE_TEXT = {
  DELIVERY: '商家配送',
  PICKUP: '到店自取'
}

export function orderStatusOf(status) {
  return ORDER_STATUS[status] || { text: status || '未知状态', type: 'info' }
}

/** 订单明细只从购物车读取，请求体不传金额（金额一律后端计算）。 */
export const createOrder = (data) =>
  withFallback(
    () => request.post('/orders', data),
    () => mockCreateOrder(data)
  )

export const getOrders = () =>
  withFallback(
    () => request.get('/orders'),
    () => mockListOrders()
  )

export const getOrderDetail = (id) =>
  withFallback(
    () => request.get(`/orders/${id}`),
    () => mockOrderDetail(id)
  )

export const cancelOrder = (id) =>
  withFallback(
    () => request.post(`/orders/${id}/cancel`),
    () => mockCancelOrder(id)
  )

export const payOrder = (id) =>
  withFallback(
    () => request.post(`/orders/${id}/pay`),
    () => mockPayOrder(id)
  )

/** 确认订单完成（仅已完成订单，幂等） */
export const confirmOrder = (id) =>
  withFallback(
    () => request.post(`/orders/${id}/confirm`),
    () => mockConfirmOrder(id)
  )

/** 提交订单评价：{ content, images, items: [{ productId, rating }] }，每单一次 */
export const reviewOrder = (id, data) =>
  withFallback(
    () => request.post(`/orders/${id}/review`, data),
    () => mockReviewOrder(id, data)
  )

/** 我的评价列表（分页，返回 Page<ReviewView>） */
export const getMyReviews = (params = {}) =>
  withFallback(
    () => request.get('/my/reviews', { params }),
    () => mockMyReviews(params)
  )