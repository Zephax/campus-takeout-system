import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import { withStrict } from './mock'
import { readReports, writeReports, seedReports } from './report'

/**
 * 管理员端接口封装（用户管理 / 商家管理）。
 *
 * 后端暂未提供 /api/admin/** 接口，这里全部走 withFallback：
 * 演示模式或接口不可用时返回本地假数据，假数据存 localStorage，刷新后启停用/审核结果仍在。
 *
 * 约定：账号、密码等敏感字段不落前端假数据；启停用与审核只传目标状态值，
 * 由后端校验操作权限与状态流转合法性（如已通过的商家不再重复审核）。
 */

const STORE_KEY = 'takeout.adminMock'

export const USER_ROLE_TEXT = {
  STUDENT: '学生',
  MERCHANT: '商家',
  ADMIN: '管理员'
}

export const USER_STATUS = {
  1: { text: '启用', type: 'success' },
  0: { text: '停用', type: 'info' }
}

export const AUDIT_STATUS = {
  PENDING: { text: '待审核', type: 'warning' },
  APPROVED: { text: '已通过', type: 'success' },
  REJECTED: { text: '已驳回', type: 'danger' }
}

export const BUSINESS_STATUS = {
  OPEN: { text: '营业中', type: 'success' },
  CLOSED: { text: '已打烊', type: 'info' }
}

export const ADMIN_CONTROL_STATUS = {
  NORMAL: { text: '正常', type: 'success' },
  FORCE_CLOSED: { text: '强制关闭', type: 'danger' }
}

export const userStatusOf = (status) => USER_STATUS[Number(status)] || { text: '未知', type: 'info' }
export const auditStatusOf = (status) => AUDIT_STATUS[status] || { text: '待审核', type: 'warning' }
export const businessStatusOf = (status) => BUSINESS_STATUS[status] || { text: '已打烊', type: 'info' }
export const adminControlStatusOf = (status) =>
  ADMIN_CONTROL_STATUS[status] || { text: status || '正常', type: 'success' }

/* ------------------------------ 本地假数据 ------------------------------ */

const clone = (value) => JSON.parse(JSON.stringify(value))

const daysAgo = (days) => new Date(Date.now() - days * 24 * 60 * 60 * 1000).toISOString()

const seedUsers = () => [
  { id: 1, username: 'admin', nickname: '平台管理员', phone: '139****0001', role: 'ADMIN', status: 1, createTime: daysAgo(120) },
  { id: 2, username: 'zhangsan', nickname: '张三', phone: '138****2043', role: 'STUDENT', status: 1, createTime: daysAgo(66) },
  { id: 3, username: 'lisi', nickname: '李四', phone: '137****8891', role: 'STUDENT', status: 1, createTime: daysAgo(52) },
  { id: 4, username: 'wangwu', nickname: '王五', phone: '159****3320', role: 'STUDENT', status: 0, createTime: daysAgo(41) },
  { id: 5, username: 'canteen1', nickname: '一食堂管理员', phone: '135****7712', role: 'MERCHANT', status: 1, createTime: daysAgo(95) },
  { id: 6, username: 'canteen2', nickname: '二食堂管理员', phone: '188****4516', role: 'MERCHANT', status: 1, createTime: daysAgo(88) },
  { id: 7, username: 'lightfood', nickname: '轻食店主', phone: '133****6628', role: 'MERCHANT', status: 1, createTime: daysAgo(20) },
  { id: 8, username: 'noodle', nickname: '牛肉面店主', phone: '186****9034', role: 'MERCHANT', status: 0, createTime: daysAgo(12) },
  { id: 9, username: 'zhaoliu', nickname: '赵六', phone: '152****7781', role: 'STUDENT', status: 1, createTime: daysAgo(7) }
]

