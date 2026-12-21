<template>
  <div class="s-page student-home">
    <el-alert v-if="hint" class="hint" :title="hint" type="warning" :closable="false" show-icon />

    <!-- C. 品牌 Banner + B. 搜索区域 -->
    <FoodBanner title="校园美食，一键送达" subtitle="好吃的校园外卖，就从福享送开始。">
      <template #search>
        <div class="hero-search">
          <el-autocomplete
            v-model="keyword"
            size="large"
            clearable
            :fetch-suggestions="querySearch"
            :trigger-on-focus="true"
            :debounce="150"
            placeholder="搜索店铺或美食，如：蛋炒饭、一食堂"
            class="hero-input"
            @select="handleSelect"
            @keyup.enter="applySearch"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
            <template #default="{ item }">
              <div class="suggest-item">
                <span class="suggest-icon">{{ item.type === 'shop' ? '🏪' : '🍜' }}</span>
                <span class="suggest-name">{{ item.value }}</span>
                <span class="suggest-type">{{ item.type === 'shop' ? '店铺' : '美食' }}</span>
              </div>
            </template>
          </el-autocomplete>
          <el-button type="primary" size="large" class="hero-btn" @click="applySearch">搜索</el-button>
        </div>
        <div v-if="hotKeywords.length" class="hot-words">
          <span class="hw-label">热门：</span>
          <button
            v-for="word in hotKeywords"
            :key="word"
            type="button"
            class="hw-item"
            :class="{ active: keyword === word }"
            @click="pickKeyword(word)"
          >
            {{ word }}
          </button>
        </div>
      </template>
    </FoodBanner>

    <!-- D. 美食分类（来自真实商品数据） -->
    <section v-if="!loading && categories.length" class="home-section">
      <div class="sec-head">
        <h3>美食分类</h3>
        <span class="sec-sub">按口味挑一挑</span>
      </div>
      <CategoryNav :options="categoryOptions" :active-id="activeCategory" @select="selectCategory" />
    </section>

    <!-- E. 热门菜品（真实在售商品 + 加入购物车） -->
    <section class="home-section">
      <div class="sec-head">
        <h3>热门菜品</h3>
        <span class="sec-sub">同学们都在点</span>
      </div>

      <div v-if="loading || productsLoading" class="dish-grid">
        <div v-for="n in 4" :key="n" class="dish-skeleton s-card">
          <el-skeleton animated :rows="3" />
        </div>
      </div>
      <EmptyState
        v-else-if="!hotDishes.length"
        emoji="🍱"
        title="没有找到相关菜品"
        description="换个关键词或分类试试"
      />
      <div v-else class="dish-grid">
        <FoodCard
          v-for="product in hotDishes"
          :key="product.id"
          :product="product"
          :shop-name="product.shopName"
          :can-add="canAddDish(product)"
          :adding="addingId === product.id"
          :add-tip="addTipOf(product)"
          :favorited="favProductIds.includes(product.id)"
          :favorite-busy="favBusyKey === 'product-' + product.id"
          @add="handleAddDish"
          @open="goShop(product.shopId)"
          @toggle-favorite="toggleProductFav"
        />
      </div>
    </section>

    <!-- G. AI 推荐入口 -->
    <section class="ai-entry">
      <div class="ai-entry-left">
        <span class="ai-icon">✨</span>
        <div>
          <div class="ai-title">不知道吃什么？让福小厨帮你推荐</div>
          <div class="ai-desc">告诉我预算和口味，福小厨从真实在售菜品里帮你挑</div>
        </div>
      </div>
      <el-button type="primary" size="large" round @click="router.push('/student/ai')">去试试福小厨</el-button>
    </section>

    <!-- F. 店铺推荐 -->
    <section id="shops" class="home-section shops-section">
      <div class="sec-head">
        <div class="sec-title-wrap">
          <h3>店铺推荐</h3>
          <span class="sec-sub">校内 {{ shops.length }} 家店铺，支持商家配送与到店自取</span>
        </div>
        <div class="sec-tools">
          <el-switch v-model="onlyOpen" active-text="只看营业中" />
          <el-button :loading="loading" @click="loadAll">
            <el-icon><Refresh /></el-icon>
            <span>刷新</span>
          </el-button>
        </div>
      </div>

      <el-skeleton v-if="loading" :rows="6" animated class="s-skeleton" />

      <EmptyState v-else-if="!filteredShops.length" emoji="🔍" :title="emptyText" description="可以清空筛选或换个关键词">
        <el-button type="primary" @click="resetFilter">清空筛选</el-button>
      </EmptyState>

      <template v-else>
        <el-row :gutter="16">
          <el-col v-for="shop in pagedShops" :key="shop.id" :xs="24" :sm="12" :lg="8" class="shop-col">
            <ShopCard
              :shop="shop"
              :rating="shopRatingOf(shop.id)"
              :sales="shopSalesOf(shop.id)"
              :favorited="favShopIds.includes(shop.id)"
              :favorite-busy="favBusyKey === 'shop-' + shop.id"
              @open="goShop(shop.id)"
              @toggle-favorite="toggleShopFav"
            />
          </el-col>
        </el-row>

        <el-pagination
          v-if="filteredShops.length > pageSize"
          v-model:current-page="currentPage"
          class="pager"
          layout="prev, pager, next"
          :page-size="pageSize"
          :total="filteredShops.length"
          background
        />
      </template>
    </section>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Refresh, Search } from '@element-plus/icons-vue'
