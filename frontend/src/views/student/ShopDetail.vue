<template>
  <div class="page-container shop-detail">
    <el-page-header content="店铺详情" @back="goBack" />

    <el-alert v-if="hint" class="hint" :title="hint" type="warning" :closable="false" show-icon />

    <el-skeleton v-if="loading" :rows="8" animated class="skeleton" />

    <el-result
      v-else-if="!shop"
      icon="warning"
      title="店铺不存在或已下线"
      :sub-title="loadError || '换一家店试试吧'"
    >
      <template #extra>
        <el-button type="primary" @click="router.push('/student/home')">返回店铺列表</el-button>
      </template>
    </el-result>

    <template v-else>
      <el-card class="shop-header tech-card" shadow="never">
        <div class="header-main">
          <div class="logo">{{ (shop.shopName || '店').slice(0, 1) }}</div>
          <div class="meta">
            <div class="name-line">
              <h2>{{ shop.shopName }}</h2>
              <el-tag size="small" :type="shop.businessStatus === 'OPEN' ? 'success' : 'info'">
                {{ shop.businessStatus === 'OPEN' ? '营业中' : '休息中' }}
              </el-tag>
            </div>
            <p class="desc">{{ shop.description || '暂无简介' }}</p>
            <div class="tags">
              <el-tag v-if="shop.deliveryEnabled" size="small" effect="plain">
                商家配送 ¥{{ formatMoney(shop.deliveryFee) }}
              </el-tag>
              <el-tag v-if="shop.pickupEnabled" size="small" effect="plain" type="success">到店自取</el-tag>
              <span class="address">
                <el-icon><Location /></el-icon>
                {{ shop.address || '校内' }}
              </span>
            </div>
          </div>
        </div>
        <el-alert
          v-if="shop.businessStatus !== 'OPEN'"
          class="closed-tip"
          title="店铺休息中，暂不能下单，可以先看看菜单"
          type="info"
          :closable="false"
          show-icon
        />
      </el-card>

      <el-card class="menu tech-card" shadow="never">
        <el-tabs v-model="activeCategory">
          <el-tab-pane label="全部" name="all" />
          <el-tab-pane v-for="category in categories" :key="category.id" :label="category.name" :name="String(category.id)" />
        </el-tabs>

        <el-empty v-if="!visibleProducts.length" description="该分类暂无在售菜品" />

        <div v-else class="product-list">
          <div v-for="product in visibleProducts" :key="product.id" class="product-item">
            <div class="thumb" @click="openDetail(product)">
              <el-image v-if="product.image" :src="product.image" fit="cover" class="thumb-img">
                <template #error>
                  <span class="thumb-text">{{ (product.name || '?').slice(0, 1) }}</span>
                </template>
              </el-image>
              <span v-else class="thumb-text">{{ (product.name || '?').slice(0, 1) }}</span>
            </div>

            <div class="info">
              <div class="name" @click="openDetail(product)">
                {{ product.name }}
                <el-tag v-if="product.spicyLevel > 0" size="small" :type="spicyOf(product.spicyLevel).type" effect="plain">
                  {{ spicyOf(product.spicyLevel).label }}
                </el-tag>
              </div>
              <div class="desc">{{ product.description || '暂无描述' }}</div>
              <div class="meta-line">
                <span v-if="product.reviewCount" class="rating">
                  <span class="star">★</span>
                  <span class="rate-score mono">{{ Number(product.avgRating).toFixed(1) }}</span>
                  <span class="rate-count">{{ product.reviewCount }} 条评价</span>
                </span>
                <span class="sales">月售 {{ product.sales || 0 }} · 库存 {{ product.stock ?? 0 }}</span>
              </div>
            </div>

            <div class="buy">
              <div class="price mono">¥{{ formatMoney(product.price) }}</div>
              <div class="stepper">
                <el-input-number
                  v-model="quantities[product.id]"
                  size="small"
                  :min="1"
                  :max="Math.min(product.stock || 1, 99)"
                  :disabled="!canOrder || (product.stock || 0) < 1"
                />
                <el-button
                  type="primary"
                  size="small"
                  circle
                  :loading="addingId === product.id"
                  :disabled="!canOrder || (product.stock || 0) < 1"
                  title="加入购物车"
                  @click="handleAdd(product)"
                >
                  <el-icon><Plus /></el-icon>
                </el-button>
              </div>
            </div>
          </div>
        </div>
      </el-card>

      <div v-if="cart && cart.totalQuantity" class="cart-bar">
        <div class="cart-info">
          <el-icon><ShoppingCart /></el-icon>
          <span>已选 {{ cart.totalQuantity }} 件</span>
          <span class="amount mono">¥{{ formatMoney(cart.totalAmount) }}</span>
        </div>
        <el-button type="primary" @click="goCart">去结算</el-button>
      </div>
    </template>

    <el-dialog v-model="detailVisible" :title="currentProduct?.name || '菜品详情'" width="420px">
      <template v-if="currentProduct">
        <div class="dialog-price mono">
          ¥{{ formatMoney(currentProduct.price) }}
          <el-tag
            v-if="currentProduct.spicyLevel > 0"
            size="small"
            :type="spicyOf(currentProduct.spicyLevel).type"
            effect="plain"
            class="dialog-spicy"
          >
            {{ spicyOf(currentProduct.spicyLevel).label }}
          </el-tag>
        </div>
        <p class="dialog-desc">{{ currentProduct.description || '暂无描述' }}</p>
        <p v-if="currentProduct.reviewCount" class="dialog-rating">
          <span class="star">★</span>
          <span class="rate-score mono">{{ Number(currentProduct.avgRating).toFixed(1) }}</span>
          <span class="rate-count">{{ currentProduct.reviewCount }} 条评价</span>
        </p>
        <p class="dialog-meta">
          月售 {{ currentProduct.sales || 0 }} · 库存 {{ currentProduct.stock ?? 0 }}
        </p>
      </template>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
        <el-button
          type="primary"
          :loading="addingId === currentProduct?.id"
          :disabled="!canOrder || !currentProduct || (currentProduct.stock || 0) < 1"
          @click="handleAdd(currentProduct)"
        >
          加入购物车
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Location, Plus, ShoppingCart } from '@element-plus/icons-vue'
import { getShopDetail, getShopProducts } from '@/api/shop'
import { addCartItem, getCart } from '@/api/cart'
import { apiStatus } from '@/api/mock'
import { isDemoMode } from '@/utils/demo'
import { formatMoney } from '@/utils/format'