const seedMerchants = () => [
  { id: 1, userId: 5, username: 'canteen1', merchantName: '一食堂家常菜档口', contactPhone: '135****7712', auditStatus: 'APPROVED', shopId: 1, shopName: '一食堂·家常菜', businessStatus: 'OPEN', adminControlStatus: 'NORMAL', adminControlReason: null, createTime: daysAgo(95) },
  { id: 2, userId: 6, username: 'canteen2', merchantName: '二食堂香锅档口', contactPhone: '188****4516', auditStatus: 'APPROVED', shopId: 2, shopName: '二食堂·麻辣香锅', businessStatus: 'OPEN', adminControlStatus: 'NORMAL', adminControlReason: null, createTime: daysAgo(88) },
  { id: 3, userId: 7, username: 'lightfood', merchantName: '三食堂轻食工坊', contactPhone: '133****6628', auditStatus: 'PENDING', shopId: 3, shopName: '三食堂·轻食沙拉', businessStatus: 'CLOSED', adminControlStatus: 'NORMAL', adminControlReason: null, createTime: daysAgo(3) },
  { id: 4, userId: 8, username: 'noodle', merchantName: '北门兰州牛肉面', contactPhone: '186****9034', auditStatus: 'REJECTED', rejectReason: '证照信息不完整，请补充后重新提交', shopId: 4, shopName: '北门·兰州牛肉面', businessStatus: 'CLOSED', adminControlStatus: 'NORMAL', adminControlReason: null, createTime: daysAgo(9) },
  { id: 5, userId: null, username: '-', merchantName: '南门炸鸡小铺', contactPhone: '150****4419', auditStatus: 'PENDING', shopId: null, shopName: '（待开店）', businessStatus: 'CLOSED', adminControlStatus: 'NORMAL', adminControlReason: null, createTime: daysAgo(1) }
]

const seedShopChangeRequests = () => [
  {
    id: 1,
    merchantId: 1,
    shopId: 1,
    auditStatus: 'PENDING',
    rejectReason: null,
    auditorId: null,
    auditorName: null,
    auditTime: null,
    createTime: daysAgo(0.2),
    oldData: {
      shopName: '一食堂·家常菜',
      description: '校园家常小炒，量大实惠，米饭免费加',
      logo: '',
      address: '一食堂 2 楼 201',
      deliveryFee: 3.0,
      deliveryEnabled: true,
      pickupEnabled: true
    },
    newData: {
      shopName: '一食堂·家常菜',
      description: '校园家常小炒，量大实惠，米饭免费加，新增夜宵档',
      logo: '',
      address: '一食堂 2 楼 201',
      deliveryFee: 4.0,
      deliveryEnabled: true,
      pickupEnabled: true
    }
  },
  {
    id: 2,
    merchantId: 2,
    shopId: 2,
    auditStatus: 'APPROVED',
    rejectReason: null,
    auditorId: 1,
    auditorName: 'admin',
    auditTime: daysAgo(4),
    createTime: daysAgo(4.2),
    oldData: {
      shopName: '二食堂·麻辣香锅',
      description: '自选香锅，辣度可调，配米饭更香',
      logo: '',
      address: '二食堂 1 楼 105',
      deliveryFee: 4.0,
      deliveryEnabled: true,
      pickupEnabled: false
    },
    newData: {
      shopName: '二食堂·麻辣香锅',
      description: '自选香锅，辣度可调，配米饭更香，支持自取',
      logo: '',
      address: '二食堂 1 楼 105',
      deliveryFee: 4.0,
      deliveryEnabled: true,
      pickupEnabled: true
    }
  }
]

function normalizeAdminStore(parsed) {
  const merchants = parsed.merchants.map((item) => ({
    adminControlStatus: 'NORMAL',
    adminControlReason: null,
    ...item
  }))
  const changeRequests = Array.isArray(parsed.changeRequests)
    ? parsed.changeRequests
    : seedShopChangeRequests()
  return { ...parsed, merchants, changeRequests }
}

function readStore() {
  try {
    const raw = localStorage.getItem(STORE_KEY)
    if (raw) {
      const parsed = JSON.parse(raw)
      if (parsed && Array.isArray(parsed.users) && Array.isArray(parsed.merchants)) {
        return normalizeAdminStore(parsed)
      }
    }
  } catch (e) {
    // 数据损坏或存储不可用时重新播种
  }
  const seeded = normalizeAdminStore({ users: seedUsers(), merchants: seedMerchants() })
  writeStore(seeded)
  return seeded
}

function writeStore(store) {
  try {
    localStorage.setItem(STORE_KEY, JSON.stringify(store))
  } catch (e) {
    // 存储不可用只影响刷新后保留，不影响本次会话
  }
}

function fail(message) {
  ElMessage.error(message)
  const error = new Error(message)
  error.isBusiness = true
  error.code = 400
  return error
}

function paginate(list, params = {}) {
  const page = Math.max(1, Number(params.page) || 1)
  const size = Math.max(1, Number(params.size) || 10)
  const start = (page - 1) * size
  return {
    records: clone(list.slice(start, start + size)),
    total: list.length,
    current: page,
    size,
    pages: Math.ceil(list.length / size)
  }
}

/* -------------------------------- 用户管理 -------------------------------- */