import FoodBanner from '@/components/student/FoodBanner.vue'
import CategoryNav from '@/components/student/CategoryNav.vue'
import FoodCard from '@/components/student/FoodCard.vue'
import ShopCard from '@/components/student/ShopCard.vue'
import EmptyState from '@/components/student/EmptyState.vue'
import { getShopList, getShopProducts } from '@/api/shop'
import { addCartItem } from '@/api/cart'
import { getFavoriteIds, toggleFavorite } from '@/api/favorite'
import { apiStatus } from '@/api/mock'
import { isDemoMode } from '@/utils/demo'
import { categoryNameOf, categoryIconOf, homeCategoryOf } from '@/utils/category'

const route = useRoute()
const router = useRouter()

const shops = ref([])
const products = ref([])
const loading = ref(true)
const productsLoading = ref(false)
const keyword = ref('')
const onlyOpen = ref(false)
const activeCategory = ref('all')
const currentPage = ref(1)
const pageSize = 6
const addingId = ref(0)
const favShopIds = ref([])
const favProductIds = ref([])
const favBusyKey = ref('')

const hint = computed(() => {
  if (isDemoMode()) return '演示模式：数据来自浏览器本地假数据，下单与支付不会影响真实数据'
  if (apiStatus.degraded) return `后端接口暂不可用（${apiStatus.reason}），已降级为演示数据`
  return ''
})

/* —— 首页分类：细分分类归并为 6 个粗分类，由真实菜品数据聚合 —— */
const categories = computed(() => {
  const counter = new Map()
  products.value.forEach((product) => {
    const name = homeCategoryOf(product)
    if (name === '其他') return
    counter.set(name, (counter.get(name) || 0) + 1)
  })
  return [...counter.entries()]
    .sort((a, b) => b[1] - a[1])
    .slice(0, 6)
    .map(([name]) => ({ id: name, name, icon: categoryIconOf(name) }))
})

const categoryOptions = computed(() => [{ id: 'all', name: '全部', icon: '🍽️' }, ...categories.value])

/* —— 热门关键词：取真实销量最高的菜品名称 —— */
const hotKeywords = computed(() => {
  const names = []
  ;[...products.value]
    .sort((a, b) => Number(b.sales || 0) - Number(a.sales || 0))
    .forEach((product) => {
      if (product.name && !names.includes(product.name) && names.length < 4) {
        names.push(product.name)
      }
    })
  return names
})

