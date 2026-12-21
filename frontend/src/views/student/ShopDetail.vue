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
            <button
              type="button"
              class="sh-fav"
              :class="{ active: shopFavorited, busy: favBusy }"
              :aria-label="shopFavorited ? '取消收藏' : '收藏店铺'"
              @click="toggleShopFav"
            >
              <el-icon><component :is="shopFavorited ? 'StarFilled' : 'Star'" /></el-icon>
              <span>{{ shopFavorited ? '已收藏' : '收藏' }}</span>
            </button>
            <button type="button" class="sh-fav sh-report" :aria-label="'举报店铺'" @click="openReport">
              <el-icon><Warning /></el-icon>
              <span>举报</span>
            </button>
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

      <!-- 顾客评价 -->
      <section class="reviews-wrap s-card">
        <div class="reviews-head">
          <h3>顾客评价</h3>
          <span v-if="reviewTotal" class="reviews-count">共 {{ reviewTotal }} 条</span>
        </div>

        <div v-if="reviewsLoading" class="reviews-loading">评价加载中…</div>

        <EmptyState
          v-else-if="!reviews.length"
          emoji="💬"
          title="还没有评价"
          description="下单并评价后，这里会展示大家的评价"
        />

        <div v-else class="review-list">
          <div v-for="review in reviews" :key="review.orderId" class="review-item">
            <div class="review-top">
              <span class="review-user">{{ review.userNickname || '匿名用户' }}</span>
              <span class="review-stars" aria-hidden="true">
                <span v-for="n in 5" :key="n" class="review-star" :class="{ on: n <= reviewAvg(review) }">★</span>
              </span>
              <span class="review-time">{{ formatDateTime(review.createTime) }}</span>
            </div>
            <div class="review-items">
              <span v-for="item in review.items" :key="item.productId" class="review-item-tag">
                {{ item.productName }} <span class="mono">{{ item.rating }}分</span>
              </span>
            </div>
            <p v-if="review.content" class="review-content">{{ review.content }}</p>
            <div v-if="review.images && review.images.length" class="review-images">
              <el-image
                v-for="(img, idx) in review.images"
                :key="idx"
                :src="img"
                fit="cover"
                class="review-img"
                :preview-src-list="review.images"
                :initial-index="idx"
                preview-teleported
              >
                <template #error><span class="review-img-error">加载失败</span></template>
              </el-image>
            </div>
            <div v-if="review.reply" class="review-reply">
              <span class="reply-label">商家回复</span>
              <span class="reply-text">{{ review.reply }}</span>
              <span class="reply-time">{{ formatDateTime(review.replyTime) }}</span>
            </div>
          </div>
        </div>

        <div v-if="reviews.length < reviewTotal" class="reviews-more">
          <el-button size="small" text type="primary" :loading="reviewsLoadingMore" @click="loadMoreReviews">
            加载更多
          </el-button>
        </div>
      </section>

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

    <el-dialog v-model="reportVisible" title="举报店铺" width="480px">
      <div class="report-shop">{{ shop?.shopName || '' }}</div>
      <div class="report-tip">举报类型（必选）</div>
      <el-radio-group v-model="reportForm.type" class="report-types">
        <el-radio-button v-for="(text, key) in REPORT_TYPE_TEXT" :key="key" :value="key">
          {{ text }}
        </el-radio-button>
      </el-radio-group>
      <div class="report-tip">举报原因（必填）</div>
      <el-input
        v-model="reportForm.reason"
        type="textarea"
        :rows="4"
        maxlength="500"
        show-word-limit
        placeholder="请描述你遇到的问题，便于管理员核实处理"
      />
      <div class="report-tip">上传凭证（选填，最多 6 张）</div>
      <div class="img-grid">
        <div v-for="(img, idx) in reportForm.images" :key="idx" class="img-cell">
          <el-image :src="img" fit="cover" class="img-preview">
            <template #error><span class="img-error">加载失败</span></template>
          </el-image>
          <el-button class="img-remove" link type="danger" size="small" @click="removeReportImage(idx)">
            <el-icon><Delete /></el-icon>
          </el-button>
        </div>
        <el-upload
          v-if="reportForm.images.length < 6"
          class="img-uploader"
          accept="image/jpeg,image/png,image/webp,image/gif"
          :auto-upload="false"
          :show-file-list="false"
          :disabled="imageUploading"
          :on-change="handleReportImage"
        >
          <div class="img-uploader-inner">
            <el-icon v-if="imageUploading" class="is-loading"><Loading /></el-icon>
            <el-icon v-else><Plus /></el-icon>
            <div class="uploader-text">{{ imageUploading ? '处理中…' : '添加图片' }}</div>
          </div>
        </el-upload>
      </div>
      <template #footer>
        <el-button :disabled="reportSubmitting" @click="reportVisible = false">取消</el-button>
        <el-button type="primary" :loading="reportSubmitting" @click="submitReport">提交举报</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft, Delete, Loading, Location, Plus, Warning } from '@element-plus/icons-vue'
