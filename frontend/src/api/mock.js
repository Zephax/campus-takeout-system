import { reactive } from 'vue'
import { ElMessage } from 'element-plus'
import { isDemoMode } from '@/utils/demo'

/**
 * 学生端演示数据与接口降级层。
 *
 * - 演示模式（登录页“使用演示数据进入”）：所有接口直接返回本地假数据，不发请求；
 * - 真实模式：请求失败且属于“接口不可用”（断网 / 404 / 5xx）时，自动降级为假数据并给出提示；
 * - 业务错误（400/401/403/404 且后端明确返回 message）不降级，照常抛给调用方。
 *
 * 假数据保存在 localStorage，刷新后购物车与订单仍在；mock 不模拟库存扣减。
 */

const CART_KEY = 'takeout.mockCart'
const ORDER_KEY = 'takeout.mockOrders'
const FAV_KEY = 'takeout.mockFavorites'

/** 页面用到的降级状态（响应式，切换路由时由 router 重置） */
export const apiStatus = reactive({ degraded: false, reason: '' })

export function resetApiStatus() {
  apiStatus.degraded = false
  apiStatus.reason = ''
}

function markDegraded(error) {
  apiStatus.degraded = true
  apiStatus.reason = error?.response?.status
    ? `HTTP ${error.response.status}`
    : error?.message || '接口不可用'
}

function isUnavailable(error) {
  if (!error) return true
  // 业务错误（含 400/403/404/500 业务码）一律原样抛给调用方，绝不降级为假数据
  if (error.isBusiness) return false
  if (!error.response) return true
  const status = error.response.status
  return status === 404 || status >= 500
}

export async function withFallback(fetcher, mockFetcher) {
  if (isDemoMode()) {
    return mockFetcher()
  }
  try {
    return await fetcher()
  } catch (error) {
    if (!isUnavailable(error)) throw error
    markDegraded(error)
    return mockFetcher()
  }
}

/**
 * 严格模式：演示模式返回本地假数据；真实模式只请求后端并原样抛出错误。
 * 用于写操作（审核、状态变更、提交申请等），避免后端不可用时伪装成功。
 */
export async function withStrict(fetcher, mockFetcher) {
  if (isDemoMode()) {
    return mockFetcher()
  }
  return fetcher()
}

function fail(message) {
  ElMessage.error(message)
  const error = new Error(message)
  error.isBusiness = true
  error.code = 400
  return error
}

const round2 = (value) => Math.round(Number(value || 0) * 100) / 100
const nowIso = () => new Date().toISOString()

function readJson(key, fallback) {
  try {
    const raw = localStorage.getItem(key)
    return raw ? JSON.parse(raw) : fallback
  } catch (e) {
    return fallback
  }
}

function writeJson(key, value) {
  try {
    localStorage.setItem(key, JSON.stringify(value))
  } catch (e) {
    // 存储不可用时只影响刷新后保留，不影响本次会话
  }
}

const clone = (value) => JSON.parse(JSON.stringify(value))

const SHOPS = [
  {
    id: 1,
    merchantId: 1,
    shopName: '一食堂·家常菜',
    description: '校园家常小炒，量大实惠，米饭免费加',
    logo: '',
    address: '一食堂 2 楼 201',
    businessStatus: 'OPEN',
    adminControlStatus: 'NORMAL',
    adminControlReason: null,
    deliveryEnabled: true,
    pickupEnabled: true,
    deliveryFee: 3.0
  },
  {
    id: 2,
    merchantId: 2,
    shopName: '二食堂·麻辣香锅',
    description: '自选香锅，辣度可调，配米饭更香',
    logo: '',
    address: '二食堂 1 楼 105',
    businessStatus: 'OPEN',
    adminControlStatus: 'NORMAL',
    adminControlReason: null,
    deliveryEnabled: true,
    pickupEnabled: false,
    deliveryFee: 4.0
  },
  {
    id: 3,
    merchantId: 3,
    shopName: '三食堂·轻食沙拉',
    description: '低卡轻食，现做三明治与燕麦拿铁',
    logo: '',
    address: '三食堂 1 楼 012',
    businessStatus: 'OPEN',
    adminControlStatus: 'NORMAL',
    adminControlReason: null,
    deliveryEnabled: false,
    pickupEnabled: true,
    deliveryFee: 0
  },
  {
    id: 4,
    merchantId: 4,
    shopName: '北门·兰州牛肉面',
    description: '手工拉面，今日已打烊，明天 10:00 见',
    logo: '',
    address: '北门商业街 18 号',
    businessStatus: 'CLOSED',
    adminControlStatus: 'NORMAL',
    adminControlReason: null,
    deliveryEnabled: true,
    pickupEnabled: true,
    deliveryFee: 2.0
  }
]

