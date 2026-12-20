<template>
  <div class="page-container">
    <div class="page-head">
      <div>
        <h2>商家首页</h2>
        <p class="sub">今日经营概览与常用入口，数据来自 /api/merchant/statistics/*</p>
      </div>
      <el-button :loading="loading" @click="loadAll">
        <el-icon><Refresh /></el-icon>
        <span>刷新</span>
      </el-button>
    </div>

    <el-alert v-if="hint" class="hint" :title="hint" type="warning" :closable="false" show-icon />

    <el-row :gutter="16" v-loading="loading">
      <el-col v-for="card in statCards" :key="card.label" :xs="12" :sm="12" :lg="6" class="stat-col">
        <el-card shadow="never" class="stat-card tech-card">
          <div class="stat">
            <div class="label">{{ card.label }}</div>
            <div class="value mono">{{ card.value }}</div>
            <div class="extra">{{ card.extra }}</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="quick-card tech-card">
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
        <el-card shadow="never" class="tech-card">
          <template #header>近 7 日销售趋势</template>
          <EChart :option="salesOption" :loading="salesLoading" height="300px" empty-text="近 7 天暂无已支付订单" />
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="8">
        <el-card shadow="never" class="tech-card">
          <template #header>热销菜品 Top5</template>
          <EChart :option="hotOption" :loading="hotLoading" height="300px" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import EChart from '@/components/EChart.vue'
import { getMerchantHotProducts, getMerchantOverview, getMerchantSalesTrend } from '@/api/merchant'
import { apiStatus } from '@/api/mock'
import { isDemoMode } from '@/utils/demo'
import { formatMoney } from '@/utils/format'

const router = useRouter()

const loading = ref(true)
const salesLoading = ref(true)
const hotLoading = ref(true)
const overview = ref({
  todaySales: 0,
  todayOrders: 0,
  pendingOrders: 0,
  completedOrders: 0,
  hotProductName: '--'
})
const salesTrend = ref([])
const hotProducts = ref([])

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

/* —— 销售趋势：销售额面积线 + 订单量次轴虚线 —— */
const hasSalesData = computed(() => (salesTrend.value || []).some(
  (p) => Number(p.salesAmount || 0) > 0 || Number(p.orderCount || 0) > 0
))

const salesOption = computed(() => {
  const points = salesTrend.value || []
  const salesAmounts = hasSalesData.value ? points.map((p) => Number(p.salesAmount || 0)) : []
  const orderCounts = hasSalesData.value ? points.map((p) => Number(p.orderCount || 0)) : []
  return {
    grid: { top: 44, left: 10, right: 10, bottom: 6, containLabel: true },
    tooltip: {
      trigger: 'axis',
      formatter: (params) => {
        const items = Array.isArray(params) ? params : [params]
        if (!items.length) return ''
        const rows = items.map((item) => {
          const value = item.seriesName === '销售额'
            ? `¥${formatMoney(item.value)}`
            : `${Number(item.value || 0)} 单`
          return `${item.marker}${item.seriesName}：<strong>${value}</strong>`
        })
        return `<div style="margin-bottom:4px">${items[0].axisValue}</div>${rows.join('<br/>')}`
      }
    },
    legend: { data: ['销售额', '订单量'], textStyle: { color: '#5b6472' } },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: points.map((p) => p.date),
      axisLine: { lineStyle: { color: '#e8e4dc' } },
      axisLabel: { color: '#8a94a6' }
    },
    yAxis: [
      {
        type: 'value',
        name: '销售额(¥)',
        nameTextStyle: { color: '#ff7a00' },
        splitLine: { lineStyle: { color: '#f4f2ee' } },
        axisLine: { show: true, lineStyle: { color: '#ff7a00' } },
        axisLabel: { color: '#ff7a00' }
      },
      {
        type: 'value',
        name: '订单量',
        minInterval: 1,
        nameTextStyle: { color: '#ffc300' },
        splitLine: { show: false },
        axisLine: { show: true, lineStyle: { color: '#ffc300' } },
        axisLabel: {
          color: '#ffc300',
          formatter: (value) => (Number.isInteger(value) ? value : '')
        }
      }
    ],
    series: [
      {
        name: '销售额',
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 7,
        data: salesAmounts,
        lineStyle: { width: 3, color: '#ff7a00' },
        itemStyle: { color: '#ffb020', borderColor: '#fff', borderWidth: 2 },
        areaStyle: {
          color: {
            type: 'linear',
            x: 0,
            y: 0,
            x2: 0,
            y2: 1,
            colorStops: [
              { offset: 0, color: 'rgba(255, 122, 0, 0.3)' },
              { offset: 1, color: 'rgba(255, 195, 0, 0.02)' }
            ]
          }
        }
      },
      {
        name: '订单量',
        type: 'line',
        smooth: true,
        yAxisIndex: 1,
        symbol: 'none',
        data: orderCounts,
        lineStyle: { width: 2, color: '#ffc300', type: 'dashed' },
        itemStyle: { color: '#ffc300' }
      }
    ]
  }
})

/* —— 热销 Top5：暖色渐变横向条形图 —— */
const hotOption = computed(() => {
  const items = (hotProducts.value || []).slice().reverse()
  return {
    grid: { top: 10, left: 10, right: 28, bottom: 6, containLabel: true },
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    xAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: '#f4f2ee' } },
      axisLabel: { color: '#8a94a6' }
    },
    yAxis: {
      type: 'category',
      data: items.map((i) => i.name),
      axisLine: { lineStyle: { color: '#e8e4dc' } },
      axisLabel: { color: '#5c626b' }
    },
    series: [
      {
        name: '销量',
        type: 'bar',
        barWidth: 14,
        data: items.map((i) => Number(i.sales || 0)),
        itemStyle: {
          borderRadius: [0, 7, 7, 0],
          color: {
            type: 'linear',
            x: 0,
            y: 0,
            x2: 1,
            y2: 0,
            colorStops: [
              { offset: 0, color: '#ffc300' },
              { offset: 1, color: '#ff7a00' }
            ]
          }
        }
      }
    ]
  }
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

async function loadTrend() {
  salesLoading.value = true
  try {
    salesTrend.value = (await getMerchantSalesTrend(7)) || []
  } catch (error) {
    salesTrend.value = []
  } finally {
    salesLoading.value = false
  }
}

async function loadHotProducts() {
  hotLoading.value = true
  try {
    hotProducts.value = (await getMerchantHotProducts(5)) || []
  } catch (error) {
    hotProducts.value = []
  } finally {
    hotLoading.value = false
  }
}

function loadAll() {
  loadOverview()
  loadTrend()
  loadHotProducts()
}

onMounted(loadAll)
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
  color: var(--text-secondary);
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
  color: var(--text-secondary);
  font-size: 13px;
}
.value {
  margin-top: 8px;
  font-size: 24px;
  font-weight: 600;
  color: var(--text-primary);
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
  border: 1px solid var(--border-color);
  border-radius: var(--radius-sm);
  cursor: pointer;
  transition: all 0.2s;
}
.quick-item:hover {
  border-color: var(--brand-primary);
  box-shadow: 0 2px 12px rgba(255, 122, 0, 0.15);
}
.quick-item .icon {
  font-size: 22px;
  color: var(--brand-primary);
}
.quick-item .title {
  font-size: 14px;
  font-weight: 600;
}
.quick-item .desc {
  margin-top: 2px;
  color: var(--text-secondary);
  font-size: 12px;
}
.chart-row :deep(.el-col) {
  margin-bottom: 16px;
}
</style>