import EmptyState from '@/components/student/EmptyState.vue'
import CartBar from '@/components/student/CartBar.vue'
import { getShopDetail, getShopProducts, getShopReviews } from '@/api/shop'
import { addCartItem, getCart } from '@/api/cart'
import { getFavoriteIds, toggleFavorite } from '@/api/favorite'
import { submitShopReport, REPORT_TYPE_TEXT } from '@/api/report'
import { apiStatus } from '@/api/mock'
import { isDemoMode } from '@/utils/demo'
import { formatMoney, formatDateTime } from '@/utils/format'
import { compressImage, validateImageFile } from '@/utils/image'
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
const shopFavorited = ref(false)
const favBusy = ref(false)

/* —— 店铺举报 —— */
const reportVisible = ref(false)
const reportSubmitting = ref(false)
const imageUploading = ref(false)
const reportForm = reactive({ type: 'FOOD_SAFETY', reason: '', images: [] })

/* —— 店铺评价 —— */
const reviews = ref([])
const reviewsLoading = ref(false)
const reviewsLoadingMore = ref(false)
const reviewTotal = ref(0)
const reviewPage = ref(1)
const reviewPageSize = 5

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
  loadReviews()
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

function reviewAvg(review) {
  const items = Array.isArray(review.items) ? review.items : []
  if (!items.length) return 0
  const total = items.reduce((sum, item) => sum + Number(item.rating || 0), 0)
  return Math.round(total / items.length)
}

async function loadReviews() {
  reviewsLoading.value = true
  try {
    const data = await getShopReviews(shopId.value, { page: 1, size: reviewPageSize })
    const records = Array.isArray(data?.records) ? data.records : []
    reviews.value = records
    reviewTotal.value = Number(data?.total || records.length)
    reviewPage.value = 1
  } catch (error) {
    reviews.value = []
    reviewTotal.value = 0
  } finally {
    reviewsLoading.value = false
  }
}

async function loadMoreReviews() {
  if (reviewsLoadingMore.value) return
  reviewsLoadingMore.value = true
  try {
    const nextPage = reviewPage.value + 1
    const data = await getShopReviews(shopId.value, { page: nextPage, size: reviewPageSize })
    const records = Array.isArray(data?.records) ? data.records : []
    reviews.value = reviews.value.concat(records)
    reviewPage.value = nextPage
    reviewTotal.value = Number(data?.total ?? reviewTotal.value)
  } catch (error) {
    // 加载失败保持当前列表，错误提示由 request.js / mock 层给出
  } finally {
    reviewsLoadingMore.value = false
  }
}

async function loadFavoriteState() {
  try {
    const data = await getFavoriteIds()
    const ids = Array.isArray(data?.shopIds) ? data.shopIds.map(Number) : []
    shopFavorited.value = ids.includes(Number(shopId.value))
  } catch (error) {
    shopFavorited.value = false
  }
}