/**
 * 后端目前不暴露分类接口，菜品只带 categoryId。
 * 演示数据额外附带 categoryName；真实接口下用 1-3 的种子分类名兜底，其余显示“分类 N”。
 */
const PRODUCTS = [
  { id: 1, shopId: 1, categoryId: 1, categoryName: '主食', name: '蛋炒饭', description: '粒粒分明，鸡蛋香浓郁', image: '/images/products/staples/egg-fried-rice.webp', price: 12.0, stock: 100, sales: 320, status: 1, spicyLevel: 0, avgRating: 4.5, reviewCount: 128 },
  { id: 2, shopId: 1, categoryId: 1, categoryName: '主食', name: '牛肉面', description: '大块牛肉，汤浓味美', image: '/images/products/noodles/beef-noodles.webp', price: 15.0, stock: 80, sales: 210, status: 1, spicyLevel: 1, avgRating: 4.6, reviewCount: 86 },
  { id: 3, shopId: 1, categoryId: 2, categoryName: '小炒', name: '青椒肉丝', description: '家常下饭小炒，微辣', image: '/images/products/stir-fry/pepper-pork.webp', price: 16.0, stock: 60, sales: 180, status: 1, spicyLevel: 1, avgRating: 4.4, reviewCount: 54 },
  { id: 4, shopId: 1, categoryId: 2, categoryName: '小炒', name: '番茄炒蛋', description: '酸甜可口，老少皆宜', image: '/images/products/stir-fry/tomato-eggs.webp', price: 13.0, stock: 70, sales: 260, status: 1, spicyLevel: 0, avgRating: 4.7, reviewCount: 96 },
  { id: 5, shopId: 1, categoryId: 3, categoryName: '饮品', name: '柠檬水', description: '清爽解腻，现泡柠檬', image: '/images/products/drinks/lemon-water.webp', price: 5.0, stock: 200, sales: 400, status: 1, spicyLevel: 0, avgRating: 4.3, reviewCount: 42 },
  { id: 6, shopId: 2, categoryId: 4, categoryName: '香锅', name: '微辣香锅', description: '荤素自选，微辣不燥', image: '/images/products/stir-fry/signature-spicy-hot-pot.webp', price: 22.0, stock: 40, sales: 150, status: 1, spicyLevel: 1, avgRating: 4.6, reviewCount: 73 },
  { id: 7, shopId: 2, categoryId: 4, categoryName: '香锅', name: '中辣香锅', description: '经典辣度，越吃越香', image: '/images/products/stir-fry/signature-spicy-hot-pot.webp', price: 24.0, stock: 40, sales: 190, status: 1, spicyLevel: 2, avgRating: 4.5, reviewCount: 61 },
  { id: 8, shopId: 2, categoryId: 4, categoryName: '香锅', name: '特辣香锅', description: '重辣挑战，谨慎下单', image: '/images/products/stir-fry/signature-spicy-hot-pot.webp', price: 26.0, stock: 30, sales: 90, status: 1, spicyLevel: 3, avgRating: 4.2, reviewCount: 28 },
  { id: 9, shopId: 2, categoryId: 5, categoryName: '小吃', name: '炸鸡排', description: '现炸酥脆，配香锅刚好', image: '/images/products/snacks/chicken-cutlet.webp', price: 9.0, stock: 60, sales: 330, status: 1, spicyLevel: 0, avgRating: 4.8, reviewCount: 110 },
  { id: 10, shopId: 2, categoryId: 6, categoryName: '饮品', name: '冰可乐', description: '冰镇 500ml', image: '', price: 4.0, stock: 200, sales: 500, status: 1, spicyLevel: 0 },
  { id: 11, shopId: 3, categoryId: 7, categoryName: '沙拉', name: '鸡胸肉沙拉', description: '高蛋白低脂肪，油醋汁', image: '/images/products/light-meals/chicken-breast-salad.webp', price: 18.0, stock: 30, sales: 120, status: 1, spicyLevel: 0, avgRating: 4.4, reviewCount: 37 },
  { id: 12, shopId: 3, categoryId: 7, categoryName: '沙拉', name: '牛油果沙拉', description: '牛油果配时蔬，饱腹感强', image: '/images/products/light-meals/avocado-quinoa-salad.webp', price: 21.0, stock: 20, sales: 80, status: 1, spicyLevel: 0, avgRating: 4.7, reviewCount: 22 },
  { id: 13, shopId: 3, categoryId: 8, categoryName: '三明治', name: '金枪鱼三明治', description: '全麦面包，现做现卖', image: '', price: 14.0, stock: 40, sales: 150, status: 1, spicyLevel: 0, avgRating: 4.5, reviewCount: 45 },
  { id: 14, shopId: 3, categoryId: 9, categoryName: '饮品', name: '燕麦拿铁', description: '燕麦奶低负担', image: '', price: 12.0, stock: 50, sales: 210, status: 1, spicyLevel: 0, avgRating: 4.6, reviewCount: 58 },
  { id: 15, shopId: 4, categoryId: 10, categoryName: '面食', name: '兰州拉面', description: '一清二白三红四绿', image: '/images/products/noodles/beef-noodles.webp', price: 10.0, stock: 100, sales: 600, status: 1, spicyLevel: 1, avgRating: 4.8, reviewCount: 230 },
  { id: 16, shopId: 4, categoryId: 10, categoryName: '面食', name: '凉拌面', description: '夏日限定，酸辣爽口', image: '', price: 12.0, stock: 60, sales: 240, status: 1, spicyLevel: 2, avgRating: 4.3, reviewCount: 31 }
]

