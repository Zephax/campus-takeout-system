<template>
  <div class="page-container student-home">
    <div class="page-head">
      <div>
        <h2>今天想吃点什么？</h2>
        <p class="sub">校内 {{ shops.length }} 家店铺，支持商家配送与到店自取</p>
      </div>
      <el-button :loading="loading" @click="loadShops">
        <el-icon><Refresh /></el-icon>
        <span>刷新</span>
      </el-button>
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
        <el-col v-for="shop in pagedShops" :key="shop.id" :xs="24" :sm="12" :lg="8" class="shop-col">
          <el-card class="shop-card" shadow="hover" @click="goShop(shop.id)">
            <div class="card-top">
              <div class="logo" :style="{ background: logoColor(shop.id) }">
                {{ (shop.shopName || '店').slice(0, 1) }}
              </div>
              <div class="meta">
                <div class="name-line">
                  <span class="name">{{ shop.shopName }}</span>
                  <el-tag size="small" :type="shop.businessStatus === 'OPEN' ? 'success' : 'info'">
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
              <span v-if="shop.deliveryEnabled" class="fee">配送费 ¥{{ formatMoney(shop.deliveryFee) }}</span>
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

const LOGO_COLORS = ['#409eff', '#67c23a', '#e6a23c', '#f56c6c', '#909399', '#8e6ef7']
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
.page-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 16px;
}
.page-head h2 {
  margin: 0 0 6px;
  font-size: 22px;
}
.sub {
  margin: 0;
  color: #909399;
  font-size: 13px;
}
.hint {
  margin-bottom: 12px;
}
.filter-card {
  margin-bottom: 16px;
}
.filter-card :deep(.el-card__body) {
  display: flex;
  align-items: center;
  gap: 16px;
}
.search {
  max-width: 320px;
}
.skeleton {
  padding: 16px;
  background: #fff;
  border-radius: 4px;
}
.shop-col {
  margin-bottom: 16px;
}
.shop-card {
  height: 100%;
  cursor: pointer;
  transition: transform 0.15s ease;
}
.shop-card:hover {
  transform: translateY(-2px);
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
  color: #909399;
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
  color: #606266;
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
  color: #e6a23c;
}
.tags {
  display: flex;
  gap: 8px;
  min-height: 24px;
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