/* —— 搜索联想：基于已加载的店铺名与菜品名本地匹配 —— */
const suggestionPool = computed(() => {
  const map = new Map()
  shops.value.forEach((shop) => {
    const name = (shop.shopName || '').trim()
    if (name && !map.has(`s:${name}`)) map.set(`s:${name}`, { value: name, type: 'shop' })
  })
  products.value.forEach((product) => {
    const name = (product.name || '').trim()
    if (name && !map.has(`d:${name}`)) map.set(`d:${name}`, { value: name, type: 'dish' })
  })
  return [...map.values()]
})

function querySearch(queryString, cb) {
  const text = (queryString || '').trim().toLowerCase()
  const pool = suggestionPool.value
  const results = text
    ? pool.filter((item) => item.value.toLowerCase().includes(text))
    : [
        ...hotKeywords.value.map((word) => ({ value: word, type: 'dish' })),
        ...pool.filter((item) => item.type === 'shop').slice(0, 3)
      ]
  cb(results.slice(0, 8))
}

function handleSelect(item) {
  keyword.value = item.value
  currentPage.value = 1
}

/* —— 热门菜品：真实商品按销量排序，受分类与关键词筛选 —— */
const hotDishes = computed(() => {
  const text = keyword.value.trim()
  return products.value
    .filter((product) => activeCategory.value === 'all' || homeCategoryOf(product) === activeCategory.value)
    .filter((product) => {
      if (!text) return true
      return `${product.name || ''}${product.description || ''}${product.shopName || ''}${categoryNameOf(product)}`.includes(text)
    })
    .slice()
    .sort((a, b) => Number(b.sales || 0) - Number(a.sales || 0))
    .slice(0, 8)
})

/* —— 店铺筛选（保留原有搜索逻辑） —— */
const filteredShops = computed(() => {
  const text = keyword.value.trim()
  return shops.value.filter((shop) => {
    if (onlyOpen.value && shop.businessStatus !== 'OPEN') return false
    if (!text) return true
    return `${shop.shopName || ''}${shop.address || ''}${shop.description || ''}`.includes(text)
  })
})

const pagedShops = computed(() => {
  const start = (currentPage.value - 1) * pageSize
  return filteredShops.value.slice(start, start + pageSize)
})

const emptyText = computed(() =>
  shops.value.length ? '没有匹配的店铺，换个关键词试试' : '暂无店铺数据，请稍后刷新'
)

/* —— 店铺评分 / 月售：由该店真实菜品评分与销量聚合 —— */
function shopRatingOf(shopId) {
  const list = products.value.filter((p) => Number(p.shopId) === Number(shopId) && p.reviewCount)
  if (!list.length) return ''
  const total = list.reduce((sum, p) => sum + Number(p.reviewCount || 0), 0)
  const weighted = list.reduce((sum, p) => sum + Number(p.avgRating || 0) * Number(p.reviewCount || 0), 0)
  return total ? (weighted / total).toFixed(1) : ''
}

function shopSalesOf(shopId) {
  return products.value
    .filter((p) => Number(p.shopId) === Number(shopId))
    .reduce((sum, p) => sum + Number(p.sales || 0), 0)
}

/* —— 热门菜品加购（复用现有加购接口） —— */
function canAddDish(product) {
  return product.shopStatus === 'OPEN' && (product.stock ?? 0) > 0
}

function addTipOf(product) {
  if (product.shopStatus !== 'OPEN') return '店铺已打烊'
  if ((product.stock ?? 0) < 1) return '已售罄'
  return '加入购物车'
}

async function handleAddDish(product) {
  if (addingId.value) return
  addingId.value = product.id
  try {
    await addCartItem({ productId: product.id, quantity: 1 })
    ElMessage.success(`已加入购物车：${product.name}`)
    window.dispatchEvent(new Event('cart-updated'))
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  } finally {
    addingId.value = 0
  }
}

/* —— 收藏：店铺与菜品统一切换，成功后同步本地状态 —— */
function setFavShop(id, favorited) {
  const list = favShopIds.value.filter((item) => item !== id)
  if (favorited) list.push(id)
  favShopIds.value = list
}