const findShop = (shopId) => SHOPS.find((shop) => shop.id === Number(shopId))
const findProduct = (productId) => PRODUCTS.find((product) => product.id === Number(productId))

function isShopVisibleMock(shop) {
  return Boolean(shop) && shop.adminControlStatus !== 'FORCE_CLOSED'
}

function isShopOrderableMock(shop) {
  return isShopVisibleMock(shop) && shop.businessStatus === 'OPEN'
}

function orderBlockReason(shop) {
  if (!shop) return '店铺不存在'
  if (shop.adminControlStatus === 'FORCE_CLOSED') {
    return shop.adminControlReason ? `店铺已被管理员强制关闭：${shop.adminControlReason}` : '店铺已被管理员强制关闭，暂不可用'
  }
  if (shop.businessStatus !== 'OPEN') return '店铺已打烊，暂不接单'
  return ''
}

function productWithShop(product) {
  const shop = findShop(product.shopId)
  return { ...product, shopName: shop?.shopName || '' }
}

/* ------------------------------ 店铺 / 菜品 ------------------------------ */

export function mockShopPage(params = {}) {
  const page = Math.max(1, Number(params.page) || 1)
  const size = Math.max(1, Number(params.size) || 10)
  const start = (page - 1) * size
  const visible = SHOPS.filter(isShopVisibleMock)
  return {
    records: clone(visible.slice(start, start + size)),
    total: visible.length,
    current: page,
    size,
    pages: Math.ceil(visible.length / size)
  }
}

export function mockShopDetail(shopId) {
  const shop = findShop(shopId)
  if (!shop || !isShopVisibleMock(shop)) throw fail('店铺不存在或已下线')
  return clone(shop)
}

export function mockShopProducts(shopId, params = {}) {
  const shop = findShop(shopId)
  if (!shop || !isShopVisibleMock(shop)) throw fail('店铺不存在或已下线')
  const categoryId = params.categoryId ? Number(params.categoryId) : null
  return PRODUCTS
    .filter((product) => product.shopId === Number(shopId) && product.status === 1)
    .filter((product) => !categoryId || product.categoryId === categoryId)
    .map((product) => clone(productWithShop(product)))
}

export function mockProductDetail(productId) {
  const product = findProduct(productId)
  if (!product || product.status !== 1) throw fail('菜品不存在或已下架')
  const shop = findShop(product.shopId)
  if (!shop || !isShopVisibleMock(shop)) throw fail('菜品不存在或已下架')
  return clone(productWithShop(product))
}

/* -------------------------------- AI 推荐 -------------------------------- */

