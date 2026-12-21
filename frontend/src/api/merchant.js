import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import { withFallback, withStrict, mockGenerateDescription } from './mock'

/**
 * 商家端接口封装。
 *
 * 后端 /api/merchant/** 与 /api/merchant/statistics/** 尚未落地（见 docs/api.md「商家」「经营统计」章节），
 * 因此所有接口统一走 withFallback：演示模式或接口不可用时返回本地假数据。
 * 假数据保存在 localStorage，刷新后新增/编辑/上下架/接单的结果仍然保留，方便反复演示。
 *
 * 约定：金额、库存、销量一律以后端返回为准，前端不参与计算；
 * 上下架、审核等状态变更只传状态值，由后端做合法性校验。
 */

const STORE_KEY = 'takeout.merchantMock'
const DEMO_SHOP_ID = 1

/** 后端暂无分类接口，先用固定分类选项；接入分类接口后改由接口返回 */
// 与 docs/database.sql 中 shop_id=1（一食堂·家常菜）的 category 种子保持一致
export const PRODUCT_CATEGORIES = [
  { id: 1, name: '主食' },
  { id: 2, name: '小炒' },
  { id: 3, name: '饮品' },
  { id: 4, name: '汤粥' },
  { id: 5, name: '沙拉轻食' },
  { id: 6, name: '小吃炸物' }
]

export const PRODUCT_STATUS = {
  1: { text: '上架中', type: 'success' },
  0: { text: '已下架', type: 'info' }
}

export function productStatusOf(status) {
  return PRODUCT_STATUS[Number(status)] || { text: '未知状态', type: 'info' }
}

export const PRODUCT_SPICY_LEVELS = [
  { value: 0, label: '不辣' },
  { value: 1, label: '微辣' },
  { value: 2, label: '中辣' },
  { value: 3, label: '超辣' }
]

export function spicyLevelOf(level) {
  return PRODUCT_SPICY_LEVELS.find((item) => item.value === Number(level)) || PRODUCT_SPICY_LEVELS[0]
}

export const MERCHANT_ORDER_STATUS = {
  PENDING_PAYMENT: { text: '待支付', type: 'warning' },
  PENDING_ACCEPT: { text: '待接单', type: 'primary' },
  PREPARING: { text: '制作中', type: 'warning' },
  COMPLETED: { text: '已完成', type: 'success' },
  CANCELLED: { text: '已取消', type: 'info' },
  REJECTED: { text: '已拒单', type: 'danger' }
}

export function merchantOrderStatusOf(order) {
  if (!order) return { text: '未知状态', type: 'info' }
  // 后端状态机没有「已接单」中间态，接单后仍是 PENDING_ACCEPT，用 acceptTime 区分展示
  if (order.orderStatus === 'PENDING_ACCEPT' && order.acceptTime) {
    return { text: '已接单', type: 'success' }
  }
  return MERCHANT_ORDER_STATUS[order.orderStatus] || { text: order.orderStatus || '未知状态', type: 'info' }
}

/* ------------------------------ 本地假数据 ------------------------------ */

const clone = (value) => JSON.parse(JSON.stringify(value))
const minutesAgo = (minutes) => new Date(Date.now() - minutes * 60 * 1000).toISOString()

const seedProducts = () => [
  { id: 1, shopId: DEMO_SHOP_ID, categoryId: 1, categoryName: '主食', name: '蛋炒饭', description: '粒粒分明，鸡蛋香浓郁', image: '/images/products/staples/egg-fried-rice.webp', spicyLevel: 0, price: 12.0, stock: 100, sales: 320, status: 1 },
  { id: 2, shopId: DEMO_SHOP_ID, categoryId: 1, categoryName: '主食', name: '牛肉面', description: '大块牛肉，汤浓味美', image: '/images/products/noodles/beef-noodles.webp', spicyLevel: 1, price: 15.0, stock: 80, sales: 210, status: 1 },
  { id: 3, shopId: DEMO_SHOP_ID, categoryId: 2, categoryName: '小炒', name: '青椒肉丝', description: '家常下饭小炒，微辣', image: '/images/products/stir-fry/pepper-pork.webp', spicyLevel: 1, price: 16.0, stock: 60, sales: 180, status: 1 },
  { id: 4, shopId: DEMO_SHOP_ID, categoryId: 2, categoryName: '小炒', name: '番茄炒蛋', description: '酸甜可口，老少皆宜', image: '/images/products/stir-fry/tomato-eggs.webp', spicyLevel: 0, price: 13.0, stock: 70, sales: 260, status: 1 },
  { id: 5, shopId: DEMO_SHOP_ID, categoryId: 3, categoryName: '饮品', name: '柠檬水', description: '清爽解腻，现泡柠檬', image: '/images/products/drinks/lemon-water.webp', spicyLevel: 0, price: 5.0, stock: 200, sales: 400, status: 1 },
  { id: 6, shopId: DEMO_SHOP_ID, categoryId: 6, categoryName: '小吃炸物', name: '炸鸡排', description: '现炸酥脆，配饭刚好', image: '/images/products/snacks/chicken-cutlet.webp', spicyLevel: 1, price: 9.0, stock: 45, sales: 330, status: 1 },
  { id: 7, shopId: DEMO_SHOP_ID, categoryId: 1, categoryName: '主食', name: '一荤一素套餐', description: '两菜一饭，午市限定', image: '', spicyLevel: 0, price: 18.0, stock: 30, sales: 96, status: 0 }
]

