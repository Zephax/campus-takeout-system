<template>
  <div class="page-container orders-page">
    <div class="page-head">
      <div>
        <h2>我的订单</h2>
        <p class="sub">待支付订单可模拟支付，支付后等待商家接单</p>
      </div>
      <el-button :loading="loading" @click="loadOrders">刷新</el-button>
    </div>

    <el-alert v-if="hint" class="hint" :title="hint" type="warning" :closable="false" show-icon />

    <el-tabs v-model="activeStatus" class="status-tabs" @tab-change="applyStatus">
      <el-tab-pane v-for="tab in statusTabs" :key="tab.value" :label="tab.label" :name="tab.value" />
    </el-tabs>

    <el-skeleton v-if="loading" :rows="6" animated class="skeleton" />

    <el-empty v-else-if="!visibleOrders.length" description="暂无相关订单">
      <el-button type="primary" @click="router.push('/student/home')">去点餐</el-button>
    </el-empty>

    <template v-else>
      <el-card
        v-for="order in visibleOrders"
        :key="order.id"
        class="order-card tech-card"
        shadow="never"
        :style="{ '--stripe': stripeColorOf(order.orderStatus) }"
      >
        <template #header>
          <div class="order-head">
            <div class="left">
              <span class="shop">{{ order.shopName || '店铺' }}</span>
              <span class="time">{{ formatDateTime(order.createTime) }}</span>
            </div>
            <el-tag size="small" :type="orderStatusOf(order.orderStatus).type">
              {{ orderStatusOf(order.orderStatus).text }}
            </el-tag>
          </div>
        </template>

        <div class="order-body">
          <div class="items">
            <div v-for="item in order.items" :key="item.id" class="item-line">
              <span class="item-name">
                {{ item.productName }}
                <el-tag
                  v-if="item.spicyLevel > 0"
                  size="small"
                  :type="spicyOf(item.spicyLevel).type"
                  effect="plain"
                >
                  {{ spicyOf(item.spicyLevel).label }}
                </el-tag>
                <span class="item-count">× {{ item.quantity }}</span>
              </span>
              <span class="item-sub">¥{{ formatMoney(item.subtotal) }}</span>
            </div>
            <div class="order-meta">
              <span>{{ DELIVERY_TYPE_TEXT[order.deliveryType] || order.deliveryType }}</span>
              <span>订单号 {{ order.orderNo }}</span>
            </div>
          </div>

          <div class="order-side">
            <div class="pay">
              实付 <span class="mono">¥{{ formatMoney(order.payAmount) }}</span>
            </div>
            <div class="actions">
              <el-button size="small" @click="openDetail(order)">查看详情</el-button>
              <template v-if="order.orderStatus === 'PENDING_PAYMENT'">
                <el-button size="small" @click="handleCancel(order)">取消订单</el-button>
                <el-button
                  size="small"
                  type="primary"
                  :loading="paying === order.id"
                  @click="handlePay(order)"
                >
                  模拟支付
                </el-button>
              </template>
              <template v-else-if="order.orderStatus === 'COMPLETED'">
                <el-button
                  v-if="!order.confirmTime"
                  size="small"
                  type="primary"
                  :loading="confirming === order.id"
                  @click="handleConfirm(order)"
                >
                  确认完成
                </el-button>
                <el-button v-if="!order.reviewed" size="small" @click="openReview(order)">评价</el-button>
                <el-button
                  v-if="!order.reviewed"
                  size="small"
                  :loading="quickReviewing === order.id"
                  @click="handleQuickReview(order)"
                >
                  一键好评
                </el-button>
                <el-tag v-else size="small" type="success" effect="plain" class="done-tag">已评价</el-tag>
              </template>
            </div>
          </div>
        </div>
      </el-card>
    </template>

    <el-drawer v-model="detailVisible" title="订单详情" size="480px">
      <template v-if="currentOrder">
        <el-descriptions :column="1" border size="small">
          <el-descriptions-item label="订单状态">
            <el-tag size="small" :type="orderStatusOf(currentOrder.orderStatus).type">
              {{ orderStatusOf(currentOrder.orderStatus).text }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="订单号">{{ currentOrder.orderNo }}</el-descriptions-item>
          <el-descriptions-item label="店铺">{{ currentOrder.shopName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="下单时间">
            {{ formatDateTime(currentOrder.createTime) }}
          </el-descriptions-item>
          <el-descriptions-item label="支付时间">
            {{ currentOrder.payTime ? formatDateTime(currentOrder.payTime) : '未支付' }}
          </el-descriptions-item>
          <el-descriptions-item label="配送方式">
            {{ DELIVERY_TYPE_TEXT[currentOrder.deliveryType] || '-' }}
          </el-descriptions-item>
          <el-descriptions-item v-if="currentOrder.address" label="配送地址">
            {{ currentOrder.address }}
          </el-descriptions-item>
          <el-descriptions-item v-if="currentOrder.confirmTime" label="确认完成时间">
            {{ formatDateTime(currentOrder.confirmTime) }}
          </el-descriptions-item>
          <el-descriptions-item v-if="currentOrder.remark" label="备注">
            {{ currentOrder.remark }}
          </el-descriptions-item>
        </el-descriptions>

        <el-table :data="currentOrder.items" size="small" class="items-table">
          <el-table-column prop="productName" label="菜品" min-width="120">
            <template #default="{ row }">
              <span class="item-name">
                {{ row.productName }}
                <el-tag
                  v-if="row.spicyLevel > 0"
                  size="small"
                  :type="spicyOf(row.spicyLevel).type"
                  effect="plain"
                >
                  {{ spicyOf(row.spicyLevel).label }}
                </el-tag>
              </span>
            </template>
          </el-table-column>
          <el-table-column prop="quantity" label="数量" width="60" align="center" />
          <el-table-column label="小计" width="90" align="right">
            <template #default="{ row }">¥{{ formatMoney(row.subtotal) }}</template>
          </el-table-column>
        </el-table>

        <div class="detail-amounts">
          <div class="line"><span>商品金额</span><span>¥{{ formatMoney(currentOrder.totalAmount) }}</span></div>
          <div class="line"><span>配送费</span><span>¥{{ formatMoney(currentOrder.deliveryFee) }}</span></div>
          <div class="line total">
            <span>实付金额</span><span class="pay mono">¥{{ formatMoney(currentOrder.payAmount) }}</span>
          </div>
        </div>

        <div v-if="currentOrder.orderStatus === 'PENDING_PAYMENT'" class="detail-actions">
          <el-button class="wide" @click="handleCancel(currentOrder)">取消订单</el-button>
          <el-button
            class="wide"
            type="primary"
            :loading="paying === currentOrder.id"
            @click="handlePay(currentOrder)"
          >
            模拟支付
          </el-button>
        </div>

        <div v-if="currentOrder.orderStatus === 'COMPLETED'" class="detail-actions">
          <el-button
            v-if="!currentOrder.confirmTime"
            class="wide"
            type="primary"
            :loading="confirming === currentOrder.id"
            @click="handleConfirm(currentOrder)"
          >
            确认完成
          </el-button>
          <el-button v-if="!currentOrder.reviewed" class="wide" @click="openReview(currentOrder)">评价</el-button>
          <el-button
            v-if="!currentOrder.reviewed"
            class="wide"
            :loading="quickReviewing === currentOrder.id"
            @click="handleQuickReview(currentOrder)"
          >
            一键好评
          </el-button>
          <el-tag v-else type="success" effect="plain" class="done-tag">已评价</el-tag>
        </div>
      </template>
    </el-drawer>

    <el-dialog v-model="reviewVisible" title="评价订单" width="520px" :close-on-click-modal="false">
      <template v-if="reviewOrderTarget">
        <div class="review-shop">
          {{ reviewOrderTarget.shopName || '店铺' }} · 订单号 {{ reviewOrderTarget.orderNo }}
        </div>

        <div class="review-tip-row">
          <span class="review-tip">为每个菜品打分</span>
          <el-button link type="primary" size="small" @click="fillAllFive">全部好评</el-button>
        </div>

        <div class="review-items">
          <div v-for="item in reviewOrderTarget.items" :key="item.id" class="review-item">
            <span class="review-item-name">{{ item.productName }}</span>
            <el-rate v-model="reviewForm.ratings[item.productId]" :max="5" show-score score-template="{value} 分" />
          </div>
        </div>

        <div class="review-content">
          <div class="review-tip">整单文字评价（选填）</div>
          <el-input
            v-model="reviewForm.content"
            type="textarea"
            :rows="3"
            maxlength="500"
            show-word-limit
            placeholder="说说味道、分量或配送体验吧～"
          />
        </div>
      </template>

      <template #footer>
        <el-button :disabled="reviewSubmitting" @click="reviewVisible = false">取消</el-button>
        <el-button type="primary" :loading="reviewSubmitting" @click="submitReview">提交评价</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  cancelOrder,
  confirmOrder,
  DELIVERY_TYPE_TEXT,
  getOrderDetail,
  getOrders,
  orderStatusOf,
  payOrder,
  reviewOrder
} from '@/api/order'
import { apiStatus } from '@/api/mock'
import { isDemoMode } from '@/utils/demo'
import { formatDateTime, formatMoney } from '@/utils/format'

const route = useRoute()
const router = useRouter()

const statusTabs = [
  { label: '全部', value: 'ALL', statuses: [] },
  { label: '待支付', value: 'PENDING_PAYMENT', statuses: ['PENDING_PAYMENT'] },
  { label: '待接单', value: 'PENDING_ACCEPT', statuses: ['PENDING_ACCEPT'] },
  { label: '制作中', value: 'PREPARING', statuses: ['PREPARING'] },
  { label: '已完成', value: 'COMPLETED', statuses: ['COMPLETED'] },
  { label: '已取消', value: 'CLOSED', statuses: ['CANCELLED', 'REJECTED'] }
]

const orders = ref([])
const loading = ref(true)
const paying = ref(0)
const confirming = ref(0)
const quickReviewing = ref(0)
const detailVisible = ref(false)
const currentOrder = ref(null)
const reviewVisible = ref(false)
const reviewSubmitting = ref(false)
const reviewOrderTarget = ref(null)
const reviewForm = reactive({ ratings: {}, content: '' })

const SPICY_LEVELS = [
  { value: 0, label: '不辣', type: 'info' },
  { value: 1, label: '微辣', type: 'success' },
  { value: 2, label: '中辣', type: 'warning' },
  { value: 3, label: '超辣', type: 'danger' }
]

function spicyOf(level) {
  return SPICY_LEVELS.find((item) => item.value === Number(level)) || SPICY_LEVELS[0]
}

/** 订单状态 → 卡片左侧色条（暖色系：待支付黄 / 待接单橙 / 制作中橙红 / 已完成绿 / 取消灰） */
const STATUS_STRIPES = {
  PENDING_PAYMENT: '#f5a623',
  PENDING_ACCEPT: '#ff8a00',
  PREPARING: '#ff4d2d',
  COMPLETED: '#22c55e',
  CANCELLED: '#b8bec7',
  REJECTED: '#b8bec7'
}

function stripeColorOf(status) {
  return STATUS_STRIPES[status] || '#9aa4b5'
}

const activeStatus = ref(
  statusTabs.some((tab) => tab.value === route.query.status) ? String(route.query.status) : 'ALL'
)

// 页签与 URL query 双向同步：刷新、前进后退都能停留在正确的页签
watch(
  () => route.query.status,
  (status) => {
    const next = statusTabs.some((tab) => tab.value === status) ? String(status) : 'ALL'
    if (next !== activeStatus.value) activeStatus.value = next
  }
)

function applyStatus(name) {
  const next = statusTabs.some((tab) => tab.value === name) ? String(name) : 'ALL'
  activeStatus.value = next
  const current = route.query.status ? String(route.query.status) : 'ALL'
  if (current === next) return
  const query = { ...route.query }
  if (next === 'ALL') {
    delete query.status
  } else {
    query.status = next
  }
  router.replace({ path: '/student/orders', query })
}

const hint = computed(() => {
  if (isDemoMode()) return '演示模式：订单为浏览器本地假数据，模拟支付不会产生真实扣款'
  if (apiStatus.degraded) return `后端接口暂不可用（${apiStatus.reason}），已降级为演示数据`
  return ''
})

const visibleOrders = computed(() => {
  const tab = statusTabs.find((item) => item.value === activeStatus.value)
  if (!tab || !tab.statuses.length) return orders.value
  return orders.value.filter((order) => tab.statuses.includes(order.orderStatus))
})

async function loadOrders() {
  loading.value = true
  try {
    const data = await getOrders()
    orders.value = Array.isArray(data) ? data : []
  } catch (error) {
    orders.value = []
  } finally {
    loading.value = false
  }
}

function replaceOrder(updated) {
  if (!updated) return
  const index = orders.value.findIndex((order) => order.id === updated.id)
  if (index >= 0) {
    orders.value.splice(index, 1, updated)
  }
  if (currentOrder.value?.id === updated.id) {
    currentOrder.value = updated
  }
}

async function openDetail(order) {
  currentOrder.value = order
  detailVisible.value = true
  try {
    const detail = await getOrderDetail(order.id)
    replaceOrder(detail || order)
  } catch (error) {
    // 列表数据已可展示，详情刷新失败不阻塞
  }
}

async function handlePay(order) {
  try {
    await ElMessageBox.confirm(
      `确认模拟支付 ¥${formatMoney(order.payAmount)}？\n模拟支付不会产生真实扣款。`,
      '模拟支付',
      { type: 'warning', confirmButtonText: '确认支付', cancelButtonText: '取消' }
    )
  } catch (error) {
    return
  }
  paying.value = order.id
  try {
    const updated = await payOrder(order.id)
    replaceOrder(updated)
    ElMessage.success('支付成功，等待商家接单')
    // 待支付页签已无订单时自动切到待接单，避免停留在空列表
    if (activeStatus.value === 'PENDING_PAYMENT') {
      const hasPending = orders.value.some((item) => item.orderStatus === 'PENDING_PAYMENT')
      if (!hasPending) applyStatus('PENDING_ACCEPT')
    }
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  } finally {
    paying.value = 0
  }
}

async function handleCancel(order) {
  try {
    await ElMessageBox.confirm('取消后库存将回补，确定取消该订单吗？', '取消订单', {
      type: 'warning',
      confirmButtonText: '取消订单',
      cancelButtonText: '再想想'
    })
  } catch (error) {
    return
  }
  try {
    const updated = await cancelOrder(order.id)
    replaceOrder(updated)
    ElMessage.success('订单已取消')
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  }
}

async function handleConfirm(order) {
  try {
    await ElMessageBox.confirm('确认已收到餐品并完成订单吗？', '确认完成', {
      type: 'success',
      confirmButtonText: '确认完成',
      cancelButtonText: '再等等'
    })
  } catch (error) {
    return
  }
  confirming.value = order.id
  try {
    const updated = await confirmOrder(order.id)
    replaceOrder(updated)
    ElMessage.success('已确认完成')
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  } finally {
    confirming.value = 0
  }
}

function openReview(order) {
  if (!order || !order.items?.length) return
  reviewOrderTarget.value = order
  const ratings = {}
  order.items.forEach((item) => {
    ratings[item.productId] = 0
  })
  reviewForm.ratings = ratings
  reviewForm.content = ''
  reviewVisible.value = true
}

/** 一键好评：不打开弹窗，直接为本单所有菜品提交 5 星（不填文字） */
async function handleQuickReview(order) {
  if (!order || order.orderStatus !== 'COMPLETED' || order.reviewed) return
  if (!order.items?.length) return
  try {
    await ElMessageBox.confirm('将为本单所有菜品提交 5 星好评，确定吗？', '一键好评', {
      type: 'success',
      confirmButtonText: '提交好评',
      cancelButtonText: '取消'
    })
  } catch (error) {
    return
  }
  quickReviewing.value = order.id
  try {
    const items = order.items.map((item) => ({ productId: item.productId, rating: 5 }))
    const updated = await reviewOrder(order.id, { content: '', items })
    replaceOrder(updated)
    ElMessage.success('已提交好评，感谢你的反馈')
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  } finally {
    quickReviewing.value = 0
  }
}

function fillAllFive() {
  if (!reviewOrderTarget.value) return
  const ratings = {}
  reviewOrderTarget.value.items.forEach((item) => {
    ratings[item.productId] = 5
  })
  reviewForm.ratings = ratings
}

async function submitReview() {
  const target = reviewOrderTarget.value
  if (!target) return
  const items = (target.items || []).map((item) => ({
    productId: item.productId,
    rating: Number(reviewForm.ratings[item.productId] || 0)
  }))
  if (items.some((item) => item.rating < 1)) {
    ElMessage.warning('请为每个菜品打分（1-5 星）')
    return
  }
  reviewSubmitting.value = true
  try {
    const updated = await reviewOrder(target.id, { content: reviewForm.content, items })
    replaceOrder(updated)
    reviewVisible.value = false
    ElMessage.success('评价成功，感谢你的反馈')
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  } finally {
    reviewSubmitting.value = false
  }
}

onMounted(loadOrders)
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
.status-tabs {
  margin-bottom: 4px;
}
.status-tabs :deep(.el-tabs__header) {
  margin-bottom: 16px;
}
.status-tabs :deep(.el-tabs__nav-wrap::after) {
  display: none;
}
.status-tabs :deep(.el-tabs__active-bar) {
  display: none;
}
/* 状态页签胶囊化 */
.status-tabs :deep(.el-tabs__item) {
  height: 34px;
  line-height: 34px;
  padding: 0 18px;
  margin-right: 8px;
  border-radius: 999px;
  background: #f4f7fe;
  color: var(--text-regular);
  font-size: 13px;
  transition: all 0.2s ease;
}
.status-tabs :deep(.el-tabs__item:hover) {
  color: var(--brand-primary);
}
.status-tabs :deep(.el-tabs__item.is-active) {
  background: var(--grad-brand-btn);
  color: #fff;
  box-shadow: 0 6px 16px rgba(255, 122, 0, 0.3);
}
.skeleton {
  padding: 16px;
  background: #fff;
  border-radius: 14px;
}
.order-card {
  position: relative;
  overflow: hidden;
  margin-bottom: 14px;
  padding-left: 4px;
}
/* 按订单状态着色的左侧竖条 */
.order-card::after {
  content: '';
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 4px;
  background: var(--stripe, var(--brand-primary));
  z-index: 1;
  pointer-events: none;
}
.order-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.left {
  display: flex;
  align-items: center;
  gap: 12px;
}
.shop {
  font-size: 15px;
  font-weight: 600;
}
.time {
  color: #909399;
  font-size: 12px;
}
.order-body {
  display: flex;
  gap: 16px;
  justify-content: space-between;
  flex-wrap: wrap;
}
.items {
  flex: 1;
  min-width: 240px;
}
.item-line {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  padding: 4px 0;
  color: #606266;
  font-size: 13px;
}
.item-name {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.item-count {
  flex-shrink: 0;
  color: #909399;
}
.item-sub {
  color: #909399;
  flex-shrink: 0;
}
.order-meta {
  margin-top: 8px;
  color: #c0c4cc;
  font-size: 12px;
  display: flex;
  gap: 16px;
  flex-wrap: wrap;
}
.order-side {
  text-align: right;
  min-width: 200px;
}
.pay {
  color: #606266;
  font-size: 13px;
}
.pay span {
  color: #f56c6c;
  font-size: 18px;
  font-weight: 600;
}
.actions {
  margin-top: 12px;
  display: flex;
  gap: 8px;
  justify-content: flex-end;
  flex-wrap: wrap;
}
.items-table {
  margin-top: 16px;
}
.detail-amounts {
  margin-top: 16px;
  padding: 14px 16px;
  background: linear-gradient(180deg, #fffbf5 0%, #fff3e3 100%);
  border: 1px solid #ffe3c2;
  border-radius: 12px;
}
.line {
  display: flex;
  justify-content: space-between;
  margin-bottom: 8px;
  color: #606266;
  font-size: 13px;
}
.line.total {
  margin: 10px 0 0;
  padding-top: 10px;
  border-top: 1px dashed #dcdfe6;
  color: #303133;
}
.detail-actions {
  margin-top: 20px;
  display: flex;
  gap: 12px;
}
.wide {
  flex: 1;
}
.done-tag {
  align-self: center;
}
.review-shop {
  margin-bottom: 14px;
  padding: 10px 14px;
  border-radius: 10px;
  background: linear-gradient(180deg, #fffbf5 0%, #fff3e3 100%);
  border: 1px solid #ffe3c2;
  color: var(--text-regular);
  font-size: 13px;
}
.review-tip-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}
.review-tip {
  color: var(--text-secondary);
  font-size: 12px;
}
.review-items {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-bottom: 16px;
}
.review-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 12px;
  border-radius: 10px;
  background: #fffaf3;
  border: 1px solid #ffecd2;
}
.review-item-name {
  font-size: 14px;
  font-weight: 500;
  color: var(--text-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.review-content .review-tip {
  display: block;
  margin-bottom: 8px;
}
</style>