function pickRecommendations(message) {
  const budgetMatch = String(message).match(/(\d+(?:\.\d+)?)\s*(?:元|块)/)
  const budget = budgetMatch ? Number(budgetMatch[1]) : 0
  const avoidSpicy = /(不要辣|不吃辣|不辣|清淡)/.test(message)
  const wantLight = /(轻食|沙拉|健康|减脂|健身)/.test(message)
  const wantDrink = /(饮|喝|可乐|柠檬|拿铁|奶茶)/.test(message)
  const wantRice = /(米饭|炒饭|盖饭|饭)/.test(message)
  const wantNoodle = /(拉面|拌面|面食|吃面)/.test(message)

  const base = PRODUCTS
    .filter((product) => product.status === 1 && product.stock > 0)
    .filter((product) => isShopOrderableMock(findShop(product.shopId)))

  let list = base
  if (budget > 0) list = list.filter((product) => Number(product.price) <= budget)
  if (avoidSpicy) list = list.filter((product) => (product.spicyLevel ?? 0) === 0 && !/辣/.test(product.name + product.description))
  if (wantDrink) list = list.filter((product) => product.categoryName === '饮品')
  else if (wantLight) list = list.filter((product) => ['沙拉', '三明治'].includes(product.categoryName))
  else if (wantNoodle) list = list.filter((product) => product.name.includes('面'))
  else if (wantRice) list = list.filter((product) => product.name.includes('饭') || product.categoryName === '主食')

  // 条件太严导致无结果时，只保留预算约束，避免助手“答不上来”
  if (!list.length && budget > 0) {
    list = base.filter((product) => Number(product.price) <= budget)
  }
  if (!list.length) list = base

  return list
    .slice()
    .sort((a, b) => (b.sales || 0) - (a.sales || 0))
    .slice(0, 4)
    .map((product) => {
      const reasons = []
      if (budget > 0) reasons.push(`¥${Number(product.price).toFixed(2)} 在预算内`)
      if (avoidSpicy) reasons.push('不辣')
      if (wantLight) reasons.push('清淡轻食')
      if (!reasons.length) reasons.push(`热销 ${product.sales} 份`)
      return clone({ ...productWithShop(product), reason: reasons.join(' · ') })
    })
}

export function mockRecommend() {
  return { products: pickRecommendations('随便推荐点什么') }
}

export function mockChat(payload = {}) {
  const message = String(payload.message || '').trim()
  const products = pickRecommendations(message)
  const reply = products.length
    ? `按「${message || '随便看看'}」给你挑了 ${products.length} 个选择，点右侧可直接加入购物车。`
    : '暂时没有完全匹配的菜品，可以先看看店里的热销款。'
  return { reply, products }
}

export function mockGenerateDescription(payload = {}) {
  const name = payload.name || '这道菜'
  return { description: `${name}选用当日新鲜食材，现点现做，口味稳定，是同学们复购率很高的选择。` }
}

/** 演示模式无历史会话：返回空数组，页面保持欢迎语 */
export function mockAiSessions() {
  return []
}

/** 演示模式无历史消息 */
export function mockAiSessionMessages() {
  return []
}

/* --------------------------------- 收藏 --------------------------------- */

function readFavorites() {
  return readJson(FAV_KEY, null) || []
}

function writeFavorites(list) {
  writeJson(FAV_KEY, list)
}

/** 演示模式预置一条店铺收藏与一条菜品收藏，便于直接看到效果 */
function ensureFavoriteSeed() {
  if (localStorage.getItem(FAV_KEY) !== null) return
  writeFavorites([
    { targetType: 'SHOP', targetId: 1 },
    { targetType: 'PRODUCT', targetId: 2 }
  ])
}

function favoriteItemView(row) {
  if (row.targetType === 'SHOP') {
    const shop = findShop(row.targetId)
    if (!shop || !isShopVisibleMock(shop)) return null
    return {
      id: row.id ?? `SHOP-${row.targetId}`,
      targetType: 'SHOP',
      targetId: shop.id,
      createTime: row.createTime || null,
      shop: clone(shop)
    }
  }
  const product = findProduct(row.targetId)
  if (!product || product.status !== 1) return null
  const shop = findShop(product.shopId)
  return {
    id: row.id ?? `PRODUCT-${row.targetId}`,
    targetType: 'PRODUCT',
    targetId: product.id,
    createTime: row.createTime || null,
    product: clone(productWithShop(product)),
    productShopName: shop?.shopName || ''
  }
}

export function mockListFavorites() {
  ensureFavoriteSeed()
  return readFavorites()
    .map(favoriteItemView)
    .filter(Boolean)
}

