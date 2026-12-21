<template>
  <div class="page-container merchant-home">
    <div class="page-head">
      <div>
        <h2>商家首页</h2>
        <p class="sub">管理店铺入驻、营业状态与今日经营概览</p>
      </div>
      <el-button :loading="pageLoading" @click="reloadAll">
        <el-icon><Refresh /></el-icon>
        <span>刷新</span>
      </el-button>
    </div>

    <div v-loading="pageLoading" class="state-wrap">
      <!-- 加载失败 -->
      <el-card v-if="loadError && !onboarding" shadow="never" class="state-card">
        <el-result icon="error" title="加载商家信息失败" :sub-title="loadError">
          <template #extra>
            <el-button type="primary" @click="init">重新加载</el-button>
          </template>
        </el-result>
      </el-card>

      <!-- 账号停用 -->
      <el-card v-else-if="state === 'DISABLED'" shadow="never" class="state-card disabled-card">
        <el-result icon="warning" title="账号已停用" sub-title="当前商家账号已被管理员停用，暂时无法访问店铺功能，请联系平台管理员处理。">
          <template #extra>
            <el-tag type="danger" effect="plain">账号状态：停用</el-tag>
          </template>
        </el-result>
      </el-card>

      <!-- 待审核 -->
      <el-card v-else-if="state === 'PENDING_AUDIT'" shadow="never" class="state-card">
        <div class="state-hero pending">
          <div class="hero-badge"><el-icon><Clock /></el-icon></div>
          <h3>入驻申请审核中</h3>
          <p>平台管理员正在审核你的商家入驻资料，审核通过后即可创建店铺、上架菜品。</p>
        </div>
        <el-descriptions :column="1" border class="state-desc">
          <el-descriptions-item label="申请账号">{{ onboarding?.username || '-' }}</el-descriptions-item>
          <el-descriptions-item label="商家名称">{{ onboarding?.merchantName || '未填写' }}</el-descriptions-item>
          <el-descriptions-item label="联系电话">{{ onboarding?.contactPhone || '-' }}</el-descriptions-item>
          <el-descriptions-item label="审核状态">
            <el-tag type="warning">待审核</el-tag>
          </el-descriptions-item>
        </el-descriptions>
        <div class="state-actions">
          <el-button type="primary" plain :loading="pageLoading" @click="init">刷新审核状态</el-button>
        </div>
      </el-card>

      <!-- 已驳回 -->
      <el-card v-else-if="state === 'REJECTED'" shadow="never" class="state-card">
        <div class="state-hero rejected">
          <div class="hero-badge"><el-icon><Warning /></el-icon></div>
          <h3>入驻申请被驳回</h3>
          <p>请根据驳回原因核对资料后重新提交，管理员会再次审核。</p>
        </div>
        <el-alert
          class="reject-alert"
          type="error"
          :closable="false"
          show-icon
          title="驳回原因"
          :description="onboarding?.rejectReason || '管理员未填写具体原因，请联系平台管理员确认'"
        />
        <el-form
          ref="reapplyFormRef"
          :model="reapplyForm"
          :rules="reapplyRules"
          label-position="top"
          class="state-form"
        >
          <el-row :gutter="16">
            <el-col :xs="24" :sm="12">
              <el-form-item label="商家名称" prop="merchantName">
                <el-input v-model="reapplyForm.merchantName" maxlength="100" placeholder="请填写商家名称" />
              </el-form-item>
            </el-col>
            <el-col :xs="24" :sm="12">
              <el-form-item label="联系电话" prop="contactPhone">
                <el-input v-model="reapplyForm.contactPhone" maxlength="20" placeholder="请填写联系电话" />
              </el-form-item>
            </el-col>
          </el-row>
          <div class="state-actions">
            <el-button type="primary" :loading="submitting" @click="handleReapply">重新提交审核</el-button>
          </div>
        </el-form>
      </el-card>

      <!-- 已通过但未创建店铺 -->
      <template v-else-if="state === 'NO_SHOP'">
        <el-card shadow="never" class="guide-card">
          <div class="state-hero no-shop">
            <div class="hero-badge"><el-icon><Shop /></el-icon></div>
            <h3>恭喜通过审核，创建你的第一家店铺</h3>
            <p>填写店铺基础资料并选择店铺类型，系统会按类型初始化差异化菜单，创建后可自行开店营业。</p>
          </div>
          <ol class="guide-steps">
            <li><strong>填写资料</strong><span>店铺名称、地址、配送方式与配送费</span></li>
            <li><strong>选择类型</strong><span>按菜系自动生成初始分类与菜品模板</span></li>
            <li><strong>开业接单</strong><span>创建后默认为打烊状态，确认无误后开启营业</span></li>
          </ol>
        </el-card>

        <el-card shadow="never" class="form-card tech-card">
          <template #header>首次创建店铺</template>
          <el-form
            ref="createFormRef"
            :model="createForm"
            :rules="createRules"
            label-width="96px"
            label-position="right"
            class="create-form"
          >
            <el-row :gutter="16">
              <el-col :xs="24" :md="12">
                <el-form-item label="店铺名称" prop="shopName">
                  <el-input v-model="createForm.shopName" maxlength="100" show-word-limit placeholder="例如：一食堂·家常菜" />
                </el-form-item>
              </el-col>
              <el-col :xs="24" :md="12">
                <el-form-item label="店铺类型" prop="shopType">
                  <el-select v-model="createForm.shopType" class="full" placeholder="请选择店铺类型">
                    <el-option
                      v-for="item in shopTypes"
                      :key="item.code"
                      :label="item.name"
                      :value="item.code"
                    >
                      <div class="type-option">
                        <span class="type-name">{{ item.name }}</span>
                        <span class="type-desc">{{ item.description }}</span>
                      </div>
                    </el-option>
                  </el-select>
                </el-form-item>
              </el-col>
            </el-row>
            <el-form-item label="店铺地址" prop="address">
              <el-input v-model="createForm.address" maxlength="255" placeholder="例如：一食堂 2 楼 201" />
            </el-form-item>
            <el-form-item label="店铺简介" prop="description">
              <el-input
                v-model="createForm.description"
                type="textarea"
                :rows="3"
                maxlength="500"
                show-word-limit
                placeholder="一句话介绍你的店铺特色"
              />
            </el-form-item>
            <el-form-item label="店铺 Logo">
              <el-upload
                ref="createLogoUploadRef"
                class="image-uploader"
                accept="image/jpeg,image/png,image/webp,image/gif"
                :auto-upload="false"
                :show-file-list="false"
                :disabled="logoUploading"
                :on-change="handleCreateLogoChange"
              >
                <div v-if="createForm.logo" class="logo-preview">
                  <el-image :src="createForm.logo" fit="cover" class="logo-preview-img">
                    <template #error><span>图片加载失败</span></template>
                  </el-image>
                  <div class="logo-mask">
                    <span>点击更换</span>
                    <el-button link type="danger" size="small" @click.stop="createForm.logo = ''">删除</el-button>
                  </div>
                </div>
                <div v-else class="uploader-placeholder">
                  <el-icon v-if="logoUploading" class="is-loading"><Loading /></el-icon>
                  <el-icon v-else class="uploader-icon"><Plus /></el-icon>
                  <div class="uploader-text">{{ logoUploading ? '正在处理图片...' : '上传店铺 Logo' }}</div>
                  <div class="uploader-tip">JPG / PNG / WEBP / GIF，≤ 5MB，自动压缩</div>
                </div>
              </el-upload>
            </el-form-item>
            <el-row :gutter="16">
              <el-col :xs="24" :md="12">
                <el-form-item label="商家配送">
                  <div class="switch-line">
                    <el-switch v-model="createForm.deliveryEnabled" />
                    <span>{{ createForm.deliveryEnabled ? '支持配送' : '不支持配送' }}</span>
                  </div>
                </el-form-item>
              </el-col>
              <el-col :xs="24" :md="12">
                <el-form-item label="到店自取">
                  <div class="switch-line">
                    <el-switch v-model="createForm.pickupEnabled" />
                    <span>{{ createForm.pickupEnabled ? '支持自取' : '不支持自取' }}</span>
                  </div>
                </el-form-item>
              </el-col>
            </el-row>
            <el-form-item label="配送费" prop="deliveryFee">
              <el-input-number
                v-model="createForm.deliveryFee"
                :min="0"
                :max="20"
                :precision="2"
                :step="0.5"
                :disabled="!createForm.deliveryEnabled"
              />
              <span class="field-tip">元 / 单，0 - 20 元</span>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" size="large" :loading="submitting" @click="handleCreateShop">
                创建店铺并初始化菜单
              </el-button>
              <span class="field-tip inline">创建后店铺默认为打烊状态</span>
            </el-form-item>
          </el-form>
        </el-card>
      </template>

      <!-- 正常经营看板 -->
      <template v-else-if="state === 'SHOP_READY'">
        <el-alert v-if="hint" class="hint" :title="hint" type="warning" :closable="false" show-icon />

        <!-- 营业状态控制 -->
        <el-card shadow="never" class="status-card tech-card">
          <div class="status-head">
            <div class="shop-identity">
              <div class="shop-logo">
                <el-image v-if="shopLogo" :src="shopLogo" fit="cover" class="shop-logo-img">
                  <template #error><el-icon><Shop /></el-icon></template>
                </el-image>
                <el-icon v-else><Shop /></el-icon>
              </div>
              <div>
                <div class="shop-title">
                  <span class="shop-name">{{ onboarding?.shopName || '我的店铺' }}</span>
                  <el-tag
                    size="small"
                    :type="onboarding?.businessStatus === 'OPEN' ? 'success' : 'info'"
                    effect="plain"
                  >
                    {{ onboarding?.businessStatus === 'OPEN' ? '营业中' : '已打烊' }}
                  </el-tag>
                </div>
                <div class="shop-sub">
                  管理员管控：
                  <el-tag
                    size="small"
                    :type="forceClosed ? 'danger' : 'success'"
                    effect="plain"
                  >
                    {{ forceClosed ? '强制关闭' : '正常' }}
                  </el-tag>
                  <span v-if="forceClosed && onboarding?.adminControlReason" class="force-reason">
                    原因：{{ onboarding.adminControlReason }}
                  </span>
                </div>
              </div>
            </div>
            <div class="status-actions">
              <el-button plain @click="router.push('/merchant/profile')">
                <el-icon><EditPen /></el-icon>
                <span>店铺资料</span>
              </el-button>
              <el-button
                v-if="onboarding?.businessStatus === 'OPEN'"
                type="warning"
                :loading="statusUpdating"
                @click="toggleBusinessStatus"
              >
                暂停营业
              </el-button>
              <el-button
                v-else
                type="primary"
                :disabled="forceClosed"
                :loading="statusUpdating"
                @click="toggleBusinessStatus"
              >
                开启营业
              </el-button>
            </div>
          </div>
          <el-alert
            v-if="forceClosed"
            class="force-alert"
            type="error"
            :closable="false"
            show-icon
            :title="onboarding?.adminControlReason ? `店铺已被管理员强制关闭：${onboarding.adminControlReason}` : '店铺已被管理员强制关闭'"
            description="强制关闭期间无法开店接单，学生端也不会展示该店铺。请联系管理员解除强制关闭；解除后店铺保持打烊，由你自行决定是否开店。"
          />
        </el-card>

        <el-row :gutter="16" v-loading="loading">
          <el-col v-for="card in statCards" :key="card.key" :xs="12" :sm="12" :lg="6" class="stat-col">
            <el-card shadow="never" class="stat-card tech-card" :class="card.tone">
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
            <div class="quick-item" @click="router.push('/merchant/profile')">
              <el-icon class="icon"><EditPen /></el-icon>
              <div class="text">
                <div class="title">店铺资料</div>
                <div class="desc">修改资料并查看审核进度</div>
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
      </template>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import EChart from '@/components/EChart.vue'
