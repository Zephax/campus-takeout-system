<template>
  <div class="s-page shop-detail">
    <button type="button" class="back-link" @click="goBack">
      <el-icon><ArrowLeft /></el-icon>
      <span>返回首页</span>
    </button>

    <el-alert v-if="hint" class="hint" :title="hint" type="warning" :closable="false" show-icon />

    <el-skeleton v-if="loading" :rows="8" animated class="s-skeleton" />

    <EmptyState
      v-else-if="!shop"
      emoji="🏪"
      title="店铺不存在或已下线"
      :description="loadError || '换一家店试试吧'"
    >
      <el-button type="primary" @click="router.push('/student/home')">返回店铺列表</el-button>
    </EmptyState>

    <template v-else>
      <!-- 店铺头部 -->
      <section class="shop-hero s-card">
        <div class="sh-cover">
          <div class="sh-logo">{{ (shop.shopName || '店').slice(0, 1) }}</div>
        </div>
        <div class="sh-info">
          <div class="sh-name-line">
            <h2>{{ shop.shopName }}</h2>
            <span class="sh-status" :class="shop.businessStatus === 'OPEN' ? 'open' : 'rest'">
              <span v-if="shop.businessStatus === 'OPEN'" class="sh-dot"></span>
              {{ shop.businessStatus === 'OPEN' ? '营业中' : '已打烊' }}
            </span>
          </div>
          <p class="sh-desc">{{ shop.description || '暂无简介' }}</p>
          <div class="sh-stats">
            <span v-if="shopRating" class="sh-stat sh-rating">
              <span class="sh-star">★</span> {{ shopRating }}
              <span class="sh-stat-sub">（{{ shopReviewCount }} 条评价）</span>
            </span>
            <span v-else class="sh-stat">暂无评分</span>
            <span class="sh-stat">月售 {{ shopSales }}</span>
            <span v-if="shop.deliveryEnabled" class="sh-stat">商家配送 ¥{{ formatMoney(shop.deliveryFee) }}</span>
            <span v-if="shop.pickupEnabled" class="sh-stat">到店自取</span>
            <span class="sh-stat sh-addr">
              <el-icon><Location /></el-icon>
              {{ shop.address || '校内' }}
            </span>
          </div>
        </div>
        <el-alert
          v-if="shop.businessStatus !== 'OPEN'"
          class="closed-tip"
          title="店铺已打烊，暂不能下单，可以先看看菜单"
          type="info"
          :closable="false"
          show-icon
        />
      </section>

      <!-- 菜品浏览：左分类 + 右列表 -->
      <div class="menu-wrap s-card">
        <aside class="cat-side" aria-label="菜品分类">
          <button
            type="button"
            class="cat-btn"
            :class="{ active: activeCategory === 'all' }"
            @click="activeCategory = 'all'"
          >
            <span class="cat-emoji">🍽️</span>
            <span>全部</span>
          </button>
          <button
            v-for="category in categories"
            :key="category.id"
            type="button"
            class="cat-btn"
            :class="{ active: activeCategory === String(category.id) }"
            @click="activeCategory = String(category.id)"
          >
            <span class="cat-emoji">{{ category.icon }}</span>
            <span>{{ category.name }}</span>
          </button>
        </aside>

        <div class="menu-main">
          <div class="menu-head">
            <h3>点餐</h3>
            <span class="menu-count">共 {{ visibleProducts.length }} 道菜品</span>
          </div>

          <EmptyState v-if="!visibleProducts.length" emoji="🍽️" title="该分类暂无在售菜品" description="看看其他分类吧" />

          <div v-else class="product-list">
            <div v-for="product in visibleProducts" :key="product.id" class="product-item">
              <div class="thumb" @click="openDetail(product)">
                <el-image v-if="product.image" :src="product.image" fit="cover" lazy class="thumb-img">
                  <template #error>
                    <span class="thumb-text">{{ (product.name || '?').slice(0, 1) }}</span>
                  </template>
                </el-image>
                <span v-else class="thumb-text">{{ (product.name || '?').slice(0, 1) }}</span>
              </div>

              <div class="info">
                <div class="name" @click="openDetail(product)">
                  <span class="name-text">{{ product.name }}</span>
                  <span v-if="product.spicyLevel > 0" class="spicy" :class="'lv' + product.spicyLevel">
                    {{ spicyOf(product.spicyLevel).label }}
                  </span>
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
                <div class="price"><span class="yen">¥</span><span class="mono">{{ formatMoney(product.price) }}</span></div>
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
                    :title="canOrder ? '加入购物车' : '店铺已打烊'"
                    @click="handleAdd(product)"
                  >
                    <el-icon v-if="addingId !== product.id"><Plus /></el-icon>
                  </el-button>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <CartBar
        v-if="cart && cart.totalQuantity"
        :quantity="cart.totalQuantity"
        :amount="cart.totalAmount"
        :tip="cartTip"
        @checkout="goCart"
      />
    </template>

    <el-dialog v-model="detailVisible" :title="currentProduct?.name || '菜品详情'" width="440px">
      <template v-if="currentProduct">
        <div class="dialog-cover">
          <el-image v-if="currentProduct.image" :src="currentProduct.image" fit="cover" class="dialog-img">
            <template #error>
              <span class="thumb-text">{{ (currentProduct.name || '?').slice(0, 1) }}</span>
            </template>
          </el-image>
          <span v-else class="thumb-text">{{ (currentProduct.name || '?').slice(0, 1) }}</span>
        </div>
        <div class="dialog-price">
          <span class="yen">¥</span><span class="mono">{{ formatMoney(currentProduct.price) }}</span>
          <span v-if="currentProduct.spicyLevel > 0" class="spicy" :class="'lv' + currentProduct.spicyLevel">
            {{ spicyOf(currentProduct.spicyLevel).label }}
          </span>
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
import { ArrowLeft, Location, Plus } from '@element-plus/icons-vue'
import EmptyState from '@/components/student/EmptyState.vue'
import CartBar from '@/components/student/CartBar.vue'
import { getShopDetail, getShopProducts } from '@/api/shop'
import { addCartItem, getCart } from '@/api/cart'
import { apiStatus } from '@/api/mock'
import { isDemoMode } from '@/utils/demo'
import { formatMoney } from '@/utils/format'
import { categoryNameOf, categoryIconOf } from '@/utils/category'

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
      const name = categoryNameOf(product)
      map.set(id, { id, name, icon: categoryIconOf(name) })
    }
  })
  return [...map.values()]
})