export function mockFavoriteIds() {
  ensureFavoriteSeed()
  const shopIds = []
  const productIds = []
  readFavorites().forEach((row) => {
    if (row.targetType === 'SHOP') shopIds.push(Number(row.targetId))
    else productIds.push(Number(row.targetId))
  })
  return { shopIds, productIds }
}

export function mockToggleFavorite(payload = {}) {
  const targetType = String(payload.targetType || '').trim().toUpperCase()
  const targetId = Number(payload.targetId)
  if (targetType !== 'SHOP' && targetType !== 'PRODUCT') throw fail('收藏类型不正确')
  if (!targetId) throw fail('收藏目标不能为空')

  if (targetType === 'SHOP') {
    const shop = findShop(targetId)
    if (!shop || !isShopVisibleMock(shop)) throw fail('店铺不存在或已下线')
  } else {
    const product = findProduct(targetId)
    if (!product || product.status !== 1) throw fail('菜品不存在或已下架')
  }

  ensureFavoriteSeed()
  const list = readFavorites()
  const index = list.findIndex((row) => row.targetType === targetType && Number(row.targetId) === targetId)
  if (index >= 0) {
    list.splice(index, 1)
    writeFavorites(list)
    return { favorited: false }
  }
  list.push({ targetType, targetId })
  writeFavorites(list)
  return { favorited: true }
}

/* -------------------------------- 购物车 -------------------------------- */

function readCarts() {
  return readJson(CART_KEY, null) || []
}

function writeCarts(carts) {
  writeJson(CART_KEY, carts)
}

function ensureCartSeed() {
  if (localStorage.getItem(CART_KEY) !== null) return
  writeCarts([
    {
      shopId: 1,
      items: [
        { itemId: 1001, productId: 1, quantity: 2 },
        { itemId: 1002, productId: 5, quantity: 1 }
      ]
    }
  ])
}

function toCartView(entry) {
  const shop = findShop(entry.shopId)
  const items = []
  let totalAmount = 0
  let totalQuantity = 0
  entry.items.forEach((raw) => {
    const product = findProduct(raw.productId)
    if (!product) return
    const subtotal = round2(product.price * raw.quantity)
    items.push({
      itemId: raw.itemId,
      productId: product.id,
      productName: product.name,
      image: product.image,
      spicyLevel: product.spicyLevel ?? 0,
      price: product.price,
      quantity: raw.quantity,
      subtotal,
      stock: product.stock,
      status: product.status
    })
    totalAmount = round2(totalAmount + subtotal)
    totalQuantity += raw.quantity
  })
  return {
    cartId: `mock-cart-${entry.shopId}`,
    shopId: entry.shopId,
    shopName: shop?.shopName || '演示店铺',
    businessStatus: shop?.businessStatus || 'OPEN',
    deliveryEnabled: Boolean(shop?.deliveryEnabled),
    pickupEnabled: Boolean(shop?.pickupEnabled),
    deliveryFee: Number(shop?.deliveryFee || 0),
    totalQuantity,
    totalAmount,
    items
  }
}

export function mockListCarts() {
  ensureCartSeed()
  return readCarts()
    .map(toCartView)
    .filter((view) => view.items.length > 0)
}

export function mockAddCartItem(payload = {}) {
  const productId = Number(payload.productId)
  const quantity = Math.max(1, Number(payload.quantity) || 1)
  const product = findProduct(productId)
  if (!product || product.status !== 1) throw fail('菜品不存在或已下架')
  const shop = findShop(product.shopId)
  const blockReason = orderBlockReason(shop)
  if (blockReason) throw fail(blockReason)

  const carts = readCarts()
  let entry = carts.find((cart) => cart.shopId === product.shopId)
  if (!entry) {
    entry = { shopId: product.shopId, items: [] }
    carts.push(entry)
  }
  const item = entry.items.find((row) => row.productId === productId)
  const nextQuantity = (item ? item.quantity : 0) + quantity
  if (nextQuantity > product.stock) {
    throw fail(`${product.name} 库存不足，当前仅剩 ${product.stock} 份`)
  }
  if (item) {
    item.quantity = nextQuantity
  } else {
    const itemId = Date.now() + entry.items.length
    entry.items.push({ itemId, productId, quantity })
  }
  writeCarts(carts)
  return clone(toCartView(entry))
}

function cartEntryByItemId(itemId) {
  const carts = readCarts()
  for (const entry of carts) {
    const item = entry.items.find((row) => row.itemId === Number(itemId))
    if (item) return { carts, entry, item }
  }
  return null
}