function setFavProduct(id, favorited) {
  const list = favProductIds.value.filter((item) => item !== id)
  if (favorited) list.push(id)
  favProductIds.value = list
}

async function toggleShopFav(shop) {
  const key = `shop-${shop.id}`
  if (favBusyKey.value) return
  favBusyKey.value = key
  try {
    const res = await toggleFavorite({ targetType: 'SHOP', targetId: shop.id })
    setFavShop(shop.id, Boolean(res?.favorited))
    ElMessage.success(res?.favorited ? '已收藏店铺' : '已取消收藏')
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  } finally {
    favBusyKey.value = ''
  }
}

async function toggleProductFav(product) {
  const key = `product-${product.id}`
  if (favBusyKey.value) return
  favBusyKey.value = key
  try {
    const res = await toggleFavorite({ targetType: 'PRODUCT', targetId: product.id })
    setFavProduct(product.id, Boolean(res?.favorited))
    ElMessage.success(res?.favorited ? '已收藏菜品' : '已取消收藏')
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  } finally {
    favBusyKey.value = ''
  }
}

async function loadFavoriteIds() {
  try {
    const data = await getFavoriteIds()
    favShopIds.value = Array.isArray(data?.shopIds) ? data.shopIds.map(Number) : []
    favProductIds.value = Array.isArray(data?.productIds) ? data.productIds.map(Number) : []
  } catch (error) {
    favShopIds.value = []
    favProductIds.value = []
  }
}

/* —— 点击「美食店铺」滚动到店铺区：等数据加载完再滚动，避免骨架屏撑开导致位置偏移 —— */
let shopsScrollPending = route.hash === '#shops'

function tryScrollToShops() {
  if (!shopsScrollPending || loading.value || productsLoading.value) return
  shopsScrollPending = false
  nextTick(() => {
    const el = document.querySelector('#shops')
    if (el) el.scrollIntoView({ behavior: 'smooth', block: 'start' })
  })
}

watch(
  () => route.hash,
  (hash) => {
    if (hash !== '#shops') {
      // hash 离开 #shops 时丢弃待执行的滚动意图，避免数据加载完成后仍滚到店铺区
      shopsScrollPending = false
      return
    }
    shopsScrollPending = true
    tryScrollToShops()
  }
)

/* —— 数据加载 —— */
async function loadShopProducts() {
  productsLoading.value = true
  try {
    const results = await Promise.all(
      shops.value.map(async (shop) => {
        try {
          const data = await getShopProducts(shop.id)
          const items = Array.isArray(data) ? data : data?.records || []
          return items.map((item) => ({
            ...item,
            shopName: shop.shopName,
            shopStatus: shop.businessStatus
          }))
        } catch (error) {
          return []
        }
      })
    )
    products.value = results.flat()
  } finally {
    productsLoading.value = false
  }
}

async function loadAll() {
  loading.value = true
  try {
    // 后端只支持分页，搜索与营业状态在本地过滤；单页取满 50 条足够覆盖校园店铺
    const data = await getShopList({ page: 1, size: 50 })
    shops.value = data?.records || data?.list || (Array.isArray(data) ? data : [])
    await loadShopProducts()
  } catch (error) {
    shops.value = []
    products.value = []
  } finally {
    loading.value = false
    tryScrollToShops()
  }
}

function applySearch() {
  keyword.value = keyword.value.trim()
  currentPage.value = 1
}

function pickKeyword(word) {
  keyword.value = keyword.value === word ? '' : word
  currentPage.value = 1
}

function selectCategory(id) {
  activeCategory.value = id
}

function resetFilter() {
  keyword.value = ''
  onlyOpen.value = false
  activeCategory.value = 'all'
}

function goShop(id) {
  router.push(`/student/shop/${id}`)
}

watch([keyword, onlyOpen], () => {
  currentPage.value = 1
})

onMounted(() => {
  loadAll()
  loadFavoriteIds()
})
</script>