import {
  createMerchantShop,
  getMerchantHotProducts,
  getMerchantOnboarding,
  getMerchantOverview,
  getMerchantSalesTrend,
  getMerchantShop,
  getMerchantShopTypes,
  reapplyMerchantOnboarding,
  updateMerchantShopStatus
} from '@/api/merchant'
import { apiStatus } from '@/api/mock'
import { isDemoMode } from '@/utils/demo'
import { formatMoney } from '@/utils/format'
import { compressImage, validateImageFile } from '@/utils/image'

const router = useRouter()

const pageLoading = ref(true)
const loadError = ref('')
const onboarding = ref(null)
const submitting = ref(false)
const statusUpdating = ref(false)

const shopTypes = ref([])
const createFormRef = ref(null)
const createLogoUploadRef = ref(null)
const logoUploading = ref(false)
const createForm = reactive({
  shopName: '',
  shopType: '',
  address: '',
  description: '',
  logo: '',
  deliveryEnabled: true,
  pickupEnabled: true,
  deliveryFee: 3
})
const createRules = {
  shopName: [{ required: true, message: '请输入店铺名称', trigger: 'blur' }],
  shopType: [{ required: true, message: '请选择店铺类型', trigger: 'change' }],
  address: [{ required: true, message: '请输入店铺地址', trigger: 'blur' }],
  deliveryFee: [{ required: true, message: '请输入配送费', trigger: 'change' }]
}

