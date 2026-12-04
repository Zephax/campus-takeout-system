<template>
  <div class="page-container">
    <div class="toolbar">
      <h2>店铺列表</h2>
      <el-button :loading="loading" @click="loadShops">刷新</el-button>
    </div>
    <el-empty v-if="!loading && shops.length === 0" :description="emptyText" />
    <el-row :gutter="16">
      <el-col :span="8" v-for="shop in shops" :key="shop.id">
        <el-card class="shop-card" shadow="hover" @click="goShop(shop.id)">
          <div class="shop-name">{{ shop.shopName }}</div>
          <div class="shop-desc">{{ shop.description || '暂无简介' }}</div>
          <el-tag :type="shop.businessStatus === 'OPEN' ? 'success' : 'info'" size="small">
            {{ shop.businessStatus === 'OPEN' ? '营业中' : '休息中' }}
          </el-tag>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getShopList } from '@/api/shop'

const router = useRouter()
const shops = ref([])
const loading = ref(false)
const emptyText = ref('暂无店铺数据（后端 /api/shops 接口待实现）')

async function loadShops() {
  loading.value = true
  try {
    const data = await getShopList({ page: 1, size: 20 })
    shops.value = data?.records || data?.list || data || []
  } catch (e) {
    shops.value = []
  } finally {
    loading.value = false
  }
}

function goShop(id) {
  router.push(`/student/shop/${id}`)
}

onMounted(loadShops)
</script>

<style scoped>
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}
.shop-card {
  cursor: pointer;
  margin-bottom: 16px;
}
.shop-name {
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 8px;
}
.shop-desc {
  color: #909399;
  font-size: 13px;
  margin-bottom: 12px;
  min-height: 36px;
}
</style>