const seedOrders = () => [
  {
    id: 1,
    orderNo: 'A2',
    shopId: DEMO_SHOP_ID,
    shopName: '一食堂·家常菜',
    receiverName: '李同学',
    receiverPhone: '138****2043',
    totalAmount: 29.0,
    deliveryFee: 3.0,
    payAmount: 32.0,
    deliveryType: 'DELIVERY',
    address: '3 号宿舍楼 512',
    remark: '不要餐具',
    orderStatus: 'PENDING_ACCEPT',
    payStatus: 'PAID',
    createTime: minutesAgo(6),
    payTime: minutesAgo(5),
    acceptTime: null,
    items: [
      { id: 1, productId: 1, productName: '蛋炒饭', price: 12.0, quantity: 1, subtotal: 12.0 },
      { id: 2, productId: 3, productName: '青椒肉丝', price: 16.0, quantity: 1, subtotal: 16.0 }
    ]
  },
  {
    id: 2,
    orderNo: 'G1',
    shopId: DEMO_SHOP_ID,
    shopName: '一食堂·家常菜',
    receiverName: '王同学',
    receiverPhone: '137****8891',
    totalAmount: 18.0,
    deliveryFee: 0,
    payAmount: 18.0,
    deliveryType: 'PICKUP',
    address: null,
    remark: '20:10 到店取餐',
    orderStatus: 'PENDING_ACCEPT',
    payStatus: 'PAID',
    createTime: minutesAgo(18),
    payTime: minutesAgo(17),
    acceptTime: minutesAgo(14),
    items: [{ id: 3, productId: 7, productName: '一荤一素套餐', price: 18.0, quantity: 1, subtotal: 18.0 }]
  },
  {
    id: 3,
    orderNo: 'A1',
    shopId: DEMO_SHOP_ID,
    shopName: '一食堂·家常菜',
    receiverName: '赵同学',
    receiverPhone: '159****3320',
    totalAmount: 21.0,
    deliveryFee: 3.0,
    payAmount: 24.0,
    deliveryType: 'DELIVERY',
    address: '1 号宿舍楼 308',
    remark: null,
    orderStatus: 'PREPARING',
    payStatus: 'PAID',
    createTime: minutesAgo(32),
    payTime: minutesAgo(31),
    acceptTime: minutesAgo(28),
    prepareTime: minutesAgo(20),
    items: [
      { id: 4, productId: 2, productName: '牛肉面', price: 15.0, quantity: 1, subtotal: 15.0 },
      { id: 5, productId: 5, productName: '柠檬水', price: 5.0, quantity: 1, subtotal: 5.0 }
    ]
  },
  {
    id: 4,
    orderNo: 'B45',
    shopId: DEMO_SHOP_ID,
    shopName: '一食堂·家常菜',
    receiverName: '陈同学',
    receiverPhone: '135****7712',
    totalAmount: 25.0,
    deliveryFee: 0,
    payAmount: 25.0,
    deliveryType: 'PICKUP',
    address: null,
    remark: null,
    orderStatus: 'COMPLETED',
    payStatus: 'PAID',
    createTime: minutesAgo(26 * 60),
    payTime: minutesAgo(26 * 60),
    acceptTime: minutesAgo(26 * 60 - 2),
    prepareTime: minutesAgo(26 * 60 - 5),
    finishTime: minutesAgo(26 * 60 - 18),
    reviewed: true,
    reviewCreateTime: minutesAgo(20 * 60),
    reviewContent: '番茄炒蛋酸甜可口，蛋炒饭分量很足，下次还点！',
    reviewItems: [
      { productId: 4, rating: 5 },
      { productId: 1, rating: 4 }
    ],
    reviewReply: null,
    reviewReplyTime: null,
    items: [
      { id: 6, productId: 4, productName: '番茄炒蛋', price: 13.0, quantity: 1, subtotal: 13.0 },
      { id: 7, productId: 1, productName: '蛋炒饭', price: 12.0, quantity: 1, subtotal: 12.0 }
    ]
  },
  {
    id: 5,
    orderNo: 'F12',
    shopId: DEMO_SHOP_ID,
    shopName: '一食堂·家常菜',
    receiverName: '刘同学',
    receiverPhone: '188****4516',
    totalAmount: 9.0,
    deliveryFee: 3.0,
    payAmount: 12.0,
    deliveryType: 'DELIVERY',
    address: '5 号宿舍楼 217',
    remark: null,
    orderStatus: 'REJECTED',
    payStatus: 'PAID',
    createTime: minutesAgo(30 * 60),
    payTime: minutesAgo(30 * 60),
    acceptTime: null,
    rejectReason: '食材售罄',
    items: [{ id: 8, productId: 6, productName: '炸鸡排', price: 9.0, quantity: 1, subtotal: 9.0 }]
  }
]