const reapplyFormRef = ref(null)
const reapplyForm = reactive({ merchantName: '', contactPhone: '' })
const reapplyRules = {
  merchantName: [{ required: true, message: '请输入商家名称', trigger: 'blur' }],
  contactPhone: [{ required: true, message: '请输入联系电话', trigger: 'blur' }]
}

const state = computed(() => onboarding.value?.state || '')
const forceClosed = computed(() => onboarding.value?.adminControlStatus === 'FORCE_CLOSED')

/* —— 看板数据（仅 SHOP_READY 加载） —— */
const loading = ref(false)
const salesLoading = ref(false)
const hotLoading = ref(false)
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
  { key: 'sales', tone: 'tone-sales', label: '今日销售额', value: `¥${formatMoney(overview.value.todaySales)}`, extra: '不含已拒单' },
  { key: 'orders', tone: 'tone-orders', label: '今日订单量', value: `${overview.value.todayOrders} 单`, extra: `已完成 ${overview.value.completedOrders} 单` },
  { key: 'pending', tone: 'tone-pending', label: '待接单', value: `${overview.value.pendingOrders} 单`, extra: '超时未接单会影响评分' },
  { key: 'hot', tone: 'tone-hot', label: '热销菜品', value: overview.value.hotProductName, extra: '按累计销量统计' }
])

