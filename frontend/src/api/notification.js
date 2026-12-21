import request from '@/utils/request'
import { withFallback, withStrict } from './mock'

/**
 * 消息通知接口（学生端/商家端共用）。
 *
 * 红点提示采用 30s 轮询 unread-count，改动最小、无需 WebSocket；
 * 演示模式或接口不可用时降级为本地假数据，标记已读在演示模式下同样落本地。
 */

const STORE_KEY = 'takeout.mockNotifications'

/** 通知类型元信息：铃铛/列表展示用。 */
export const NOTIFICATION_TYPE = {
  NEW_ORDER: { text: '新订单', icon: 'Bell' },
  ORDER_ACCEPTED: { text: '订单接单', icon: 'CircleCheck' },
  ORDER_REJECTED: { text: '订单拒单', icon: 'CircleClose' },
  ORDER_PREPARING: { text: '订单制作', icon: 'Timer' },
  ORDER_COMPLETED: { text: '订单完成', icon: 'CircleCheck' },
  NEW_REVIEW: { text: '新评价', icon: 'Star' },
  REVIEW_REPLIED: { text: '评价回复', icon: 'ChatDotRound' }
}

export function notificationTypeOf(type) {
  return NOTIFICATION_TYPE[type] || { text: '通知', icon: 'Bell' }
}

export const getUnreadCount = () =>
  withFallback(
    () => request.get('/notifications/unread-count'),
    () => mockUnreadCount()
  )

export const getNotifications = (params = {}) =>
  withFallback(
    () => request.get('/notifications', { params }),
    () => mockList(params)
  )

export const markNotificationRead = (id) =>
  withStrict(
    () => request.post(`/notifications/${id}/read`),
    () => mockMarkRead(id)
  )

export const markAllNotificationsRead = () =>
  withStrict(
    () => request.post('/notifications/read-all'),
    () => mockMarkAllRead()
  )

/* ------------------------------ 本地假数据 ------------------------------ */

const clone = (value) => JSON.parse(JSON.stringify(value))

function readList() {
  try {
    const raw = localStorage.getItem(STORE_KEY)
    return raw ? JSON.parse(raw) : []
  } catch (e) {
    return []
  }
}

function writeList(list) {
  try {
    localStorage.setItem(STORE_KEY, JSON.stringify(list))
  } catch (e) {
    // 存储不可用时只影响刷新后保留，不影响本次会话
  }
}

function ensureSeed() {
  if (localStorage.getItem(STORE_KEY) !== null) return
  const now = Date.now()
  writeList([
    {
      id: 3,
      userId: 1,
      type: 'ORDER_ACCEPTED',
      title: '订单已接单',
      content: '订单 A12 已被商家接单，正在为你准备',
      refType: 'order',
      refId: 1,
      isRead: 0,
      createTime: new Date(now - 5 * 60 * 1000).toISOString()
    },
    {
      id: 2,
      userId: 1,
      type: 'REVIEW_REPLIED',
      title: '评价收到商家回复',
      content: '你关于订单的评价收到商家回复：感谢支持，欢迎下次光临',
      refType: 'review',
      refId: 1,
      isRead: 0,
      createTime: new Date(now - 2 * 60 * 60 * 1000).toISOString()
    },
    {
      id: 1,
      userId: 1,
      type: 'ORDER_COMPLETED',
      title: '订单已完成',
      content: '订单 A11 已完成，请确认收货',
      refType: 'order',
      refId: 1,
      isRead: 1,
      createTime: new Date(now - 24 * 60 * 60 * 1000).toISOString()
    }
  ])
}

function mockUnreadCount() {
  ensureSeed()
  return readList().filter((item) => !item.isRead).length
}

function mockList(params = {}) {
  ensureSeed()
  const page = Number(params.page || 1)
  const size = Number(params.size || 10)
  const list = readList().sort(
    (a, b) => new Date(b.createTime) - new Date(a.createTime)
  )
  const start = (page - 1) * size
  return {
    records: clone(list.slice(start, start + size)),
    total: list.length,
    current: page,
    size,
    pages: Math.ceil(list.length / size)
  }
}

function mockMarkRead(id) {
  ensureSeed()
  const list = readList().map((item) =>
    Number(item.id) === Number(id) ? { ...item, isRead: 1 } : item
  )
  writeList(list)
}

function mockMarkAllRead() {
  ensureSeed()
  writeList(readList().map((item) => ({ ...item, isRead: 1 })))
}