export function mockUpdateCartItem(itemId, quantity) {
  const found = cartEntryByItemId(itemId)
  if (!found) throw fail('购物车商品不存在，请刷新后重试')
  const product = findProduct(found.item.productId)
  if (!product || product.status !== 1) throw fail('菜品已下架，请删除后重新选择')
  const target = Math.max(1, Number(quantity) || 1)
  if (target > product.stock) throw fail(`${product.name} 库存不足，当前仅剩 ${product.stock} 份`)
  found.item.quantity = target
  writeCarts(found.carts)
  return clone(toCartView(found.entry))
}

export function mockDeleteCartItem(itemId) {
  const found = cartEntryByItemId(itemId)
  if (!found) throw fail('购物车商品不存在，请刷新后重试')
  found.entry.items = found.entry.items.filter((row) => row.itemId !== Number(itemId))
  writeCarts(found.carts)
  return clone(toCartView(found.entry))
}

/* --------------------------------- 订单 --------------------------------- */

function readOrders() {
  return readJson(ORDER_KEY, null) || []
}

function writeOrders(orders) {
  writeJson(ORDER_KEY, orders)
}

function ensureOrderSeed() {
  if (localStorage.getItem(ORDER_KEY) !== null) return
  const created = new Date(Date.now() - 26 * 60 * 60 * 1000).toISOString()
  const paid = new Date(Date.now() - 25 * 60 * 60 * 1000).toISOString()
  writeOrders([
    {
      id: 1,
      orderNo: 'A12',
      shopId: 1,
      shopName: '一食堂·家常菜',
      totalAmount: 17.0,
      deliveryFee: 0,
      payAmount: 17.0,
      deliveryType: 'PICKUP',
      address: null,
      remark: '不要餐具',
      orderStatus: 'COMPLETED',
      payStatus: 'PAID',
      createTime: created,
      payTime: paid,
      confirmTime: null,
      reviewed: false,
      items: [
        { id: 1, orderId: 1, productId: 1, productName: '蛋炒饭', productImage: '/images/products/staples/egg-fried-rice.webp', spicyLevel: 0, price: 12.0, quantity: 1, subtotal: 12.0 },
        { id: 2, orderId: 1, productId: 5, productName: '柠檬水', productImage: '/images/products/drinks/lemon-water.webp', spicyLevel: 0, price: 5.0, quantity: 1, subtotal: 5.0 }
      ]
    }
  ])
}

function nextOrderId(orders) {
  return orders.reduce((max, order) => Math.max(max, order.id), 0) + 1
}

/**
 * 分类名 -> 订单号字母前缀（与后端一致：主食A 小炒B 饮品C 汤粥D 沙拉轻食E 小吃炸物F）。
 * 演示数据里出现的其它分类（小吃/沙拉/面食/套餐/香锅/三明治）就近或兜底映射。
 */
const CATEGORY_LETTER = {
  主食: 'A',
  小炒: 'B',
  饮品: 'C',
  汤粥: 'D',
  沙拉轻食: 'E',
  小吃炸物: 'F',
  小吃: 'F',
  沙拉: 'E',
  面食: 'A',
  套餐: 'G',
  香锅: 'G',
  三明治: 'H'
}

function letterOf(categoryName, categoryId) {
  if (categoryName && CATEGORY_LETTER[categoryName]) return CATEGORY_LETTER[categoryName]
  if (categoryId != null) {
    const index = Number(categoryId) - 1
    if (index >= 0 && index < 26) return String.fromCharCode(65 + index)
  }
  return 'X'
}

/** 订单号：字母 + 当日该分类序号（按天清零，序号从 1 开始） */
function nextOrderNo(orders, letter) {
  const today = new Date().toDateString()
  const count = orders.filter(
    (order) => new Date(order.createTime).toDateString() === today && String(order.orderNo || '').startsWith(letter)
  ).length
  return `${letter}${count + 1}`
}