const visibleProducts = computed(() => {
  if (activeCategory.value === 'all') return products.value
  return products.value.filter((product) => String(product.categoryId ?? 0) === activeCategory.value)
})

/* —— 店铺评分 / 月售：由真实菜品评分与销量聚合 —— */
const shopRating = computed(() => {
  const list = products.value.filter((p) => p.reviewCount)
  if (!list.length) return ''
  const total = list.reduce((sum, p) => sum + Number(p.reviewCount || 0), 0)
  const weighted = list.reduce((sum, p) => sum + Number(p.avgRating || 0) * Number(p.reviewCount || 0), 0)
  return total ? (weighted / total).toFixed(1) : ''
})

const shopReviewCount = computed(() =>
  products.value.reduce((sum, p) => sum + Number(p.reviewCount || 0), 0)
)

const shopSales = computed(() =>
  products.value.reduce((sum, p) => sum + Number(p.sales || 0), 0)
)

const cartTip = computed(() => {
  if (!shop.value) return '金额以后端结算为准'
  if (shop.value.businessStatus !== 'OPEN') return '店铺已打烊，暂不能下单'
  if (shop.value.deliveryEnabled) {
    return `另需配送费 ¥${formatMoney(shop.value.deliveryFee)} · 可选配送或自取`
  }
  return '仅支持到店自取'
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
    window.dispatchEvent(new Event('cart-updated'))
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
.back-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  margin-bottom: 14px;
  padding: 6px 12px 6px 8px;
  border: 1px solid var(--s-border);
  border-radius: 999px;
  background: var(--s-bg-card);
  color: var(--s-text-secondary);
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s ease;
}
.back-link:hover {
  color: var(--s-orange);
  border-color: #ffcf8a;
  background: var(--s-bg-cream);
}
.hint {
  margin-bottom: 14px;
}

/* —— 店铺头部 —— */
.shop-hero {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  padding: 20px;
  align-items: center;
}
.sh-cover {
  flex-shrink: 0;
}
.sh-logo {
  width: 68px;
  height: 68px;
  border-radius: 18px;
  background: linear-gradient(135deg, var(--warm-gold, #ffb547), var(--warm-orange, #f97316));
  color: #fff;
  font-size: 30px;
  font-weight: 800;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 8px 18px rgba(249, 115, 22, 0.3);
}
.sh-info {
  flex: 1;
  min-width: 0;
}
.sh-name-line {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}
.sh-name-line h2 {
  margin: 0;
  font-size: 22px;
  color: var(--s-text-primary);
}
.sh-status {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 2px 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 600;
}
.sh-status.open {
  color: #2f9e44;
  background: #e9f7ec;
}
.sh-status.rest {
  color: var(--s-text-secondary);
  background: #f1f1ee;
}
.sh-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #2f9e44;
}
.sh-desc {
  margin: 6px 0 10px;
  color: var(--s-text-secondary);
  font-size: 13px;
}
.sh-stats {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px 16px;
  font-size: 13px;
  color: var(--s-text-secondary);
}
.sh-stat {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.sh-rating {
  color: var(--s-orange);
  font-weight: 700;
}
.sh-star {
  color: #ffb020;
}
.sh-stat-sub {
  color: var(--s-text-muted);
  font-weight: 400;
}
.closed-tip {
  flex-basis: 100%;
  margin-top: 4px;
}

/* —— 菜单主体：左分类 + 右列表 —— */
.menu-wrap {
  display: flex;
  gap: 0;
  margin-top: 16px;
  margin-bottom: 88px;
  overflow: hidden;
}
.cat-side {
  flex: 0 0 156px;
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 14px 10px;
  background: #fdfbf7;
  border-right: 1px solid var(--s-border);
}
.cat-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 11px 12px;
  border: none;
  border-radius: 10px;
  background: transparent;
  color: var(--s-text-primary);
  font-size: 14px;
  text-align: left;
  cursor: pointer;
  transition: all 0.2s ease;
  white-space: nowrap;
}
.cat-btn:hover {
  background: var(--s-bg-cream);
  color: var(--s-caramel);
}
.cat-btn.active {
  background: linear-gradient(135deg, var(--warm-gold, #ffb547), var(--warm-orange, #f97316));
  color: #5a2d12;
  font-weight: 700;
  box-shadow: 0 4px 12px rgba(249, 115, 22, 0.24);
}
.cat-emoji {
  font-size: 16px;
  line-height: 1;
}
.menu-main {
  flex: 1;
  min-width: 0;
  padding: 16px 18px;
}
.menu-head {
  display: flex;
  align-items: baseline;
  gap: 10px;
  margin-bottom: 10px;
}
.menu-head h3 {
  margin: 0;
  font-size: 17px;
  font-weight: 800;
}
.menu-count {
  color: var(--s-text-secondary);
  font-size: 12px;
}
.product-list {
  display: flex;
  flex-direction: column;
}
.product-item {
  display: flex;
  gap: 14px;
  padding: 14px 10px;
  border-radius: 12px;
  border-bottom: 1px solid #f4efe6;
  transition: background 0.2s ease, box-shadow 0.2s ease;
}
.product-item:hover {
  background: #fffaf2;
  border-bottom-color: transparent;
  box-shadow: inset 0 0 0 1px #ffe3ad;
}
.product-item:last-child {
  border-bottom: none;
}
.thumb {
  width: 84px;
  height: 84px;
  border-radius: 12px;
  background: linear-gradient(135deg, #fff6e3, #ffe9c7);
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  cursor: pointer;
  flex-shrink: 0;
  aspect-ratio: 1 / 1;
}
.thumb-img {
  width: 100%;
  height: 100%;
}
.thumb-text {
  font-size: 30px;
  font-weight: 800;
  color: #e8a13a;
  opacity: 0.85;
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
  font-weight: 700;
  cursor: pointer;
}
.name:hover .name-text {
  color: var(--s-orange);
}
.spicy {
  flex-shrink: 0;
  padding: 1px 8px;
  border-radius: 6px;
  font-size: 11px;
  font-weight: 600;
}
.spicy.lv1 {
  color: #2f9e44;
  background: #e9f7ec;
}
.spicy.lv2 {
  color: #d97706;
  background: #fef3e2;
}
.spicy.lv3 {
  color: #dc2626;
  background: #fdecec;
}
.desc {
  margin: 4px 0;
  color: var(--s-text-secondary);
  font-size: 12px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.meta-line {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
  font-size: 12px;
  color: var(--s-text-secondary);
}
.rating {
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
  color: var(--s-orange);
  font-weight: 700;
  font-size: 13px;
}
.rate-count {
  color: var(--s-text-muted);
  font-size: 12px;
}
.buy {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  justify-content: space-between;
  gap: 8px;
  margin-left: auto;
  flex-shrink: 0;
}
.price {
  color: var(--s-price);
  font-weight: 800;
  font-size: 18px;
  line-height: 1;
}
.yen {
  font-size: 12px;
  margin-right: 1px;
}
.stepper {
  display: flex;
  align-items: center;
  gap: 8px;
}

/* —— 弹出层菜品详情 —— */
.dialog-cover {
  width: 100%;
  aspect-ratio: 16 / 9;
  border-radius: 12px;
  background: linear-gradient(135deg, #fff6e3, #ffe9c7);
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  margin-bottom: 14px;
}
.dialog-img {
  width: 100%;
  height: 100%;
}
.dialog-price {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--s-price);
  font-size: 22px;
  font-weight: 800;
}
.dialog-desc {
  color: var(--s-text-regular, #555);
  line-height: 1.6;
  margin: 10px 0 0;
}
.dialog-rating {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  margin: 10px 0 0;
}
.dialog-meta {
  color: var(--s-text-secondary);
  font-size: 12px;
  margin: 6px 0 0;
}

/* —— 响应式 —— */
@media (max-width: 768px) {
  .menu-wrap {
    flex-direction: column;
  }
  .cat-side {
    flex: none;
    flex-direction: row;
    overflow-x: auto;
    padding: 10px;
    border-right: none;
    border-bottom: 1px solid var(--s-border);
  }
  .cat-btn {
    flex-shrink: 0;
    padding: 8px 14px;
    border-radius: 999px;
  }
  .menu-main {
    padding: 12px;
  }
  .thumb {
    width: 72px;
    height: 72px;
  }
  .product-item {
    flex-wrap: wrap;
  }
  .buy {
    flex-direction: row;
    align-items: center;
    width: 100%;
    margin-left: 86px;
  }
}
</style>
