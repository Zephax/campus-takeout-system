<template>
  <div class="s-page favorites-page">
    <div class="page-head">
      <h2>我的收藏</h2>
      <span class="page-sub">收藏的店铺与菜品都在这里，点星标可取消收藏</span>
    </div>

    <el-alert v-if="hint" class="hint" :title="hint" type="warning" :closable="false" show-icon />

    <el-radio-group
      v-if="!loading && favorites.length"
      v-model="activeTab"
      class="tab-group"
    >
      <el-radio-button value="all">全部 {{ favorites.length }}</el-radio-button>
      <el-radio-button value="SHOP">店铺 {{ shopFavs.length }}</el-radio-button>
      <el-radio-button value="PRODUCT">菜品 {{ productFavs.length }}</el-radio-button>
    </el-radio-group>

    <el-skeleton v-if="loading" :rows="6" animated class="s-skeleton" />

    <EmptyState
      v-else-if="!favorites.length"
      emoji="⭐"
      title="还没有收藏"
      description="看到喜欢的店铺或菜品，点一下星标就能收藏"
    >
      <el-button type="primary" @click="router.push('/student/home')">去逛逛</el-button>
    </EmptyState>

    <template v-else>
      <template v-if="showShopSection">
        <div class="sec-title">店铺</div>
        <el-row :gutter="16">
          <el-col
            v-for="item in shopFavs"
            :key="item.id"
            :xs="24"
            :sm="12"
            :lg="8"
            class="fav-col"
          >
            <ShopCard
              :shop="item.shop"
              :favorited="true"
              :favorite-busy="favBusyKey === item.id"
              @open="(shop) => goShop(shop.id)"
              @toggle-favorite="removeFavorite(item)"
            />
          </el-col>
        </el-row>
      </template>

      <template v-if="showProductSection">
        <div class="sec-title">菜品</div>
        <div class="dish-grid">
          <FoodCard
            v-for="item in productFavs"
            :key="item.id"
            :product="item.product"
            :shop-name="item.productShopName"
            :can-add="false"
            :add-tip="'前往店铺加购'"
            :favorited="true"
            :favorite-busy="favBusyKey === item.id"
            @open="(product) => goShop(product.shopId)"
            @toggle-favorite="removeFavorite(item)"
          />
        </div>
      </template>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import ShopCard from '@/components/student/ShopCard.vue'
import FoodCard from '@/components/student/FoodCard.vue'
import EmptyState from '@/components/student/EmptyState.vue'
import { getFavorites, toggleFavorite } from '@/api/favorite'
import { apiStatus } from '@/api/mock'
import { isDemoMode } from '@/utils/demo'

const router = useRouter()

const favorites = ref([])
const loading = ref(true)
const activeTab = ref('all')
const favBusyKey = ref('')

const hint = computed(() => {
  if (isDemoMode()) return '演示模式：收藏数据保存在浏览器本地，仅用于演示'
  if (apiStatus.degraded) return `后端接口暂不可用（${apiStatus.reason}），已降级为演示数据`
  return ''
})

const shopFavs = computed(() => favorites.value.filter((item) => item.targetType === 'SHOP' && item.shop))
const productFavs = computed(() => favorites.value.filter((item) => item.targetType === 'PRODUCT' && item.product))

const showShopSection = computed(
  () => (activeTab.value === 'all' || activeTab.value === 'SHOP') && shopFavs.value.length > 0
)
const showProductSection = computed(
  () => (activeTab.value === 'all' || activeTab.value === 'PRODUCT') && productFavs.value.length > 0
)

async function loadData() {
  loading.value = true
  try {
    favorites.value = (await getFavorites()) || []
  } catch (error) {
    favorites.value = []
  } finally {
    loading.value = false
  }
}

async function removeFavorite(item) {
  if (favBusyKey.value) return
  favBusyKey.value = item.id
  try {
    const res = await toggleFavorite({ targetType: item.targetType, targetId: item.targetId })
    if (res && !res.favorited) {
      favorites.value = favorites.value.filter((row) => row.id !== item.id)
    }
    ElMessage.success('已取消收藏')
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  } finally {
    favBusyKey.value = ''
  }
}

function goShop(id) {
  router.push(`/student/shop/${id}`)
}

onMounted(loadData)
</script>

<style scoped>
.page-head {
  display: flex;
  align-items: baseline;
  gap: 12px;
  margin-bottom: 16px;
}
.page-head h2 {
  margin: 0;
  font-size: 22px;
  font-weight: 800;
  color: var(--s-text-primary);
}
.page-sub {
  font-size: 13px;
  color: var(--s-text-secondary);
}
.hint {
  margin-bottom: 16px;
}
.tab-group {
  margin-bottom: 20px;
}
.s-skeleton {
  padding: 8px 0;
}
.sec-title {
  margin: 4px 0 14px;
  font-size: 17px;
  font-weight: 700;
  color: var(--s-text-primary);
}
.fav-col {
  margin-bottom: 16px;
}
.dish-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

@media (max-width: 1080px) {
  .dish-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}
@media (max-width: 768px) {
  .dish-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 12px;
  }
}
</style>