function mockUserPage(params = {}) {
  const keyword = String(params.keyword || '').trim()
  const role = String(params.role || '').trim()
  const hasStatus = params.status === 0 || params.status === 1 || params.status === '0' || params.status === '1'
  const status = hasStatus ? Number(params.status) : null

  let list = readStore().users.slice()
  if (keyword) {
    list = list.filter((user) =>
      `${user.username}${user.nickname || ''}${user.phone || ''}`.includes(keyword)
    )
  }
  if (role) list = list.filter((user) => user.role === role)
  if (status !== null) list = list.filter((user) => Number(user.status) === status)
  list = list.slice().sort((a, b) => b.id - a.id)
  return paginate(list, params)
}

function mockUpdateUserStatus(id, status) {
  const store = readStore()
  const user = store.users.find((item) => item.id === Number(id))
  if (!user) throw fail('用户不存在')
  if (user.role === 'ADMIN') throw fail('管理员账号不允许停用')
  user.status = Number(status) === 1 ? 1 : 0
  writeStore(store)
  return clone(user)
}

/* -------------------------------- 商家管理 -------------------------------- */

function mockMerchantPage(params = {}) {
  const keyword = String(params.keyword || '').trim()
  const auditStatus = String(params.auditStatus || '').trim()

  let list = readStore().merchants.slice()
  if (keyword) {
    list = list.filter((merchant) =>
      `${merchant.merchantName}${merchant.shopName || ''}${merchant.contactPhone || ''}`.includes(keyword)
    )
  }
  if (auditStatus) list = list.filter((merchant) => merchant.auditStatus === auditStatus)
  list = list.slice().sort((a, b) => b.id - a.id)
  return paginate(list, params)
}

function mockAuditMerchant(id, auditStatus, rejectReason) {
  const store = readStore()
  const merchant = store.merchants.find((item) => item.id === Number(id))
  if (!merchant) throw fail('商家不存在')
  if (!['APPROVED', 'REJECTED'].includes(auditStatus)) throw fail('审核结果不合法')
  if (merchant.auditStatus === auditStatus) throw fail('商家已处于该审核状态')
  if (auditStatus === 'REJECTED') {
    const reason = String(rejectReason || '').trim()
    if (!reason) throw fail('驳回时必须填写驳回原因')
    merchant.rejectReason = reason
    // 审核驳回时同步关店，避免驳回商家继续接单
    merchant.businessStatus = 'CLOSED'
  } else {
    merchant.rejectReason = null
  }
  merchant.auditStatus = auditStatus
  writeStore(store)
  return clone(merchant)
}

function mockUpdateShopStatus(id, businessStatus) {
  const store = readStore()
  const merchant = store.merchants.find((item) => item.id === Number(id))
  if (!merchant) throw fail('商家不存在')
  if (merchant.auditStatus !== 'APPROVED') throw fail('商家未通过审核，无法修改营业状态')
  if (!merchant.shopId) throw fail('该商家尚未创建店铺')
  const next = businessStatus === 'OPEN' ? 'OPEN' : 'CLOSED'
  if (next === 'OPEN' && merchant.adminControlStatus === 'FORCE_CLOSED') {
    throw fail('店铺已被强制关闭，请先解除强制关闭再开店')
  }
  merchant.businessStatus = next
  writeStore(store)
  return clone(merchant)
}

function diffSnapshot(oldSnap, newSnap) {
  const before = oldSnap || {}
  const after = newSnap || {}
  const text = (v) => (v == null ? '' : String(v))
  const logoText = (v) => (String(v || '').trim() ? '已上传 Logo' : '未设置')
  const feeText = (v) => `¥${Number(v || 0).toFixed(2)}`
  const boolText = (v) => (v ? '支持' : '不支持')
  const fields = []
  const add = (field, label, oldText, newText) => {
    if (oldText !== newText) fields.push({ field, label, oldText, newText })
  }
  add('shopName', '店铺名称', text(before.shopName), text(after.shopName))
  add('description', '店铺简介', text(before.description), text(after.description))
  add('logo', '店铺 Logo', logoText(before.logo), logoText(after.logo))
  add('address', '店铺地址', text(before.address), text(after.address))
  add('deliveryFee', '配送费', feeText(before.deliveryFee), feeText(after.deliveryFee))
  add('deliveryEnabled', '商家配送', boolText(before.deliveryEnabled), boolText(after.deliveryEnabled))
  add('pickupEnabled', '到店自取', boolText(before.pickupEnabled), boolText(after.pickupEnabled))
  return fields
}