const SHOP_TYPES = [
  { code: 'RICE', name: '盖浇饭·快餐', description: '现炒盖浇饭，出餐快、性价比高，校园快餐首选' },
  { code: 'NOODLE', name: '面食', description: '汤面拌面现煮现拌，面食小吃地道实惠' },
  { code: 'MALATANG', name: '麻辣香锅·麻辣烫', description: '现拌香锅与自选麻辣烫，麻辣鲜香任你选' },
  { code: 'LIGHT', name: '轻食沙拉', description: '低卡轻食与健康餐，减脂期的最佳选择' },
  { code: 'DRINK', name: '饮品甜品', description: '现制茶饮与手作甜品，点一杯犒劳自己' },
  { code: 'SNACK', name: '小吃炸物', description: '炸物烤串小食，课间课后的快乐源泉' }
]

const seedMerchant = () => ({
  userId: 5,
  username: 'canteen1',
  accountEnabled: true,
  merchantName: '一食堂家常菜档口',
  contactPhone: '135****7712',
  auditStatus: 'APPROVED',
  rejectReason: null
})

const seedShop = () => ({
  id: DEMO_SHOP_ID,
  shopName: '一食堂·家常菜',
  shopType: 'RICE',
  description: '校园家常小炒，量大实惠，米饭免费加',
  logo: '',
  address: '一食堂 2 楼 201',
  deliveryFee: 3.0,
  deliveryEnabled: true,
  pickupEnabled: true,
  businessStatus: 'OPEN',
  adminControlStatus: 'NORMAL',
  adminControlReason: null
})

function normalizeStore(parsed) {
  const merchant = { ...seedMerchant(), ...(parsed.merchant || {}) }
  const shop = parsed.shop === null ? null : { ...seedShop(), ...(parsed.shop || {}) }
  const changeRequests = Array.isArray(parsed.changeRequests) ? parsed.changeRequests : []
  return { ...parsed, merchant, shop, changeRequests }
}

