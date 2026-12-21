import request from '@/utils/request'
import { withFallback } from './mock'
import { mockShopDetail } from './mock'

/**
 * 店铺举报接口（学生端）。
 * 提交举报用 withFallback：演示模式写入本地假数据，真实模式请求后端，
 * 后端不可用时降级为本地假数据（与评价等学生写操作保持一致）。
 *
 * 本地假数据统一存 localStorage（REPORT_KEY），管理端的举报审核（admin.js）读取同一份数据，
 * 保证演示模式下「学生提交 → 管理员审核」链路完整。
 */

export const REPORT_KEY = 'takeout.mockReports'

export const REPORT_TYPE_TEXT = {
  FOOD_SAFETY: '食品安全',
  QUALITY: '商品质量',
  HYGIENE: '卫生问题',
  SERVICE: '服务态度',
  OTHER: '其他'
}

export const REPORT_STATUS = {
  PENDING: { text: '待审核', type: 'warning' },
  HANDLED: { text: '举报成立', type: 'danger' },
  DISMISSED: { text: '已驳回', type: 'info' }
}

export const reportTypeOf = (type) => REPORT_TYPE_TEXT[type] || type || '其他'
export const reportStatusOf = (status) => REPORT_STATUS[status] || { text: '待审核', type: 'warning' }

const clone = (value) => JSON.parse(JSON.stringify(value))
const daysAgo = (days) => new Date(Date.now() - days * 24 * 60 * 60 * 1000).toISOString()

/** 读取本地举报列表（不存在时返回空数组，不自动播种） */
export function readReports() {
  try {
    const raw = localStorage.getItem(REPORT_KEY)
    if (raw) {
      const parsed = JSON.parse(raw)
      if (Array.isArray(parsed)) return parsed
    }
  } catch (e) {
    // 数据损坏时返回空数组
  }
  return []
}

export function writeReports(list) {
  try {
    localStorage.setItem(REPORT_KEY, JSON.stringify(list))
  } catch (e) {
    // 存储不可用只影响刷新后保留
  }
}

/** 演示数据：首次进入管理端时播种，保证审核队列有内容可看 */
export function seedReports() {
  const existing = readReports()
  if (existing.length) return existing
  const seeded = [
    {
      id: 1,
      shopId: 2,
      shopName: '二食堂·麻辣香锅',
      shopLogo: '',
      shopAddress: '二食堂 1 楼 105',
      reporterId: 2,
      reporterName: '张三',
      type: 'FOOD_SAFETY',
      reason: '昨天点的香锅里吃到一根头发，希望商家注意后厨卫生。',
      images: [],
      status: 'PENDING',
      handlerId: null,
      handlerName: null,
      handleNote: null,
      handleTime: null,
      createTime: daysAgo(0.3)
    },
    {
      id: 2,
      shopId: 3,
      shopName: '三食堂·轻食沙拉',
      shopLogo: '',
      shopAddress: '三食堂 2 楼 208',
      reporterId: 3,
      reporterName: '李四',
      type: 'QUALITY',
      reason: '沙拉里的鸡胸肉感觉不太新鲜，吃完肚子不舒服。',
      images: [],
      status: 'PENDING',
      handlerId: null,
      handlerName: null,
      handleNote: null,
      handleTime: null,
      createTime: daysAgo(1)
    },
    {
      id: 3,
      shopId: 1,
      shopName: '一食堂·家常菜',
      shopLogo: '',
      shopAddress: '一食堂 2 楼 201',
      reporterId: 9,
      reporterName: '赵六',
      type: 'SERVICE',
      reason: '店员态度很差，点餐时爱答不理。',
      images: [],
      status: 'DISMISSED',
      handlerId: 1,
      handlerName: 'admin',
      handleNote: '已联系商家核实，属误会，暂不处理。',
      handleTime: daysAgo(0.5),
      createTime: daysAgo(2)
    }
  ]
  writeReports(seeded)
  return seeded
}

function mockSubmitReport(shopId, data) {
  const list = readReports()
  let shopName = `店铺 ${shopId}`
  let shopAddress = ''
  try {
    const shop = mockShopDetail(shopId)
    shopName = shop?.shopName || shopName
    shopAddress = shop?.address || ''
  } catch (e) {
    // 店铺信息拿不到时用占位名，不影响演示
  }
  const now = new Date().toISOString()
  const report = {
    id: list.length ? Math.max(...list.map((item) => Number(item.id) || 0)) + 1 : 1,
    shopId: Number(shopId),
    shopName,
    shopLogo: '',
    shopAddress,
    reporterId: null,
    reporterName: '当前学生',
    type: data?.type,
    reason: String(data?.reason || '').trim(),
    images: Array.isArray(data?.images) ? data.images.slice() : [],
    status: 'PENDING',
    handlerId: null,
    handlerName: null,
    handleNote: null,
    handleTime: null,
    createTime: now
  }
  list.push(report)
  writeReports(list)
  return clone(report)
}

export const submitShopReport = (shopId, data) =>
  withFallback(
    () => request.post(`/shops/${shopId}/report`, data),
    () => mockSubmitReport(shopId, data)
  )