function mockControlShop(id, action, reason) {
  const store = readStore()
  const merchant = store.merchants.find((item) => item.id === Number(id))
  if (!merchant) throw fail('商家不存在')
  if (merchant.auditStatus !== 'APPROVED') throw fail('商家未通过审核，无法控制营业状态')
  if (!merchant.shopId) throw fail('该商家尚未创建店铺')
  if (action === 'FORCE_CLOSE') {
    const text = String(reason || '').trim()
    if (!text) throw fail('强制关闭时必须填写原因')
    if (merchant.adminControlStatus === 'FORCE_CLOSED') throw fail('店铺已处于强制关闭状态')
    merchant.adminControlStatus = 'FORCE_CLOSED'
    merchant.adminControlReason = text
    merchant.businessStatus = 'CLOSED'
  } else if (action === 'RELEASE') {
    if (merchant.adminControlStatus !== 'FORCE_CLOSED') throw fail('店铺当前未被强制关闭')
    merchant.adminControlStatus = 'NORMAL'
    merchant.adminControlReason = null
    // 解除强制关闭不自动开店，保持打烊由商家自行决定
    merchant.businessStatus = 'CLOSED'
  } else {
    throw fail('管控操作不合法')
  }
  writeStore(store)
  return clone(merchant)
}

function mockShopChangePage(params = {}) {
  const store = readStore()
  const keyword = String(params.keyword || '').trim()
  const auditStatus = String(params.auditStatus || '').trim()
  let list = store.changeRequests.slice()
  const withNames = (req) => {
    const merchant = store.merchants.find((item) => item.id === Number(req.merchantId))
    const shopName = req.newData?.shopName || merchant?.shopName || ''
    return {
      id: req.id,
      merchantId: req.merchantId,
      merchantName: merchant?.merchantName || '',
      contactPhone: merchant?.contactPhone || '',
      shopId: req.shopId,
      shopName,
      auditStatus: req.auditStatus,
      rejectReason: req.rejectReason,
      changedFields: diffSnapshot(req.oldData, req.newData),
      createTime: req.createTime,
      auditTime: req.auditTime
    }
  }
  let views = list.map(withNames)
  if (keyword) {
    views = views.filter((item) => `${item.merchantName}${item.shopName}${item.contactPhone}`.includes(keyword))
  }
  if (auditStatus) views = views.filter((item) => item.auditStatus === auditStatus)
  views = views.sort((a, b) => b.id - a.id)
  return paginate(views, params)
}

function mockShopChangeDetail(id) {
  const store = readStore()
  const req = store.changeRequests.find((item) => item.id === Number(id))
  if (!req) throw fail('修改申请不存在')
  const merchant = store.merchants.find((item) => item.id === Number(req.merchantId))
  return clone({
    id: req.id,
    merchantId: req.merchantId,
    merchantName: merchant?.merchantName || '',
    contactPhone: merchant?.contactPhone || '',
    shopId: req.shopId,
    shopName: req.newData?.shopName || merchant?.shopName || '',
    businessStatus: merchant?.businessStatus ?? null,
    adminControlStatus: merchant?.adminControlStatus ?? null,
    adminControlReason: merchant?.adminControlReason ?? null,
    auditStatus: req.auditStatus,
    rejectReason: req.rejectReason,
    auditorId: req.auditorId,
    auditorName: req.auditorName,
    auditTime: req.auditTime,
    createTime: req.createTime,
    oldData: req.oldData,
    newData: req.newData,
    changedFields: diffSnapshot(req.oldData, req.newData)
  })
}

function mockAuditShopChange(id, auditStatus, rejectReason) {
  const store = readStore()
  const req = store.changeRequests.find((item) => item.id === Number(id))
  if (!req) throw fail('修改申请不存在')
  if (!['APPROVED', 'REJECTED'].includes(auditStatus)) throw fail('审核结果不合法')
  if (req.auditStatus !== 'PENDING') throw fail('该申请已审核，请勿重复操作')
  const reason = String(rejectReason || '').trim()
  if (auditStatus === 'REJECTED' && !reason) throw fail('驳回时必须填写驳回原因')
  req.auditStatus = auditStatus
  req.rejectReason = auditStatus === 'REJECTED' ? reason : null
  req.auditorId = 1
  req.auditorName = 'admin'
  req.auditTime = new Date().toISOString()
  if (auditStatus === 'APPROVED' && req.newData) {
    const merchant = store.merchants.find((item) => item.id === Number(req.merchantId))
    if (merchant) merchant.shopName = req.newData.shopName
  }
  writeStore(store)
  return mockShopChangeDetail(id)
}

/* -------------------------------- 店铺举报审核 -------------------------------- */

