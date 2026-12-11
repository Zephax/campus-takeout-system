<template>
  <div class="page-container">
    <div class="page-head">
      <div>
        <h2>商家首页</h2>
        <p class="sub">今日经营概览与常用入口，数据来自 /api/merchant/statistics/*</p>
      </div>
      <el-button :loading="loading" @click="loadOverview">
        <el-icon><Refresh /></el-icon>
        <span>刷新</span>
      </el-button>
    </div>

    <el-alert v-if="hint" class="hint" :title="hint" type="warning" :closable="false" show-icon />

    <el-row :gutter="16" v-loading="loading">
      <el-col v-for="card in statCards" :key="card.label" :xs="12" :sm="12" :lg="6" class="stat-col">
        <el-card shadow="never" class="stat-card">
          <div class="stat">
            <div class="label">{{ card.label }}</div>
            <div class="value">{{ card.value }}</div>
            <div class="extra">{{ card.extra }}</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="quick-card">
      <template #header>快捷入口</template>
      <div class="quick-grid">
        <div class="quick-item" @click="router.push('/merchant/products')">
          <el-icon class="icon"><Dish /></el-icon>
          <div class="text">
            <div class="title">菜品管理</div>
            <div class="desc">新增、编辑、上下架菜品</div>
          </div>
        </div>
        <div class="quick-item" @click="router.push('/merchant/orders')">
          <el-icon class="icon"><List /></el-icon>
          <div class="text">
            <div class="title">订单管理</div>
            <div class="desc">接单、拒单、制作与完成</div>
          </div>
        </div>
        <div class="quick-item" @click="router.push({ path: '/merchant/orders', query: { status: 'PENDING_ACCEPT' } })">
          <el-icon class="icon"><Bell /></el-icon>
          <div class="text">
            <div class="title">待处理订单</div>
            <div class="desc">{{ overview.pendingOrders }} 单待接单</div>
          </div>
        </div>
      </div>
    </el-card>

    <el-row :gutter="16" class="chart-row">
      <el-col :xs="24" :lg="16">
        <el-card shadow="never">
          <template #header>近 7 日销售趋势</template>
          <!-- 图表挂载点：由图表组件负责渲染，本页只提供容器 -->
          <div class="chart-slot">图表组件挂载于此</div>
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="8">
        <el-card shadow="never">
          <template #header>热销菜品 Top5</template>
          <!-- 图表挂载点：由图表组件负责渲染，本页只提供容器 -->
          <div class="chart-slot small">图表组件挂载于此</div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getMerchantOverview } from '@/api/merchant'
import { apiStatus } from '@/api/mock'
import { isDemoMode } from '@/utils/demo'
import { formatMoney } from '@/utils/format'

const router = useRouter()

const loading = ref(true)
const overview = ref({
  todaySales: 0,
  todayOrders: 0,
  pendingOrders: 0,
  completedOrders: 0,
  hotProductName: '--'
})

const statCards = computed(() => [
  { label: '今日销售额', value: `¥${formatMoney(overview.value.todaySales)}`, extra: '不含已拒单' },
  { label: '今日订单量', value: `${overview.value.todayOrders} 单`, extra: `已完成 ${overview.value.completedOrders} 单` },
  { label: '待接单', value: `${overview.value.pendingOrders} 单`, extra: '超时未接单会影响评分' },
  { label: '热销菜品', value: overview.value.hotProductName, extra: '按累计销量统计' }
])

const hint = computed(() => {
  if (isDemoMode()) return '演示模式：经营数据为本地假数据，仅用于展示页面效果'
  if (apiStatus.degraded) return `后端接口暂不可用（${apiStatus.reason}），已降级为演示数据`
  return ''
})

async function loadOverview() {
  loading.value = true
  try {
    const data = await getMerchantOverview()
    if (data) overview.value = { ...overview.value, ...data }
  } catch (error) {
    // 降级失败时保留默认值，页面仍可展示
  } finally {
    loading.value = false
  }
}

onMounted(loadOverview)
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
.stat-col {
  margin-bottom: 16px;
}
.stat {
  text-align: center;
  padding: 4px 0;
}
.label {
  color: #909399;
  font-size: 13px;
}
.value {
  margin-top: 8px;
  font-size: 24px;
  font-weight: 600;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.extra {
  margin-top: 6px;
  color: #c0c4cc;
  font-size: 12px;
}
.quick-card {
  margin-bottom: 16px;
}
.quick-grid {
  display: flex;
  gap: 16px;
  flex-wrap: wrap;
}
.quick-item {
  flex: 1;
  min-width: 220px;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
}
.quick-item:hover {
  border-color: #409eff;
  box-shadow: 0 2px 12px rgba(64, 158, 255, 0.15);
}
.quick-item .icon {
  font-size: 22px;
  color: #409eff;
}
.quick-item .title {
  font-size: 14px;
  font-weight: 600;
}
.quick-item .desc {
  margin-top: 2px;
  color: #909399;
  font-size: 12px;
}
.chart-row {
  margin-bottom: 8px;
}
.chart-slot {
  height: 300px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #c0c4cc;
  font-size: 13px;
  border: 1px dashed #dcdfe6;
  border-radius: 8px;
  background: #fafafa;
}
.chart-slot.small {
  height: 300px;
}
</style>
