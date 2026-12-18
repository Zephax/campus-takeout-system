<template>
  <div class="page-container student-home">
    <div class="hero">
      <div class="hero-grid"></div>
      <div class="hero-orb orb-1"></div>
      <div class="hero-orb orb-2"></div>
      <div class="hero-orb orb-3"></div>
      <div class="hero-inner">
        <div class="hero-text">
          <h1>今天想吃点什么？</h1>
          <p>校内 {{ shops.length }} 家店铺，支持商家配送与到店自取</p>
        </div>
        <el-button :loading="loading" class="hero-refresh" @click="loadShops">
          <el-icon><Refresh /></el-icon>
          <span>刷新</span>
        </el-button>
      </div>
    </div>

    <el-alert v-if="hint" class="hint" :title="hint" type="warning" :closable="false" show-icon />

    <el-card shadow="never" class="filter-card">
      <el-input v-model="keyword" clearable placeholder="搜索店铺名称或地址" class="search">
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
      </el-input>
      <el-switch v-model="onlyOpen" active-text="只看营业中" />
    </el-card>

    <el-skeleton v-if="loading" :rows="6" animated class="skeleton" />

    <el-empty v-else-if="!filteredShops.length" :description="emptyText">
      <el-button type="primary" @click="resetFilter">清空筛选</el-button>
    </el-empty>

    <template v-else>
      <el-row :gutter="16">
        <el-col
          v-for="(shop, index) in pagedShops"
          :key="shop.id"
          :xs="24"
          :sm="12"
          :lg="8"
          class="shop-col"
        >
          <el-card
            class="shop-card tech-card card-enter"
            shadow="never"
            :style="{ animationDelay: `${index * 60}ms` }"
            @click="goShop(shop.id)"
          >
            <div class="card-top">
              <div class="logo" :style="{ background: logoColor(shop.id) }">
                {{ (shop.shopName || '店').slice(0, 1) }}
              </div>
              <div class="meta">
                <div class="name-line">
                  <span class="name">{{ shop.shopName }}</span>
                  <el-tag size="small" :type="shop.businessStatus === 'OPEN' ? 'success' : 'info'">
                    <span v-if="shop.businessStatus === 'OPEN'" class="pulse-dot tag-dot"></span>
                    {{ shop.businessStatus === 'OPEN' ? '营业中' : '休息中' }}
                  </el-tag>
                </div>
                <div class="desc">{{ shop.description || '暂无简介' }}</div>
              </div>
            </div>

            <div class="info-line">
              <span class="address">
                <el-icon><Location /></el-icon>
                {{ shop.address || '校内' }}
              </span>
              <span v-if="shop.deliveryEnabled" class="fee mono">配送费 ¥{{ formatMoney(shop.deliveryFee) }}</span>
              <span v-else-if="shop.pickupEnabled" class="fee">仅到店自取</span>
            </div>

            <div class="tags">
              <el-tag v-if="shop.deliveryEnabled" size="small" effect="plain">商家配送</el-tag>
              <el-tag v-if="shop.pickupEnabled" size="small" effect="plain" type="success">到店自取</el-tag>
              <el-tag v-if="!shop.deliveryEnabled && !shop.pickupEnabled" size="small" effect="plain" type="danger">
                暂不接单
              </el-tag>
            </div>

            <div class="card-foot">
              <el-button type="primary" link @click.stop="goShop(shop.id)">进店点餐 →</el-button>
            </div>
          </el-card>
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
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { Location, Refresh, Search } from '@element-plus/icons-vue'
import { getShopList } from '@/api/shop'
import { apiStatus } from '@/api/mock'
import { isDemoMode } from '@/utils/demo'
import { formatMoney } from '@/utils/format'

const router = useRouter()

const shops = ref([])
const loading = ref(true)
const keyword = ref('')
const onlyOpen = ref(false)
const currentPage = ref(1)
const pageSize = 6

const LOGO_COLORS = ['#FF7A00', '#FF4D2D', '#FFB020', '#E56400', '#4C9E6B', '#3B82F6']
const logoColor = (id) => LOGO_COLORS[Number(id || 0) % LOGO_COLORS.length]

const hint = computed(() => {
  if (isDemoMode()) return '演示模式：数据来自浏览器本地假数据，下单与支付不会影响真实数据'
  if (apiStatus.degraded) return `后端接口暂不可用（${apiStatus.reason}），已降级为演示数据`
  return ''
})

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