function mockReportPage(params = {}) {
  seedReports()
  const keyword = String(params.keyword || '').trim()
  const status = String(params.status || '').trim()
  let list = readReports().slice()
  if (keyword) {
    list = list.filter((item) => `${item.shopName || ''}${item.reporterName || ''}`.includes(keyword))
  }
  if (status) list = list.filter((item) => item.status === status)
  list = list.slice().sort((a, b) => Number(b.id) - Number(a.id))
  return paginate(list, params)
}

function mockAuditReport(id, action, note, forceCloseShop) {
  seedReports()
  const list = readReports()
  const report = list.find((item) => Number(item.id) === Number(id))
  if (!report) throw fail('举报不存在')
  if (!['HANDLED', 'DISMISSED'].includes(action)) throw fail('处理结果不合法')
  if (report.status !== 'PENDING') throw fail('该举报已处理，请勿重复操作')
  const handleNote = String(note || '').trim()
  if (action === 'DISMISSED' && !handleNote) throw fail('驳回举报时必须填写驳回原因')

  report.status = action
  report.handlerId = 1
  report.handlerName = 'admin'
  report.handleNote = handleNote
  report.handleTime = new Date().toISOString()

  if (action === 'HANDLED' && forceCloseShop) {
    const store = readStore()
    const merchant = store.merchants.find((item) => Number(item.shopId) === Number(report.shopId))
    if (merchant) {
      merchant.adminControlStatus = 'FORCE_CLOSED'
      merchant.adminControlReason = `举报成立强制关闭：${report.reason}`
      merchant.businessStatus = 'CLOSED'
      writeStore(store)
    }
  }
  writeReports(list)
  return clone(report)
}

/* ------------------------------ 待审核任务汇总 ------------------------------ */

function mockPendingSummary() {
  const store = readStore()
  const merchantPending = store.merchants.filter((item) => item.auditStatus === 'PENDING').length
  const shopChangePending = store.changeRequests.filter((item) => item.auditStatus === 'PENDING').length
  const reportPending = seedReports().filter((item) => item.status === 'PENDING').length
  return {
    merchantPending,
    shopChangePending,
    reportPending,
    total: merchantPending + shopChangePending + reportPending
  }
}

/* -------------------------------- 对外接口 -------------------------------- */

export const getAdminPendingSummary = () =>
  withStrict(
    () => request.get('/admin/pending-summary', { silent: true }),
    () => mockPendingSummary()
  )

export const getAdminUsers = (params) =>
  withStrict(
    () => request.get('/admin/users', { params }),
    () => mockUserPage(params)
  )

export const updateAdminUserStatus = (id, status) =>
  withStrict(
    () => request.put(`/admin/users/${id}/status`, { status }),
    () => mockUpdateUserStatus(id, status)
  )

export const getAdminMerchants = (params) =>
  withStrict(
    () => request.get('/admin/merchants', { params }),
    () => mockMerchantPage(params)
  )

export const auditAdminMerchant = (id, auditStatus, rejectReason) =>
  withStrict(
    () => request.put(`/admin/merchants/${id}/audit`, { auditStatus, rejectReason }),
    () => mockAuditMerchant(id, auditStatus, rejectReason)
  )

export const updateAdminMerchantShopStatus = (id, businessStatus) =>
  withStrict(
    () => request.put(`/admin/merchants/${id}/shop-status`, { businessStatus }),
    () => mockUpdateShopStatus(id, businessStatus)
  )

export const controlAdminMerchantShop = (id, action, reason) =>
  withStrict(
    () => request.put(`/admin/merchants/${id}/shop-control`, { action, reason }),
    () => mockControlShop(id, action, reason)
  )

export const getAdminShopChangeRequests = (params) =>
  withStrict(
    () => request.get('/admin/shop-change-requests', { params }),
    () => mockShopChangePage(params)
  )

export const getAdminShopChangeDetail = (id) =>
  withStrict(
    () => request.get(`/admin/shop-change-requests/${id}`),
    () => mockShopChangeDetail(id)
  )

export const auditAdminShopChange = (id, auditStatus, rejectReason) =>
  withStrict(
    () => request.put(`/admin/shop-change-requests/${id}/audit`, { auditStatus, rejectReason }),
    () => mockAuditShopChange(id, auditStatus, rejectReason)
  )

export const getAdminReports = (params) =>
  withStrict(
    () => request.get('/admin/reports', { params }),
    () => mockReportPage(params)
  )

export const auditAdminReport = (id, action, note, forceCloseShop) =>
  withStrict(
    () => request.put(`/admin/reports/${id}/audit`, { action, note, forceCloseShop }),
    () => mockAuditReport(id, action, note, forceCloseShop)
  )