const shopLogo = ref('')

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
    legend: { data: ['销售额', '订单量'], textStyle: { color: '#6b6156' } },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: points.map((p) => p.date),
      axisLine: { lineStyle: { color: '#e8e4dc' } },
      axisLabel: { color: '#9a8c7e' }
    },
    yAxis: [
      {
        type: 'value',
        name: '销售额(¥)',
        nameTextStyle: { color: '#f97316' },
        splitLine: { lineStyle: { color: '#f4f2ee' } },
        axisLine: { show: true, lineStyle: { color: '#f97316' } },
        axisLabel: { color: '#f97316' }
      },
      {
        type: 'value',
        name: '订单量',
        minInterval: 1,
        nameTextStyle: { color: '#ffb547' },
        splitLine: { show: false },
        axisLine: { show: true, lineStyle: { color: '#ffb547' } },
        axisLabel: {
          color: '#ffb547',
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
        lineStyle: { width: 3, color: '#f97316' },
        itemStyle: { color: '#ffb547', borderColor: '#fff', borderWidth: 2 },
        areaStyle: {
          color: {
            type: 'linear',
            x: 0,
            y: 0,
            x2: 0,
            y2: 1,
            colorStops: [
              { offset: 0, color: 'rgba(249, 115, 22, 0.26)' },
              { offset: 1, color: 'rgba(255, 181, 71, 0.02)' }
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
        lineStyle: { width: 2, color: '#ffb547', type: 'dashed' },
        itemStyle: { color: '#ffb547' }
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
      axisLabel: { color: '#9a8c7e' }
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
              { offset: 0, color: '#ffb547' },
              { offset: 1, color: '#f97316' }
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
    // 保留默认值，页面仍可展示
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

function loadDashboard() {
  loadOverview()
  loadTrend()
  loadHotProducts()
}

async function loadShopTypesIfNeeded() {
  if (shopTypes.value.length) return
  try {
    shopTypes.value = (await getMerchantShopTypes()) || []
  } catch (error) {
    shopTypes.value = []
  }
}

async function loadShopBrief() {
  try {
    const shop = await getMerchantShop()
    if (shop) {
      shopLogo.value = shop.logo || ''
      if (onboarding.value) {
        onboarding.value = {
          ...onboarding.value,
          businessStatus: shop.businessStatus ?? onboarding.value.businessStatus,
          adminControlStatus: shop.adminControlStatus ?? onboarding.value.adminControlStatus,
          adminControlReason: shop.adminControlReason ?? onboarding.value.adminControlReason
        }
      }
    }
  } catch (error) {
    shopLogo.value = ''
  }
}

async function init() {
  pageLoading.value = true
  loadError.value = ''
  try {
    const data = await getMerchantOnboarding()
    onboarding.value = data
    if (data?.state === 'REJECTED') {
      reapplyForm.merchantName = data.merchantName || ''
      reapplyForm.contactPhone = data.contactPhone || ''
    } else if (data?.state === 'NO_SHOP') {
      if (!createForm.shopName.trim() && data.merchantName) {
        createForm.shopName = data.merchantName
      }
      await loadShopTypesIfNeeded()
    } else if (data?.state === 'SHOP_READY') {
      loadShopBrief()
      loadDashboard()
    }
  } catch (error) {
    onboarding.value = null
    loadError.value = error?.message || '无法获取商家入驻状态'
  } finally {
    pageLoading.value = false
  }
}

function reloadAll() {
  init()
}

async function handleReapply() {
  try {
    await reapplyFormRef.value.validate()
  } catch (error) {
    return
  }
  submitting.value = true
  try {
    const updated = await reapplyMerchantOnboarding({
      merchantName: reapplyForm.merchantName.trim(),
      contactPhone: reapplyForm.contactPhone.trim()
    })
    onboarding.value = updated
    ElMessage.success('已重新提交入驻申请，请等待管理员审核')
  } catch (error) {
    // 错误提示由 request.js / mock 层给出
  } finally {
    submitting.value = false
  }
}

async function handleCreateLogoChange(uploadFile) {
  const file = uploadFile?.raw
  const message = validateImageFile(file)
  if (message) {
    ElMessage.error(message)
    createLogoUploadRef.value?.clearFiles()
    return
  }
  logoUploading.value = true
  try {
    createForm.logo = await compressImage(file, 600, 0.85)
  } catch (error) {
    ElMessage.error(error?.message || '图片处理失败，请换一张图片')
  } finally {
    logoUploading.value = false
    createLogoUploadRef.value?.clearFiles()
  }
}

async function handleCreateShop() {
  try {
    await createFormRef.value.validate()
  } catch (error) {
    return
  }
  if (!createForm.deliveryEnabled && !createForm.pickupEnabled) {
    ElMessage.error('商家配送与到店自取至少开启一项')
    return
  }
  submitting.value = true
  try {
    const payload = {
      shopName: createForm.shopName.trim(),
      shopType: createForm.shopType,
      address: createForm.address.trim(),
      description: createForm.description.trim(),
      logo: createForm.logo,
      deliveryEnabled: createForm.deliveryEnabled,
      pickupEnabled: createForm.pickupEnabled,
      deliveryFee: Number(createForm.deliveryFee)
    }
    await createMerchantShop(payload)
    ElMessage.success('店铺创建成功，已按店铺类型初始化菜单')
    await init()
  } catch (error) {
    // 错误提示由 request.js / mock 层给出
  } finally {
    submitting.value = false
  }
}

async function toggleBusinessStatus() {
  const current = onboarding.value?.businessStatus
  const next = current === 'OPEN' ? 'CLOSED' : 'OPEN'
  if (next === 'OPEN' && forceClosed.value) {
    ElMessage.error('店铺已被管理员强制关闭，无法开店')
    return
  }
  try {
    await ElMessageBox.confirm(
      next === 'OPEN'
        ? `开店后「${onboarding.value?.shopName || '店铺'}」将对学生端展示并接受下单，确认开启营业吗？`
        : `暂停营业后学生端将不再展示该店铺且无法下单，确认暂停营业吗？`,
      next === 'OPEN' ? '开启营业' : '暂停营业',
      {
        type: 'warning',
        confirmButtonText: next === 'OPEN' ? '开启营业' : '暂停营业',
        cancelButtonText: '取消'
      }
    )
  } catch (error) {
    return
  }
  statusUpdating.value = true
  try {
    const shop = await updateMerchantShopStatus(next)
    if (shop) {
      shopLogo.value = shop.logo || shopLogo.value
    }
    if (onboarding.value && shop) {
      onboarding.value = {
        ...onboarding.value,
        businessStatus: shop.businessStatus ?? next,
        adminControlStatus: shop.adminControlStatus ?? onboarding.value.adminControlStatus,
        adminControlReason: shop.adminControlReason ?? onboarding.value.adminControlReason
      }
    }
    ElMessage.success(next === 'OPEN' ? '店铺已开启营业' : '店铺已暂停营业')
  } catch (error) {
    // 错误提示由 request.js / mock 层给出；失败后刷新状态避免前端与后端不一致
    try {
      const latest = await getMerchantOnboarding()
      if (latest) onboarding.value = latest
    } catch (e) {
      // 忽略刷新失败
    }
  } finally {
    statusUpdating.value = false
  }
}

onMounted(init)
</script>

<style scoped>
.page-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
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
.state-wrap {
  min-height: 240px;
}
.state-card,
.guide-card,
.form-card {
  margin-bottom: 16px;
}
.state-card :deep(.el-card__body) {
  padding: 28px 24px;
}
.state-hero {
  text-align: center;
  padding: 8px 0 20px;
}
.state-hero .hero-badge {
  width: 64px;
  height: 64px;
  margin: 0 auto 14px;
  border-radius: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 30px;
  color: #fff;
  background: var(--grad-brand-btn);
  box-shadow: var(--glow-primary);
}
.state-hero.rejected .hero-badge {
  background: linear-gradient(135deg, #f56c6c, #d94848);
  box-shadow: 0 8px 20px rgba(217, 72, 72, 0.28);
}
.state-hero.pending .hero-badge {
  background: linear-gradient(135deg, var(--warm-gold, #ffb547), var(--warm-orange, #f97316));
}
.state-hero h3 {
  margin: 0 0 8px;
  font-size: 20px;
  color: var(--text-primary);
}
.state-hero p {
  margin: 0 auto;
  max-width: 560px;
  color: var(--text-secondary);
  font-size: 13px;
  line-height: 1.7;
}
.state-desc {
  max-width: 520px;
  margin: 0 auto;
}
.reject-alert {
  max-width: 720px;
  margin: 0 auto 18px;
}
.state-form {
  max-width: 720px;
  margin: 0 auto;
}
.state-actions {
  display: flex;
  justify-content: center;
  margin-top: 6px;
}
.guide-card :deep(.el-card__body) {
  padding: 24px;
}
.guide-steps {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
  margin: 8px 0 0;
  padding: 0;
  list-style: none;
  counter-reset: step;
}
.guide-steps li {
  counter-increment: step;
  position: relative;
  padding: 14px 14px 14px 44px;
  border: 1px solid var(--border-color);
  border-radius: var(--radius-sm);
  background: #fffaf3;
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.guide-steps li::before {
  content: counter(step);
  position: absolute;
  left: 14px;
  top: 14px;
  width: 22px;
  height: 22px;
  border-radius: 50%;
  background: var(--grad-brand-btn);
  color: #fff;
  font-size: 12px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
}
.guide-steps strong {
  font-size: 14px;
  color: var(--text-primary);
}
.guide-steps span {
  font-size: 12px;
  color: var(--text-secondary);
  line-height: 1.6;
}
.create-form :deep(.el-form-item) {
  margin-bottom: 18px;
}
.full {
  width: 100%;
}
.type-option {
  display: flex;
  flex-direction: column;
  line-height: 1.3;
  padding: 2px 0;
}
.type-name {
  font-size: 14px;
}
.type-desc {
  font-size: 12px;
  color: var(--text-secondary);
}
.switch-line {
  display: flex;
  align-items: center;
  gap: 10px;
  color: var(--text-regular);
  font-size: 13px;
}
.field-tip {
  margin-left: 10px;
  color: var(--text-secondary);
  font-size: 12px;
}
.field-tip.inline {
  margin-left: 14px;
}
.image-uploader :deep(.el-upload) {
  display: block;
}
.logo-preview {
  position: relative;
  width: 112px;
  height: 112px;
  border-radius: var(--radius-md);
  overflow: hidden;
  border: 1px solid var(--border-color);
}
.logo-preview-img {
  width: 100%;
  height: 100%;
  display: block;
}
.logo-preview-img :deep(.el-image__error) {
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: var(--text-secondary);
  background: #faf7f2;
}
.logo-mask {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  color: #fff;
  font-size: 12px;
  background: rgba(31, 35, 41, 0.55);
  opacity: 0;
  transition: opacity 0.2s;
}
.logo-preview:hover .logo-mask {
  opacity: 1;
}
.uploader-placeholder {
  width: 112px;
  height: 112px;
  border: 1px dashed #e6d9c8;
  border-radius: var(--radius-md);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  padding: 8px;
  color: var(--text-secondary);
  background: #fffbf6;
  transition: border-color 0.2s;
}
.uploader-placeholder:hover {
  border-color: var(--brand-primary);
}
.uploader-icon {
  font-size: 22px;
  color: var(--brand-primary);
}
.uploader-text {
  font-size: 12px;
}
.uploader-tip {
  font-size: 10px;
  text-align: center;
  line-height: 1.4;
  color: #b0a294;
}
.hint {
  margin-bottom: 12px;
}
.status-card {
  margin-bottom: 16px;
}
.status-card :deep(.el-card__body) {
  padding: 18px 20px;
}
.status-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}
.shop-identity {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}
.shop-logo {
  width: 52px;
  height: 52px;
  border-radius: 14px;
  background: #fff3e5;
  color: var(--brand-primary);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  overflow: hidden;
  flex-shrink: 0;
}
.shop-logo-img {
  width: 100%;
  height: 100%;
}
.shop-title {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.shop-name {
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary);
}
.shop-sub {
  margin-top: 6px;
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
  font-size: 12px;
  color: var(--text-secondary);
}
.force-reason {
  color: #d94848;
}
.status-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.force-alert {
  margin-top: 14px;
}
.stat-col {
  margin-bottom: 16px;
}
.stat-card {
  background: linear-gradient(180deg, #ffffff 0%, var(--warm-cream, #fff8ef) 100%);
  border-color: #f3e8d8;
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
.stat-card.tone-sales .value {
  color: var(--warm-tomato, #e85d3f);
}
.stat-card.tone-orders .value {
  color: var(--warm-caramel-orange, #c2571a);
}
.stat-card.tone-pending .value {
  color: var(--brand-primary);
}
.stat-card.tone-hot .value {
  color: var(--warm-caramel, #8a5636);
}
.extra {
  margin-top: 6px;
  color: #a89a8c;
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
  min-width: 200px;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  border: 1px solid var(--border-color);
  border-radius: var(--radius-sm);
  cursor: pointer;
  transition: all 0.2s;
  background: #fff;
}
.quick-item:hover {
  border-color: var(--brand-primary);
  box-shadow: 0 2px 12px rgba(249, 115, 22, 0.15);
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
@media (max-width: 768px) {
  .page-container {
    padding: 14px;
  }
  .guide-steps {
    grid-template-columns: 1fr;
  }
  .status-head {
    align-items: flex-start;
  }
  .status-actions {
    width: 100%;
  }
  .status-actions .el-button {
    flex: 1;
    margin-left: 0;
  }
  .state-form :deep(.el-form-item) {
    margin-bottom: 14px;
  }
  .field-tip.inline {
    display: block;
    margin: 8px 0 0;
  }
}
</style>