<style scoped>
.hint {
  margin-bottom: 16px;
}

/* —— 搜索区（放在 Banner 内） —— */
.hero-search {
  display: flex;
  gap: 10px;
}
.hero-input {
  flex: 1;
  max-width: 420px;
}
.hero-input :deep(.el-input__wrapper) {
  border-radius: 999px;
  padding-left: 16px;
  box-shadow: 0 4px 14px rgba(113, 59, 32, 0.08);
}
.hero-btn {
  border-radius: 999px;
  padding: 0 26px;
}

/* —— 搜索联想下拉项 —— */
.suggest-item {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}
.suggest-icon {
  flex-shrink: 0;
  font-size: 14px;
}
.suggest-name {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--s-text-primary);
}
.suggest-type {
  flex-shrink: 0;
  font-size: 11px;
  line-height: 1;
  color: var(--s-caramel, #b97a3c);
  background: rgba(255, 181, 71, 0.14);
  padding: 3px 7px;
  border-radius: 999px;
}
.hot-words {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}
.hw-label {
  font-size: 12px;
  color: #9a6a44;
}
.hw-item {
  padding: 3px 11px;
  border-radius: 999px;
  border: 1px solid rgba(255, 255, 255, 0.9);
  background: rgba(255, 255, 255, 0.72);
  color: var(--s-brown);
  font-size: 12px;
  cursor: pointer;
  transition: all 0.2s ease;
}
.hw-item:hover,
.hw-item.active {
  background: #fff;
  border-color: var(--s-primary);
  color: var(--s-orange);
  font-weight: 600;
}

/* —— 区块通用 —— */
.home-section {
  margin-top: 28px;
}
.sec-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}
.sec-head h3 {
  margin: 0;
  font-size: 20px;
  font-weight: 800;
  color: var(--s-text-primary);
  letter-spacing: 0.5px;
}
.sec-sub {
  margin-left: 10px;
  font-size: 13px;
  color: var(--s-text-secondary);
  font-weight: 400;
}
.sec-title-wrap {
  display: flex;
  align-items: baseline;
  flex-wrap: wrap;
}
.sec-tools {
  display: flex;
  align-items: center;
  gap: 12px;
}

/* —— 热门菜品网格 —— */
.dish-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}
.dish-skeleton {
  padding: 16px;
}

/* —— AI 推荐入口 —— */
.ai-entry {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-top: 28px;
  padding: 20px 24px;
  border-radius: var(--s-radius-lg);
  background: linear-gradient(120deg, #fff8e8 0%, #ffe9b8 100%);
  border: 1px solid #f7e0a8;
}
.ai-entry-left {
  display: flex;
  align-items: center;
  gap: 14px;
  min-width: 0;
}
.ai-icon {
  width: 46px;
  height: 46px;
  border-radius: 14px;
  background: #fff;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
  flex-shrink: 0;
  box-shadow: 0 4px 12px rgba(113, 59, 32, 0.1);
}
.ai-title {
  font-size: 16px;
  font-weight: 800;
  color: var(--s-brown);
}
.ai-desc {
  margin-top: 4px;
  font-size: 13px;
  color: #9a6a44;
}

/* —— 店铺列表 —— */
.shops-section {
  scroll-margin-top: 84px;
}
.shop-col {
  margin-bottom: 16px;
}
.pager {
  justify-content: center;
  margin-top: 8px;
}

/* —— 响应式 —— */
@media (max-width: 1024px) {
  .dish-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}
@media (max-width: 768px) {
  .dish-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 12px;
  }
  .sec-head {
    flex-wrap: wrap;
  }
  .sec-title-wrap {
    flex-direction: column;
    align-items: flex-start;
  }
  .sec-sub {
    margin-left: 0;
    margin-top: 4px;
  }
  .ai-entry {
    flex-direction: column;
    align-items: flex-start;
  }
  .hero-input {
    max-width: none;
  }
  .hero-btn {
    padding: 0 16px;
  }
}
</style>