export function mockCreateOrder(payload = {}) {
  const shopId = Number(payload.shopId)
  const deliveryType = payload.deliveryType
  const shop = findShop(shopId)
  if (!shop) throw fail('店铺不存在')
  const blockReason = orderBlockReason(shop)
  if (blockReason) throw fail(blockReason)
  if (deliveryType !== 'DELIVERY' && deliveryType !== 'PICKUP') throw fail('请选择配送方式')
  if (deliveryType === 'DELIVERY' && !shop.deliveryEnabled) throw fail('该店铺不支持商家配送')
  if (deliveryType === 'PICKUP' && !shop.pickupEnabled) throw fail('该店铺不支持到店自取')
  const address = String(payload.address || '').trim()
  if (deliveryType === 'DELIVERY' && !address) throw fail('配送地址不能为空')

  const carts = readCarts()
  const entry = carts.find((cart) => cart.shopId === shopId)
  if (!entry || !entry.items.length) throw fail('购物车为空，请先添加菜品')

  ensureOrderSeed()
  const storedOrders = readOrders()
  const id = nextOrderId(storedOrders)

  const firstProduct = findProduct(entry.items[0].productId)
  const firstCategoryName = firstProduct ? firstProduct.categoryName : null
  const firstCategoryId = firstProduct ? firstProduct.categoryId : null

  let totalAmount = 0
  const items = entry.items.map((raw, index) => {
    const product = findProduct(raw.productId)
    if (!product || product.status !== 1) throw fail('购物车中有菜品已下架，请刷新购物车')
    if (product.stock < raw.quantity) {
      throw fail(`${product.name} 库存不足，当前仅剩 ${product.stock} 份`)
    }
    const subtotal = round2(product.price * raw.quantity)
    totalAmount = round2(totalAmount + subtotal)
    return {
      id: id * 100 + index,
      orderId: id,
      productId: product.id,
      productName: product.name,
      productImage: product.image,
      spicyLevel: product.spicyLevel ?? 0,
      price: product.price,
      quantity: raw.quantity,
      subtotal
    }
  })

  const deliveryFee = deliveryType === 'DELIVERY' ? round2(shop.deliveryFee || 0) : 0
  const order = {
    id,
    orderNo: nextOrderNo(storedOrders, letterOf(firstCategoryName, firstCategoryId)),
    shopId,
    shopName: shop.shopName,
    totalAmount,
    deliveryFee,
    payAmount: round2(totalAmount + deliveryFee),
    deliveryType,
    address: deliveryType === 'DELIVERY' ? address : null,
    remark: String(payload.remark || '').trim() || null,
    orderStatus: 'PENDING_PAYMENT',
    payStatus: 'UNPAID',
    createTime: nowIso(),
    payTime: null,
    items
  }
  storedOrders.push(order)
  writeOrders(storedOrders)
  writeCarts(carts.filter((cart) => cart.shopId !== shopId))
  return clone(order)
}

export function mockListOrders() {
  ensureOrderSeed()
  return readOrders()
    .slice()
    .sort((a, b) => new Date(b.createTime) - new Date(a.createTime) || b.id - a.id)
    .map(clone)
}

function findOrderOrFail(orderId) {
  ensureOrderSeed()
  const orders = readOrders()
  const order = orders.find((row) => row.id === Number(orderId))
  if (!order) throw fail('订单不存在')
  return { orders, order }
}

export function mockOrderDetail(orderId) {
  return clone(findOrderOrFail(orderId).order)
}

export function mockCancelOrder(orderId) {
  const { orders, order } = findOrderOrFail(orderId)
  if (order.orderStatus !== 'PENDING_PAYMENT') throw fail('仅待支付订单可以取消')
  order.orderStatus = 'CANCELLED'
  writeOrders(orders)
  return clone(order)
}

export function mockPayOrder(orderId) {
  const { orders, order } = findOrderOrFail(orderId)
  if (order.payStatus === 'PAID') throw fail('订单已支付，请勿重复支付')
  if (order.orderStatus !== 'PENDING_PAYMENT') throw fail('当前订单状态不可支付')
  order.orderStatus = 'PENDING_ACCEPT'
  order.payStatus = 'PAID'
  order.payTime = nowIso()
  writeOrders(orders)
  return clone(order)
}

/** 确认订单完成：仅已完成订单可确认，幂等 */
export function mockConfirmOrder(orderId) {
  const { orders, order } = findOrderOrFail(orderId)
  if (order.orderStatus !== 'COMPLETED') throw fail('仅已完成的订单可以确认完成')
  if (!order.confirmTime) {
    order.confirmTime = nowIso()
    writeOrders(orders)
  }
  return clone(order)
}