/**
 * 后端暂未提供分类接口，菜品只带 categoryId。
 * 这里优先使用菜品自带的 categoryName（演示数据），真实接口用种子分类名兜底。
 */
const CATEGORY_NAME_HINTS = { 1: '主食', 2: '小炒', 3: '饮品' }

const SPICY_LEVELS = [
  { value: 0, label: '不辣', type: 'info' },
  { value: 1, label: '微辣', type: 'success' },
  { value: 2, label: '中辣', type: 'warning' },
  { value: 3, label: '超辣', type: 'danger' }
]

function spicyOf(level) {
  return SPICY_LEVELS.find((item) => item.value === Number(level)) || SPICY_LEVELS[0]
}

const route = useRoute()
const router = useRouter()

const shop = ref(null)
const products = ref([])
const loading = ref(true)
const loadError = ref('')
const activeCategory = ref('all')
const quantities = reactive({})
const addingId = ref(0)
const cart = ref(null)
const detailVisible = ref(false)
const currentProduct = ref(null)

const shopId = computed(() => route.params.id)

const hint = computed(() => {
  if (isDemoMode()) return '演示模式：店铺与菜品为本地假数据，加入购物车仅保存在浏览器'
  if (apiStatus.degraded) return `后端接口暂不可用（${apiStatus.reason}），已降级为演示数据`
  return ''
})

const canOrder = computed(() => shop.value?.businessStatus === 'OPEN')

const categories = computed(() => {
  const map = new Map()
  products.value.forEach((product) => {
    const id = product.categoryId ?? 0
    if (!map.has(id)) {
      map.set(id, {
        id,
        name: product.categoryName || CATEGORY_NAME_HINTS[id] || '其他'
      })
    }
  })
  return [...map.values()]
})

const visibleProducts = computed(() => {
  if (activeCategory.value === 'all') return products.value
  return products.value.filter((product) => String(product.categoryId ?? 0) === activeCategory.value)
})

async function loadData() {
  loading.value = true
  loadError.value = ''
  try {
    const [shopData, productData] = await Promise.all([
      getShopDetail(shopId.value),
      getShopProducts(shopId.value)
    ])
    shop.value = shopData || null
    products.value = Array.isArray(productData) ? productData : productData?.records || []
    products.value.forEach((product) => {
      quantities[product.id] = 1
    })
    activeCategory.value = 'all'
  } catch (error) {
    shop.value = null
    products.value = []
    loadError.value = error?.message || '店铺信息加载失败'
  } finally {
    loading.value = false
  }
  loadCart()
}

async function loadCart() {
  try {
    const carts = await getCart()
    cart.value =
      (carts || []).find((item) => Number(item.shopId) === Number(shopId.value)) || null
  } catch (error) {
    cart.value = null
  }
}

async function handleAdd(product) {
  if (!product || !canOrder.value) return
  addingId.value = product.id
  try {
    const view = await addCartItem({
      productId: product.id,
      quantity: quantities[product.id] || 1
    })
    cart.value = view
    quantities[product.id] = 1
    detailVisible.value = false
    ElMessage.success(`已加入购物车：${product.name}`)
  } catch (error) {
    // 业务错误提示已由 request.js（真实接口）或 mock 层（演示模式）给出
  } finally {
    addingId.value = 0
  }
}

function openDetail(product) {
  currentProduct.value = product
  detailVisible.value = true
}