async function toggleShopFav() {
  if (favBusy.value || !shop.value) return
  favBusy.value = true
  try {
    const res = await toggleFavorite({ targetType: 'SHOP', targetId: Number(shopId.value) })
    shopFavorited.value = Boolean(res?.favorited)
    ElMessage.success(res?.favorited ? '已收藏店铺' : '已取消收藏')
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  } finally {
    favBusy.value = false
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

/* —— 店铺举报 —— */
function openReport() {
  if (!shop.value) return
  reportForm.type = 'FOOD_SAFETY'
  reportForm.reason = ''
  reportForm.images = []
  reportVisible.value = true
}

async function handleReportImage(uploadFile) {
  const file = uploadFile?.raw
  const message = validateImageFile(file)
  if (message) {
    ElMessage.error(message)
    return
  }
  imageUploading.value = true
  try {
    const dataUrl = await compressImage(file, 800, 0.8)
    reportForm.images.push(dataUrl)
  } catch (error) {
    ElMessage.error(error?.message || '图片处理失败，请换一张图片')
  } finally {
    imageUploading.value = false
  }
}

function removeReportImage(index) {
  reportForm.images.splice(index, 1)
}

async function submitReport() {
  if (!reportForm.type) {
    ElMessage.warning('请选择举报类型')
    return
  }
  if (!reportForm.reason.trim()) {
    ElMessage.warning('请填写举报原因')
    return
  }
  reportSubmitting.value = true
  try {
    await submitShopReport(shopId.value, {
      type: reportForm.type,
      reason: reportForm.reason,
      images: reportForm.images
    })
    reportVisible.value = false
    ElMessage.success('举报已提交，管理员会尽快核实处理')
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  } finally {
    reportSubmitting.value = false
  }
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
  loadFavoriteState()
})

onMounted(() => {
  loadData()
  loadFavoriteState()
})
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
.sh-fav {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 5px 12px;
  border: 1px solid var(--s-border);
  border-radius: 999px;
  background: var(--s-bg-card);
  color: var(--s-text-secondary);
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s ease;
}
.sh-fav:hover {
  color: var(--s-orange);
  border-color: #ffcf8a;
  background: var(--s-bg-cream);
}
.sh-fav.active {
  color: #f5a623;
  border-color: #ffe0a3;
  background: #fff7e8;
}
.sh-fav.busy {
  pointer-events: none;
  opacity: 0.6;
}
.sh-report:hover {
  color: #dc2626;
  border-color: #f6c6c6;
  background: #fdecec;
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

/* —— 顾客评价 —— */
.reviews-wrap {
  margin-top: 16px;
  padding: 18px 20px;
}
.reviews-head {
  display: flex;
  align-items: baseline;
  gap: 10px;
  margin-bottom: 14px;
}
.reviews-head h3 {
  margin: 0;
  font-size: 17px;
  font-weight: 800;
}
.reviews-count {
  color: var(--s-text-secondary);
  font-size: 12px;
}
.reviews-loading {
  color: var(--s-text-muted);
  font-size: 13px;
  padding: 8px 0;
}
.review-list {
  display: flex;
  flex-direction: column;
}
.review-item {
  padding: 14px 0;
  border-bottom: 1px solid #f4efe6;
}
.review-item:last-child {
  border-bottom: none;
}
.review-top {
  display: flex;
  align-items: center;
  gap: 10px;
}
.review-user {
  font-weight: 700;
  color: var(--s-text-primary);
  font-size: 14px;
}
.review-stars {
  display: inline-flex;
  gap: 1px;
}
.review-star {
  color: #e5e0d3;
  font-size: 13px;
  line-height: 1;
}
.review-star.on {
  color: #ffb020;
}
.review-time {
  margin-left: auto;
  color: var(--s-text-muted);
  font-size: 12px;
}
.review-items {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin: 10px 0 4px;
}
.review-item-tag {
  padding: 2px 10px;
  border-radius: 999px;
  background: var(--s-bg-cream);
  color: var(--s-caramel);
  font-size: 12px;
}
.review-content {
  margin: 8px 0 0;
  color: var(--s-text-regular, #555);
  font-size: 13px;
  line-height: 1.6;
}
.review-images {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 10px;
}
.review-img {
  width: 76px;
  height: 76px;
  border-radius: 8px;
  cursor: pointer;
}
.review-img-error {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
  font-size: 11px;
  color: var(--s-text-muted);
}
.review-reply {
  margin-top: 10px;
  padding: 10px 12px;
  border-radius: 10px;
  background: #f7f5ef;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: baseline;
  font-size: 13px;
}
.reply-label {
  font-weight: 700;
  color: var(--s-caramel);
  flex-shrink: 0;
}
.reply-text {
  color: var(--s-text-regular, #555);
}
.reply-time {
  margin-left: auto;
  color: var(--s-text-muted);
  font-size: 12px;
}
.reviews-more {
  text-align: center;
  margin-top: 6px;
}

/* —— 举报弹窗 —— */
.report-shop {
  margin-bottom: 4px;
  font-size: 15px;
  font-weight: 700;
  color: var(--s-text-primary);
}
.report-tip {
  margin: 14px 0 8px;
  font-size: 13px;
  color: var(--s-text-secondary);
}
.report-types {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.report-types :deep(.el-radio-button__inner) {
  border-radius: 8px;
}
.img-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}
.img-cell {
  position: relative;
  width: 76px;
  height: 76px;
}
.img-preview {
  width: 100%;
  height: 100%;
  border-radius: 8px;
}
.img-error {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
  font-size: 11px;
  color: var(--s-text-secondary);
}
.img-remove {
  position: absolute;
  top: -8px;
  right: -8px;
  width: 20px;
  height: 20px;
  border-radius: 50%;
  background: #fff;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.2);
}
.img-uploader {
  width: 76px;
  height: 76px;
}
.img-uploader :deep(.el-upload) {
  width: 100%;
  height: 100%;
  border: 1px dashed var(--s-border);
  border-radius: 8px;
  cursor: pointer;
  transition: border-color 0.2s ease;
}
.img-uploader :deep(.el-upload:hover) {
  border-color: var(--s-orange);
}
.img-uploader-inner {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  gap: 4px;
  color: var(--s-text-secondary);
  font-size: 12px;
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