/** 提交评价：按菜品逐项评分，每单一次（演示模式仅记录评价状态与摘要） */
export function mockReviewOrder(orderId, payload = {}) {
  const { orders, order } = findOrderOrFail(orderId)
  if (order.orderStatus !== 'COMPLETED') throw fail('仅已完成的订单可以评价')
  if (order.reviewed) throw fail('该订单已评价，不能重复评价')
  const items = Array.isArray(payload.items) ? payload.items : []
  if (!items.length) throw fail('请至少对一个菜品评分')
  const ownedProductIds = new Set((order.items || []).map((item) => Number(item.productId)))
  const ratings = []
  for (const item of items) {
    if (!ownedProductIds.has(Number(item.productId))) throw fail('评价的菜品不属于该订单')
    const rating = Number(item.rating)
    if (!(rating >= 1 && rating <= 5)) throw fail('评分需在 1-5 之间')
    ratings.push({ productId: Number(item.productId), rating })
  }
  const content = String(payload.content || '').trim()
  if (content.length > 500) throw fail('评价内容最多 500 字')
  const images = Array.isArray(payload.images) ? payload.images.slice(0, 6) : []
  order.reviewed = true
  order.reviewItems = ratings
  order.reviewContent = content || null
  order.reviewImages = images
  order.reviewCreateTime = nowIso()
  writeOrders(orders)
  return clone(order)
}

/** 店铺评价列表（演示模式：汇总本店已评价订单，按订单聚合分页） */
export function mockShopReviews(shopId, params = {}) {
  const page = Math.max(1, Number(params.page) || 1)
  const size = Math.max(1, Number(params.size) || 10)
  const start = (page - 1) * size
  const list = readOrders()
    .filter((order) => order.shopId === Number(shopId) && order.reviewed)
    .slice()
    .sort((a, b) => new Date(b.reviewCreateTime || b.confirmTime || b.createTime) - new Date(a.reviewCreateTime || a.confirmTime || a.createTime))
    .map((order) => {
      const reviewItems = Array.isArray(order.reviewItems) ? order.reviewItems : []
      return {
        orderId: order.id,
        orderNo: order.orderNo,
        shopId: order.shopId,
        userNickname: '我',
        createTime: order.reviewCreateTime || order.confirmTime || order.createTime,
        content: order.reviewContent || null,
        images: Array.isArray(order.reviewImages) ? order.reviewImages : [],
        reply: order.reviewReply || null,
        replyTime: order.reviewReplyTime || null,
        items: (order.items || []).map((item) => {
          const rated = reviewItems.find((entry) => Number(entry.productId) === Number(item.productId))
          return { productId: item.productId, productName: item.productName, rating: rated?.rating ?? 5 }
        })
      }
    })
  return {
    records: clone(list.slice(start, start + size)),
    total: list.length,
    current: page,
    size,
    pages: Math.ceil(list.length / size)
  }
}

/** 我的评价列表（演示模式：所有本地订单都视为当前用户下单，返回已评价订单按订单聚合分页） */
export function mockMyReviews(params = {}) {
  const page = Math.max(1, Number(params.page) || 1)
  const size = Math.max(1, Number(params.size) || 10)
  const start = (page - 1) * size
  const list = readOrders()
    .filter((order) => order.reviewed)
    .slice()
    .sort((a, b) => new Date(b.reviewCreateTime || b.confirmTime || b.createTime) - new Date(a.reviewCreateTime || a.confirmTime || a.createTime))
    .map((order) => {
      const reviewItems = Array.isArray(order.reviewItems) ? order.reviewItems : []
      return {
        orderId: order.id,
        orderNo: order.orderNo,
        shopId: order.shopId,
        shopName: order.shopName || null,
        userNickname: '我',
        createTime: order.reviewCreateTime || order.confirmTime || order.createTime,
        content: order.reviewContent || null,
        images: Array.isArray(order.reviewImages) ? order.reviewImages : [],
        reply: order.reviewReply || null,
        replyTime: order.reviewReplyTime || null,
        items: (order.items || []).map((item) => {
          const rated = reviewItems.find((entry) => Number(entry.productId) === Number(item.productId))
          return { productId: item.productId, productName: item.productName, rating: rated?.rating ?? 5 }
        })
      }
    })
  return {
    records: clone(list.slice(start, start + size)),
    total: list.length,
    current: page,
    size,
    pages: Math.ceil(list.length / size)
  }
}

/** 演示模式重置：清空本地购物车与订单，便于反复演示 */
export function resetMockData() {
  localStorage.removeItem(CART_KEY)
  localStorage.removeItem(ORDER_KEY)
  localStorage.removeItem(FAV_KEY)
}