async function loadShops() {
  loading.value = true
  try {
    // 后端只支持分页，搜索与营业状态在本地过滤；单页取满 50 条足够覆盖校园店铺
    const data = await getShopList({ page: 1, size: 50 })
    shops.value = data?.records || data?.list || (Array.isArray(data) ? data : [])
  } catch (error) {
    shops.value = []
  } finally {
    loading.value = false
  }
}

function resetFilter() {
  keyword.value = ''
  onlyOpen.value = false
}

function goShop(id) {
  router.push(`/student/shop/${id}`)
}

watch([keyword, onlyOpen], () => {
  currentPage.value = 1
})

onMounted(loadShops)
</script>

<style scoped>
/* —— hero 区：暖黄→橙渐变横幅 —— */
.hero {
  position: relative;
  overflow: hidden;
  margin-bottom: 16px;
  padding: 28px 32px;
  border-radius: var(--radius-lg);
  background: linear-gradient(120deg, #ffb800 0%, #ff7a00 100%);
  color: #fff;
  box-shadow: 0 14px 34px rgba(255, 122, 0, 0.28);
}
.hero-grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.1) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.1) 1px, transparent 1px);
  background-size: 32px 32px;
  animation: gridShift 16s linear infinite;
  pointer-events: none;
}
.hero-orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(2px);
  opacity: 0.6;
  pointer-events: none;
}
.orb-1 {
  width: 220px;
  height: 220px;
  right: -40px;
  top: -80px;
  background: radial-gradient(circle, rgba(255, 255, 255, 0.28), transparent 70%);
}
.orb-2 {
  width: 160px;
  height: 160px;
  left: 32%;
  bottom: -70px;
  background: radial-gradient(circle, rgba(255, 255, 255, 0.18), transparent 70%);
  animation: drift 9s ease-in-out infinite;
}
.orb-3 {
  width: 90px;
  height: 90px;
  right: 20%;
  top: 20px;
  background: radial-gradient(circle, rgba(255, 255, 255, 0.24), transparent 70%);
  animation: drift 7s ease-in-out infinite reverse;
}
.hero-inner {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}
.hero-text h1 {
  margin: 0;
  font-size: 26px;
  font-weight: 700;
  letter-spacing: 1px;
  text-shadow: 0 2px 8px rgba(150, 70, 0, 0.25);
}
.hero-text p {
  margin: 8px 0 0;
  color: rgba(255, 255, 255, 0.92);
  font-size: 14px;
  text-shadow: 0 1px 5px rgba(150, 70, 0, 0.2);
}
.hero-refresh {
  flex-shrink: 0;
  background: rgba(255, 255, 255, 0.16);
  border: 1px solid rgba(255, 255, 255, 0.45);
  color: #fff;
}
.hero-refresh:hover,
.hero-refresh:focus {
  background: rgba(255, 255, 255, 0.26);
  border-color: rgba(255, 255, 255, 0.7);
  color: #fff;
}

.hint {
  margin-bottom: 12px;
}
.filter-card {
  margin-bottom: 16px;
  background: #fff;
}
.filter-card :deep(.el-card__body) {
  display: flex;
  align-items: center;
  gap: 16px;
}
.search {
  max-width: 360px;
}
/* 搜索框：胶囊化突出重点 */
.search :deep(.el-input__wrapper) {
  border-radius: 999px;
  box-shadow: 0 2px 10px rgba(255, 122, 0, 0.1);
  padding: 1px 14px;
}
.skeleton {
  padding: 16px;
  background: #fff;
  border-radius: var(--radius-md);
}
.shop-col {
  margin-bottom: 16px;
}
.shop-card {
  height: 100%;
  border-radius: 16px;
  cursor: pointer;
}
.tag-dot {
  margin-right: 4px;
}
.card-top {
  display: flex;
  gap: 12px;
}
.logo {
  width: 48px;
  height: 48px;
  border-radius: 10px;
  color: #fff;
  font-size: 22px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.meta {
  min-width: 0;
}
.name-line {
  display: flex;
  align-items: center;
  gap: 8px;
}
.name {
  font-size: 16px;
  font-weight: 600;
}
.desc {
  margin-top: 6px;
  color: var(--text-secondary);
  font-size: 13px;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  min-height: 38px;
}
.info-line {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  margin: 12px 0 10px;
  color: var(--text-regular);
  font-size: 12px;
}
.address {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.fee {
  flex-shrink: 0;
  color: var(--brand-primary);
}
.tags {
  display: flex;
  gap: 8px;
  min-height: 24px;
}
/* 胶囊标签 */
.tags :deep(.el-tag) {
  border-radius: 999px;
}
.card-foot {
  margin-top: 10px;
  text-align: right;
}
.pager {
  justify-content: center;
  margin-top: 8px;
}
</style>