function goCart() {
  router.push({ path: '/student/cart', query: { shopId: String(shopId.value) } })
}

function goBack() {
  router.push('/student/home')
}

watch(shopId, () => {
  activeCategory.value = 'all'
  loadData()
})

onMounted(loadData)
</script>

<style scoped>
.hint {
  margin-top: 12px;
}
.skeleton {
  margin-top: 12px;
  padding: 16px;
  background: #fff;
  border-radius: 14px;
}
.shop-header {
  position: relative;
  margin-top: 12px;
}
.header-main {
  display: flex;
  gap: 16px;
}
.logo {
  width: 64px;
  height: 64px;
  border-radius: 14px;
  background: var(--grad-brand);
  color: #fff;
  font-size: 28px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  box-shadow: 0 6px 16px rgba(255, 138, 0, 0.3);
}
.meta {
  min-width: 0;
}
.name-line {
  display: flex;
  align-items: center;
  gap: 10px;
}
.name-line h2 {
  margin: 0;
  font-size: 20px;
  color: var(--text-primary);
}
.desc {
  margin: 6px 0 10px;
  color: var(--text-secondary);
  font-size: 13px;
}
.tags {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.address {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: var(--text-regular);
  font-size: 12px;
}
.closed-tip {
  margin-top: 16px;
}
.menu {
  margin-top: 16px;
  margin-bottom: 80px;
}
/* 分类页签：胶囊化，选中态浅黄底橙字 */
.menu :deep(.el-tabs__header) {
  margin-bottom: 14px;
}
.menu :deep(.el-tabs__nav-wrap::after) {
  display: none;
}
.menu :deep(.el-tabs__active-bar) {
  display: none;
}
.menu :deep(.el-tabs__item) {
  height: 34px;
  line-height: 34px;
  padding: 0 16px;
  margin-right: 8px;
  border-radius: 999px;
  background: #f6f4f0;
  color: var(--text-regular);
  font-size: 13px;
  transition: all 0.2s ease;
}
.menu :deep(.el-tabs__item:hover) {
  color: var(--brand-primary);
}
.menu :deep(.el-tabs__item.is-active) {
  background: var(--side-active-bg);
  color: var(--brand-primary);
  font-weight: 600;
  box-shadow: 0 0 0 1px #ffd8a8 inset;
}
.product-list {
  display: flex;
  flex-direction: column;
}
.product-item {
  display: flex;
  gap: 14px;
  padding: 14px 12px;
  border-radius: 12px;
  border-bottom: 1px solid #f2f3f5;
  transition: background 0.2s ease, box-shadow 0.2s ease;
}
.product-item:hover {
  background: #fffaf2;
  box-shadow:
    0 0 0 1px #ffd8a8 inset,
    0 6px 16px rgba(255, 122, 0, 0.08);
  border-bottom-color: transparent;
}
.product-item:last-child {
  border-bottom: none;
}
.thumb {
  width: 72px;
  height: 72px;
  border-radius: 8px;
  background: #f0f2f5;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  cursor: pointer;
  flex-shrink: 0;
}
.thumb-img {
  width: 100%;
  height: 100%;
}
.thumb-text {
  font-size: 26px;
  color: #a8abb2;
}
.info {
  flex: 1;
  min-width: 0;
}
.name {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  font-size: 15px;
  font-weight: 600;
  cursor: pointer;
}
.name:hover {
  color: var(--brand-primary);
}
.desc {
  margin: 4px 0;
  color: #909399;
  font-size: 12px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.sales {
  color: var(--brand-primary-strong);
  font-size: 12px;
}
.meta-line {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}
.rating,
.dialog-rating {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.star {
  color: #ffb020;
  font-size: 13px;
  line-height: 1;
}
.rate-score {
  color: var(--brand-primary);
  font-weight: 700;
  font-size: 13px;
}
.rate-count {
  color: var(--text-secondary);
  font-size: 12px;
}
.dialog-rating {
  margin: 2px 0 6px;
}
.buy {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  justify-content: space-between;
  gap: 8px;
  margin-left: auto;
}
.price {
  color: var(--brand-price);
  font-weight: 600;
  font-size: 16px;
}
.stepper {
  display: flex;
  align-items: center;
  gap: 8px;
}
.cart-bar {
  position: sticky;
  bottom: 0;
  z-index: 10;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 20px;
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border-radius: 14px;
  border: 1px solid #ffe3c2;
  box-shadow: 0 -2px 16px rgba(255, 122, 0, 0.12);
}
.cart-info {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #606266;
}
.amount {
  color: var(--brand-price);
  font-size: 18px;
  font-weight: 600;
}
.dialog-price {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--brand-price);
  font-size: 22px;
  font-weight: 600;
}
.dialog-spicy {
  flex-shrink: 0;
}
.dialog-desc {
  color: #606266;
  line-height: 1.6;
}
.dialog-meta {
  color: #909399;
  font-size: 12px;
}
</style>