function readStore() {
  try {
    const raw = localStorage.getItem(STORE_KEY)
    if (raw) {
      const parsed = JSON.parse(raw)
      if (parsed && Array.isArray(parsed.products) && Array.isArray(parsed.orders)) {
        return normalizeStore(parsed)
      }
    }
  } catch (e) {
    // 数据损坏或存储不可用时重新播种
  }
  const seeded = normalizeStore({ products: seedProducts(), orders: seedOrders() })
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

const round2 = (value) => Math.round(Number(value || 0) * 100) / 100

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

const categoryNameOf = (categoryId) =>
  PRODUCT_CATEGORIES.find((item) => item.id === Number(categoryId))?.name || '未分类'

/* -------------------------------- 菜品 -------------------------------- */

function mockMerchantProducts(params = {}) {
  const keyword = String(params.keyword || '').trim()
  const status = params.status === 0 || params.status === 1 ? Number(params.status) : null
  let list = readStore().products.filter((product) => product.shopId === Number(params.shopId || DEMO_SHOP_ID))
  if (keyword) list = list.filter((product) => product.name.includes(keyword))
  if (status !== null) list = list.filter((product) => Number(product.status) === status)
  list = list.slice().sort((a, b) => b.id - a.id)
  return paginate(list, params)
}

function validateProduct(data = {}) {
  const name = String(data.name || '').trim()
  if (!name) throw fail('菜品名称不能为空')
  if (!data.categoryId) throw fail('请选择菜品分类')
  const price = Number(data.price)
  if (!Number.isFinite(price) || price <= 0) throw fail('价格必须大于 0')
  const stock = Number(data.stock)
  if (!Number.isInteger(stock) || stock < 0) throw fail('库存必须是非负整数')
  const spicyLevel = data.spicyLevel === 0 || data.spicyLevel === 1 || data.spicyLevel === 2 || data.spicyLevel === 3
    ? Number(data.spicyLevel)
    : 0
  return { name, price: round2(price), stock, spicyLevel }
}

function mockCreateMerchantProduct(data = {}) {
  const store = readStore()
  const { name, price, stock, spicyLevel } = validateProduct(data)
  const product = {
    id: store.products.reduce((max, item) => Math.max(max, item.id), 0) + 1,
    shopId: Number(data.shopId || DEMO_SHOP_ID),
    categoryId: Number(data.categoryId),
    categoryName: categoryNameOf(data.categoryId),
    name,
    description: String(data.description || '').trim(),
    image: String(data.image || '').trim(),
    spicyLevel,
    price,
    stock,
    sales: 0,
    status: Number(data.status) === 0 ? 0 : 1,
    createTime: new Date().toISOString()
  }
  store.products.push(product)
  writeStore(store)
  return clone(product)
}

function mockUpdateMerchantProduct(id, data = {}) {
  const store = readStore()
  const product = store.products.find((item) => item.id === Number(id))
  if (!product) throw fail('菜品不存在或已删除')
  const { name, price, stock, spicyLevel } = validateProduct(data)
  product.name = name
  product.categoryId = Number(data.categoryId)
  product.categoryName = categoryNameOf(data.categoryId)
  product.description = String(data.description || '').trim()
  product.image = String(data.image || '').trim()
  product.spicyLevel = spicyLevel
  product.price = price
  product.stock = stock
  writeStore(store)
  return clone(product)
}

function mockUpdateMerchantProductStatus(id, status) {
  const store = readStore()
  const product = store.products.find((item) => item.id === Number(id))
  if (!product) throw fail('菜品不存在或已删除')
  const next = Number(status) === 1 ? 1 : 0
  product.status = next
  writeStore(store)
  return clone(product)
}

function mockDeleteMerchantProduct(id) {
  const store = readStore()
  const index = store.products.findIndex((item) => item.id === Number(id))
  if (index < 0) throw fail('菜品不存在或已删除')
  store.products.splice(index, 1)
  writeStore(store)
}

/* -------------------------------- 订单 -------------------------------- */

function mockMerchantOrders(params = {}) {
  let list = readStore().orders.filter((order) => order.shopId === Number(params.shopId || DEMO_SHOP_ID))
  const status = String(params.status || '').trim()
  if (status) list = list.filter((order) => order.orderStatus === status)
  list = list.slice().sort((a, b) => new Date(b.createTime) - new Date(a.createTime) || b.id - a.id)
  return paginate(list, params)
}

function findOrderOrFail(store, id) {
  const order = store.orders.find((item) => item.id === Number(id))
  if (!order) throw fail('订单不存在或已删除')
  return order
}

function mockAcceptMerchantOrder(id) {
  const store = readStore()
  const order = findOrderOrFail(store, id)
  if (order.orderStatus !== 'PENDING_ACCEPT') throw fail('仅待接单订单可以接单')
  if (order.acceptTime) throw fail('订单已接单，请勿重复操作')
  order.acceptTime = new Date().toISOString()
  writeStore(store)
  return clone(order)
}

function mockRejectMerchantOrder(id, payload = {}) {
  const store = readStore()
  const order = findOrderOrFail(store, id)
  if (order.orderStatus !== 'PENDING_ACCEPT') throw fail('仅待接单订单可以拒单')
  if (order.acceptTime) throw fail('订单已接单，不能再拒单')
  order.orderStatus = 'REJECTED'
  order.rejectReason = String(payload.reason || '商家拒单').trim()
  writeStore(store)
  return clone(order)
}

function mockPrepareMerchantOrder(id) {
  const store = readStore()
  const order = findOrderOrFail(store, id)
  if (order.orderStatus !== 'PENDING_ACCEPT') throw fail('仅待接单订单可以开始制作')
  if (!order.acceptTime) throw fail('请先接单再开始制作')
  order.orderStatus = 'PREPARING'
  order.prepareTime = new Date().toISOString()
  writeStore(store)
  return clone(order)
}

function mockCompleteMerchantOrder(id) {
  const store = readStore()
  const order = findOrderOrFail(store, id)
  if (order.orderStatus !== 'PREPARING') throw fail('仅制作中的订单可以完成')
  order.orderStatus = 'COMPLETED'
  order.finishTime = new Date().toISOString()
  writeStore(store)
  return clone(order)
}

/* -------------------------------- 评价 -------------------------------- */

function reviewViewOf(order) {
  const reviewItems = Array.isArray(order.reviewItems) ? order.reviewItems : []
  return {
    orderId: order.id,
    orderNo: order.orderNo,
    shopId: order.shopId,
    userNickname: order.receiverName,
    createTime: order.reviewCreateTime || order.finishTime,
    content: order.reviewContent || null,
    images: Array.isArray(order.reviewImages) ? order.reviewImages : [],
    reply: order.reviewReply || null,
    replyTime: order.reviewReplyTime || null,
    items: (order.items || []).map((item) => {
      const rated = reviewItems.find((entry) => Number(entry.productId) === Number(item.productId))
      return { productId: item.productId, productName: item.productName, rating: rated?.rating ?? 5 }
    })
  }
}

function mockMerchantReviews(params = {}) {
  const shopId = Number(params.shopId || DEMO_SHOP_ID)
  const list = readStore()
    .orders.filter((order) => order.shopId === shopId && order.reviewed)
    .slice()
    .sort((a, b) => new Date(b.reviewCreateTime || b.finishTime) - new Date(a.reviewCreateTime || a.finishTime))
    .map(reviewViewOf)
  return paginate(list, params)
}

function mockReplyMerchantReview(orderId, payload = {}) {
  const store = readStore()
  const order = findOrderOrFail(store, orderId)
  if (!order.reviewed) throw fail('该订单暂无评价')
  const reply = String(payload.reply || '').trim()
  if (!reply) throw fail('请填写回复内容')
  if (reply.length > 500) throw fail('回复内容最多 500 字')
  order.reviewReply = reply
  order.reviewReplyTime = new Date().toISOString()
  writeStore(store)
  return reviewViewOf(order)
}

/* -------------------------------- 经营统计 -------------------------------- */

function mockOverview() {
  const store = readStore()
  const today = new Date().toDateString()
  const todayOrders = store.orders.filter(
    (order) => new Date(order.createTime).toDateString() === today && order.orderStatus !== 'REJECTED'
  )
  const hot = store.products.slice().sort((a, b) => (b.sales || 0) - (a.sales || 0))[0]
  return {
    todaySales: round2(todayOrders.reduce((sum, order) => sum + Number(order.payAmount || 0), 0)),
    todayOrders: todayOrders.length,
    pendingOrders: store.orders.filter((order) => order.orderStatus === 'PENDING_ACCEPT').length,
    completedOrders: store.orders.filter((order) => order.orderStatus === 'COMPLETED').length,
    hotProductName: hot?.name || '--'
  }
}

function mockSalesTrend(days = 7) {
  // 示例数据：接入 /merchant/statistics/sales 后由后端返回真实趋势
  const amounts = [126, 238, 196, 320, 286, 412, 365]
  const counts = [9, 15, 12, 21, 18, 27, 24]
  const size = Math.max(1, Number(days) || 7)
  return Array.from({ length: size }).map((_, index) => {
    const date = new Date(Date.now() - (size - 1 - index) * 24 * 60 * 60 * 1000)
    const pad = (n) => String(n).padStart(2, '0')
    const offset = index % amounts.length
    return {
      date: `${pad(date.getMonth() + 1)}-${pad(date.getDate())}`,
      salesAmount: amounts[offset],
      orderCount: counts[offset]
    }
  })
}

function mockHotProducts(limit = 5) {
  return readStore()
    .products.slice()
    .sort((a, b) => (b.sales || 0) - (a.sales || 0))
    .slice(0, limit)
    .map((product) => ({
      productId: product.id,
      name: product.name,
      sales: product.sales,
      amount: round2(product.price * (product.sales || 0))
    }))
}

/* ------------------------------ 入驻 / 店铺 ------------------------------ */

const shopTypeNameOf = (code) => SHOP_TYPES.find((item) => item.code === code)?.name || ''

function mockOnboarding() {
  const { merchant, shop } = readStore()
  let state = 'SHOP_READY'
  if (merchant.accountEnabled === false) state = 'DISABLED'
  else if (!merchant.auditStatus || merchant.auditStatus === 'PENDING') state = 'PENDING_AUDIT'
  else if (merchant.auditStatus === 'REJECTED') state = 'REJECTED'
  else if (!shop) state = 'NO_SHOP'
  return {
    state,
    userId: merchant.userId,
    username: merchant.username,
    accountEnabled: merchant.accountEnabled !== false,
    merchantId: merchant.merchantName ? 1 : null,
    merchantName: merchant.merchantName || null,
    contactPhone: merchant.contactPhone || null,
    auditStatus: merchant.auditStatus || null,
    rejectReason: merchant.rejectReason || null,
    shopId: shop?.id ?? null,
    shopName: shop?.shopName ?? null,
    businessStatus: shop?.businessStatus ?? null,
    adminControlStatus: shop?.adminControlStatus ?? null,
    adminControlReason: shop?.adminControlReason ?? null
  }
}

function mockReapply(payload = {}) {
  const store = readStore()
  if (store.merchant.accountEnabled === false) throw fail('账号已停用，请联系管理员')
  if (store.merchant.auditStatus !== 'REJECTED') throw fail('当前审核状态不允许重新提交申请')
  if (payload.merchantName !== undefined) {
    const name = String(payload.merchantName || '').trim()
    if (!name) throw fail('商家名称不能为空')
    store.merchant.merchantName = name
  }
  if (payload.contactPhone !== undefined) {
    const phone = String(payload.contactPhone || '').trim()
    if (!phone) throw fail('联系电话不能为空')
    store.merchant.contactPhone = phone
  }
  store.merchant.auditStatus = 'PENDING'
  store.merchant.rejectReason = null
  writeStore(store)
  return mockOnboarding()
}

function mockShopView(store) {
  const shop = store.shop
  if (!shop) return null
  const products = store.products.filter((product) => product.shopId === Number(shop.id))
  return clone({
    ...shop,
    shopType: shop.shopType || 'RICE',
    categories: [],
    products
  })
}

function mockGetMyShop() {
  const store = readStore()
  if (store.merchant.accountEnabled === false) throw fail('账号已停用，请联系管理员')
  if (store.merchant.auditStatus !== 'APPROVED') throw fail('商家尚未通过审核，暂不能访问店铺')
  return mockShopView(store)
}

function mockCreateShop(payload = {}) {
  const store = readStore()
  if (store.merchant.accountEnabled === false) throw fail('账号已停用，请联系管理员')
  if (store.merchant.auditStatus !== 'APPROVED') throw fail('商家尚未通过审核，暂不能创建店铺')
  if (store.shop) throw fail('已创建过店铺，请勿重复提交')
  const shopName = String(payload.shopName || '').trim()
  if (!shopName) throw fail('店铺名称不能为空')
  const address = String(payload.address || '').trim()
  if (!address) throw fail('店铺地址不能为空')
  if (!payload.shopType || !SHOP_TYPES.some((item) => item.code === payload.shopType)) {
    throw fail('店铺类型不存在')
  }
  const deliveryEnabled = payload.deliveryEnabled !== false
  const pickupEnabled = payload.pickupEnabled !== false
  if (!deliveryEnabled && !pickupEnabled) throw fail('商家配送与到店自取至少开启一项')
  const fee = Number(payload.deliveryFee)
  if (!Number.isFinite(fee) || fee < 0 || fee > 20) throw fail('配送费需在 0 到 20 元之间')
  store.shop = {
    id: DEMO_SHOP_ID,
    shopName,
    shopType: payload.shopType,
    description: String(payload.description || '').trim(),
    logo: String(payload.logo || '').trim(),
    address,
    deliveryFee: round2(fee),
    deliveryEnabled,
    pickupEnabled,
    businessStatus: 'CLOSED',
    adminControlStatus: 'NORMAL',
    adminControlReason: null
  }
  writeStore(store)
  return mockShopView(store)
}

function mockUpdateShopStatus(businessStatus) {
  if (!['OPEN', 'CLOSED'].includes(businessStatus)) throw fail('营业状态不合法')
  const store = readStore()
  if (store.merchant.accountEnabled === false) throw fail('账号已停用，请联系管理员')
  if (store.merchant.auditStatus !== 'APPROVED') throw fail('商家尚未通过审核，暂不能操作')
  const shop = store.shop
  if (!shop) throw fail('尚未创建店铺')
  if (businessStatus === 'OPEN' && shop.adminControlStatus === 'FORCE_CLOSED') {
    throw fail(shop.adminControlReason
      ? `店铺已被管理员强制关闭，无法开店：${shop.adminControlReason}`
      : '店铺已被管理员强制关闭，无法开店')
  }
  shop.businessStatus = businessStatus
  writeStore(store)
  return mockShopView(store)
}

const snapshotFromShop = (shop) => ({
  shopName: String(shop.shopName || '').trim(),
  description: String(shop.description || '').trim(),
  logo: String(shop.logo || '').trim(),
  address: String(shop.address || '').trim(),
  deliveryFee: round2(shop.deliveryFee),
  deliveryEnabled: Boolean(shop.deliveryEnabled),
  pickupEnabled: Boolean(shop.pickupEnabled)
})

const normalizeProfileSnapshot = (payload = {}) => ({
  shopName: String(payload.shopName || '').trim(),
  description: String(payload.description || '').trim(),
  logo: String(payload.logo || '').trim(),
  address: String(payload.address || '').trim(),
  deliveryFee: round2(payload.deliveryFee),
  deliveryEnabled: Boolean(payload.deliveryEnabled),
  pickupEnabled: Boolean(payload.pickupEnabled)
})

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

function requestView(req) {
  return clone({
    ...req,
    changedFields: diffSnapshot(req.oldData, req.newData)
  })
}

function mockGetProfile() {
  const store = readStore()
  if (store.merchant.accountEnabled === false) throw fail('账号已停用，请联系管理员')
  if (store.merchant.auditStatus !== 'APPROVED') throw fail('商家尚未通过审核，暂不能操作')
  const shop = store.shop
  if (!shop) throw fail('尚未创建店铺，请先创建店铺')
  const requests = store.changeRequests.filter((item) => item.shopId === shop.id)
  const latest = requests.length ? requests[requests.length - 1] : null
  const pending = Boolean(latest && latest.auditStatus === 'PENDING')
  return {
    shopId: shop.id,
    shopName: shop.shopName,
    shopType: shop.shopType || 'RICE',
    description: shop.description || '',
    logo: shop.logo || '',
    address: shop.address || '',
    deliveryFee: shop.deliveryFee,
    deliveryEnabled: Boolean(shop.deliveryEnabled),
    pickupEnabled: Boolean(shop.pickupEnabled),
    businessStatus: shop.businessStatus,
    adminControlStatus: shop.adminControlStatus || 'NORMAL',
    adminControlReason: shop.adminControlReason || null,
    canSubmit: !pending,
    pending,
    latestRequest: latest ? requestView(latest) : null
  }
}

function mockSubmitChangeRequest(payload = {}) {
  const store = readStore()
  if (store.merchant.accountEnabled === false) throw fail('账号已停用，请联系管理员')
  if (store.merchant.auditStatus !== 'APPROVED') throw fail('商家尚未通过审核，暂不能操作')
  const shop = store.shop
  if (!shop) throw fail('尚未创建店铺，请先创建店铺')
  const newData = normalizeProfileSnapshot(payload)
  if (!newData.shopName) throw fail('店铺名称不能为空')
  if (!newData.address) throw fail('店铺地址不能为空')
  if (!newData.deliveryEnabled && !newData.pickupEnabled) throw fail('商家配送与到店自取至少开启一项')
  if (newData.deliveryFee < 0 || newData.deliveryFee > 20) throw fail('配送费需在 0 到 20 元之间')
  const oldData = snapshotFromShop(shop)
  if (diffSnapshot(oldData, newData).length === 0) throw fail('店铺资料未发生变更')
  if (store.changeRequests.some((item) => item.shopId === shop.id && item.auditStatus === 'PENDING')) {
    throw fail('已有待审核的修改申请，请等待审核结果')
  }
  const id = store.changeRequests.reduce((max, item) => Math.max(max, Number(item.id) || 0), 0) + 1
  const now = new Date().toISOString()
  const req = {
    id,
    merchantId: 1,
    shopId: shop.id,
    oldData,
    newData,
    auditStatus: 'PENDING',
    rejectReason: null,
    auditorId: null,
    auditTime: null,
    createTime: now,
    updateTime: now
  }
  store.changeRequests.push(req)
  writeStore(store)
  return requestView(req)
}

function mockShopTypes() {
  return clone(SHOP_TYPES)
}

/* -------------------------------- 对外接口 -------------------------------- */

export const getMerchantProducts = (params) =>
  withFallback(
    () => request.get('/merchant/products', { params }),
    () => mockMerchantProducts(params)
  )

export const createMerchantProduct = (data) =>
  withStrict(
    () => request.post('/merchant/products', data),
    () => mockCreateMerchantProduct(data)
  )

export const updateMerchantProduct = (id, data) =>
  withStrict(
    () => request.put(`/merchant/products/${id}`, data),
    () => mockUpdateMerchantProduct(id, data)
  )

export const updateMerchantProductStatus = (id, status) =>
  withStrict(
    () => request.put(`/merchant/products/${id}/status`, { status }),
    () => mockUpdateMerchantProductStatus(id, status)
  )

export const deleteMerchantProduct = (id) =>
  withStrict(
    () => request.delete(`/merchant/products/${id}`),
    () => mockDeleteMerchantProduct(id)
  )

export const getMerchantOrders = (params) =>
  withFallback(
    () => request.get('/merchant/orders', { params }),
    () => mockMerchantOrders(params)
  )

export const acceptMerchantOrder = (id) =>
  withStrict(
    () => request.post(`/merchant/orders/${id}/accept`),
    () => mockAcceptMerchantOrder(id)
  )

export const rejectMerchantOrder = (id, reason) =>
  withStrict(
    () => request.post(`/merchant/orders/${id}/reject`, { reason }),
    () => mockRejectMerchantOrder(id, { reason })
  )

export const prepareMerchantOrder = (id) =>
  withStrict(
    () => request.post(`/merchant/orders/${id}/prepare`),
    () => mockPrepareMerchantOrder(id)
  )

export const completeMerchantOrder = (id) =>
  withStrict(
    () => request.post(`/merchant/orders/${id}/complete`),
    () => mockCompleteMerchantOrder(id)
  )

export const getMerchantReviews = (params) =>
  withFallback(
    () => request.get('/merchant/reviews', { params }),
    () => mockMerchantReviews(params)
  )

export const replyMerchantReview = (orderId, data) =>
  withStrict(
    () => request.post(`/merchant/reviews/${orderId}/reply`, data),
    () => mockReplyMerchantReview(orderId, data)
  )

export const getMerchantOverview = () =>
  withFallback(
    () => request.get('/merchant/statistics/overview'),
    () => mockOverview()
  )

export const getMerchantSalesTrend = (days = 7) =>
  withFallback(
    () => request.get('/merchant/statistics/sales', { params: { days } }),
    () => mockSalesTrend(days)
  )

export const getMerchantHotProducts = (limit = 5) =>
  withFallback(
    () => request.get('/merchant/statistics/products', { params: { limit } }),
    () => mockHotProducts(limit)
  )

/* —— 入驻引导 / 店铺资料 —— */

export const getMerchantOnboarding = () =>
  withStrict(
    () => request.get('/merchant/onboarding'),
    () => mockOnboarding()
  )

export const reapplyMerchantOnboarding = (payload = {}) =>
  withStrict(
    () => request.put('/merchant/onboarding/reapply', payload),
    () => mockReapply(payload)
  )

export const getMerchantShop = () =>
  withStrict(
    () => request.get('/merchant/shop'),
    () => mockGetMyShop()
  )

export const createMerchantShop = (payload) =>
  withStrict(
    () => request.post('/merchant/shops', payload),
    () => mockCreateShop(payload)
  )

export const updateMerchantShopStatus = (businessStatus) =>
  withStrict(
    () => request.put('/merchant/shop/status', { businessStatus }),
    () => mockUpdateShopStatus(businessStatus)
  )

export const getMerchantShopTypes = () =>
  withStrict(
    () => request.get('/merchant/shop-types'),
    () => mockShopTypes()
  )

export const getMerchantShopProfile = () =>
  withStrict(
    () => request.get('/merchant/shop/profile'),
    () => mockGetProfile()
  )

export const submitMerchantShopChange = (payload) =>
  withStrict(
    () => request.post('/merchant/shop/change-requests', payload),
    () => mockSubmitChangeRequest(payload)
  )

/** 菜品文案生成（AI 占位实现，后端为空时用模板拼接） */
export const generateProductDescription = (payload) =>
  withFallback(
    () => request.post('/ai/generate-description', payload),
    () => mockGenerateDescription(payload)
  )