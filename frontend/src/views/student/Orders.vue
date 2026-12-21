<template>
  <div class="s-page orders-page">
    <div class="s-page-head">
      <div>
        <h2>我的订单</h2>
        <p class="s-sub">查看订单进度，待支付订单可模拟支付，支付后等待商家接单</p>
      </div>
      <el-button :loading="loading" @click="loadOrders">刷新</el-button>
    </div>

    <el-alert v-if="hint" class="hint" :title="hint" type="warning" :closable="false" show-icon />

    <el-tabs v-model="activeStatus" class="status-tabs" @tab-change="applyStatus">
      <el-tab-pane v-for="tab in statusTabs" :key="tab.value" :label="tab.label" :name="tab.value" />
    </el-tabs>

    <div v-if="loading" class="s-skeleton">
      <el-skeleton :rows="6" animated />
    </div>

    <EmptyState v-else-if="!visibleOrders.length" emoji="🧾" title="暂无相关订单" description="换个状态看看，或去点一份美食吧">
      <el-button type="primary" @click="router.push('/student/home')">去点餐</el-button>
    </EmptyState>

    <template v-else>
      <article
        v-for="order in visibleOrders"
        :key="order.id"
        class="order-card s-card"
        :style="{ '--stripe': stripeColorOf(order.orderStatus) }"
      >
        <div class="order-head">
          <div class="left">
            <span class="shop">{{ order.shopName || '店铺' }}</span>
            <span class="time">{{ formatDateTime(order.createTime) }}</span>
          </div>
          <el-tag size="small" :type="orderStatusOf(order.orderStatus).type" class="status-tag">
            {{ orderStatusOf(order.orderStatus).text }}
          </el-tag>
        </div>

        <div class="order-body">
          <!-- 商品缩略图 -->
          <div class="order-thumbs">
            <div v-for="item in (order.items || []).slice(0, 4)" :key="item.id" class="o-thumb">
              <el-image v-if="item.productImage" :src="item.productImage" fit="cover" lazy class="o-thumb-img">
                <template #error>
                  <span class="o-thumb-text">{{ (item.productName || '?').slice(0, 1) }}</span>
                </template>
              </el-image>
              <span v-else class="o-thumb-text">{{ (item.productName || '?').slice(0, 1) }}</span>
            </div>
            <span v-if="(order.items || []).length > 4" class="o-more">+{{ order.items.length - 4 }}</span>
          </div>

          <div class="order-main">
            <div class="order-summary">
              <span v-for="(item, idx) in order.items" :key="item.id">
                {{ item.productName }} × {{ item.quantity }}<template v-if="idx < order.items.length - 1">、</template>
              </span>
            </div>
            <div class="order-meta">
              <span>{{ DELIVERY_TYPE_TEXT[order.deliveryType] || order.deliveryType }}</span>
              <span>订单号 {{ order.orderNo }}</span>
              <span v-if="order.confirmTime" class="meta-done">已确认完成</span>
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
      </article>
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

        <div class="review-images">
          <div class="review-tip">晒图（选填，最多 6 张）</div>
          <div class="img-grid">
            <div v-for="(img, idx) in reviewForm.images" :key="idx" class="img-cell">
              <el-image :src="img" fit="cover" class="img-preview">
                <template #error><span class="img-error">加载失败</span></template>
              </el-image>
              <el-button class="img-remove" link type="danger" size="small" @click="removeReviewImage(idx)">
                <el-icon><Delete /></el-icon>
              </el-button>
            </div>
            <el-upload
              v-if="reviewForm.images.length < 6"
              class="img-uploader"
              accept="image/jpeg,image/png,image/webp,image/gif"
              :auto-upload="false"
              :show-file-list="false"
              :disabled="imageUploading"
              :on-change="handleReviewImage"
            >
              <div class="img-uploader-inner">
                <el-icon v-if="imageUploading" class="is-loading"><Loading /></el-icon>
                <el-icon v-else><Plus /></el-icon>
                <div class="uploader-text">{{ imageUploading ? '处理中…' : '添加图片' }}</div>
              </div>
            </el-upload>
          </div>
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
import EmptyState from '@/components/student/EmptyState.vue'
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
import { compressImage, validateImageFile } from '@/utils/image'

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
const reviewForm = reactive({ ratings: {}, content: '', images: [] })
const imageUploading = ref(false)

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
  reviewForm.images = []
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

async function handleReviewImage(uploadFile) {
  const file = uploadFile?.raw
  const message = validateImageFile(file)
  if (message) {
    ElMessage.error(message)
    return
  }
  imageUploading.value = true
  try {
    const dataUrl = await compressImage(file, 800, 0.8)
    reviewForm.images.push(dataUrl)
  } catch (error) {
    ElMessage.error(error?.message || '图片处理失败，请换一张图片')
  } finally {
    imageUploading.value = false
  }
}

function removeReviewImage(index) {
  reviewForm.images.splice(index, 1)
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
    const updated = await reviewOrder(target.id, { content: reviewForm.content, images: reviewForm.images, items })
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
.hint {
  margin-bottom: 14px;
}

/* —— 状态页签：胶囊化，选中态品牌渐变 + 深棕字 —— */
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
.status-tabs :deep(.el-tabs__item) {
  height: 36px;
  line-height: 36px;
  padding: 0 18px;
  margin-right: 8px;
  border-radius: 999px;
  background: var(--s-bg-card);
  border: 1px solid var(--s-border);
  color: var(--s-text-secondary);
  font-size: 13px;
  transition: all 0.2s ease;
}
.status-tabs :deep(.el-tabs__item:hover) {
  color: var(--s-orange);
  border-color: #ffcf8a;
  background: var(--s-bg-cream);
}
.status-tabs :deep(.el-tabs__item.is-active) {
  background: linear-gradient(135deg, var(--warm-gold, #ffb547), var(--warm-orange, #f97316));
  border-color: transparent;
  color: #5a2d12;
  font-weight: 700;
  box-shadow: 0 6px 16px rgba(249, 115, 22, 0.28);
}

/* —— 订单卡片 —— */
.order-card {
  position: relative;
  overflow: hidden;
  margin-bottom: 14px;
  padding: 16px 18px 16px 22px;
}
/* 按订单状态着色的左侧竖条 */
.order-card::after {
  content: '';
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 4px;
  background: var(--stripe, var(--s-primary));
  z-index: 1;
  pointer-events: none;
}
.order-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding-bottom: 12px;
  border-bottom: 1px dashed var(--s-border);
}
.left {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}
.shop {
  font-size: 16px;
  font-weight: 700;
  color: var(--s-text-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.time {
  color: var(--s-text-muted);
  font-size: 12px;
  flex-shrink: 0;
}
.status-tag {
  font-weight: 600;
}

.order-body {
  display: flex;
  align-items: center;
  gap: 16px;
  padding-top: 14px;
  flex-wrap: wrap;
}
.order-thumbs {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
}
.o-thumb {
  width: 52px;
  height: 52px;
  border-radius: 12px;
  background: linear-gradient(135deg, #fff6e3, #ffe9c7);
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  aspect-ratio: 1 / 1;
}
.o-thumb-img {
  width: 100%;
  height: 100%;
}
.o-thumb-text {
  font-size: 20px;
  font-weight: 800;
  color: #e8a13a;
  opacity: 0.85;
}
.o-more {
  padding: 2px 8px;
  border-radius: 999px;
  background: #fff4dd;
  color: var(--s-caramel);
  font-size: 12px;
  font-weight: 600;
}
.order-main {
  flex: 1;
  min-width: 200px;
}
.order-summary {
  font-size: 14px;
  font-weight: 600;
  color: var(--s-text-primary);
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.order-meta {
  margin-top: 6px;
  color: var(--s-text-muted);
  font-size: 12px;
  display: flex;
  gap: 4px 16px;
  flex-wrap: wrap;
}
.meta-done {
  color: #2f9e44;
  font-weight: 600;
}
.order-side {
  text-align: right;
  min-width: 200px;
  margin-left: auto;
}
.pay {
  color: var(--s-text-secondary);
  font-size: 13px;
}
.pay span {
  color: var(--s-price);
  font-size: 20px;
  font-weight: 800;
}
.actions {
  margin-top: 12px;
  display: flex;
  gap: 8px;
  justify-content: flex-end;
  flex-wrap: wrap;
}

/* —— 详情抽屉 —— */
.items-table {
  margin-top: 16px;
}
.item-name {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.detail-amounts {
  margin-top: 16px;
  padding: 14px 16px;
  background: var(--s-bg-cream);
  border: 1px solid #f5ddb0;
  border-radius: 12px;
}
.line {
  display: flex;
  justify-content: space-between;
  margin-bottom: 8px;
  color: var(--s-text-secondary);
  font-size: 13px;
}
.line.total {
  margin: 10px 0 0;
  padding-top: 10px;
  border-top: 1px dashed #e3d2b8;
  color: var(--s-text-primary);
}
.line.total .pay {
  color: var(--s-price);
  font-size: 22px;
  font-weight: 800;
}
.detail-actions {
  margin-top: 20px;
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}
.wide {
  flex: 1;
}
.done-tag {
  align-self: center;
}

/* —— 评价弹窗 —— */
.review-shop {
  margin-bottom: 14px;
  padding: 10px 14px;
  border-radius: 10px;
  background: var(--s-bg-cream);
  border: 1px solid #f7e3b8;
  color: var(--s-text-secondary);
  font-size: 13px;
}
.review-tip-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}
.review-tip {
  color: var(--s-text-secondary);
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
  color: var(--s-text-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.review-content .review-tip {
  display: block;
  margin-bottom: 8px;
}
.review-images .review-tip {
  display: block;
  margin-bottom: 8px;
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

@media (max-width: 768px) {
  .order-body {
    flex-direction: column;
    align-items: stretch;
  }
  .order-side {
    min-width: 0;
    text-align: left;
    border-top: 1px dashed var(--s-border);
    padding-top: 12px;
  }
  .actions {
    justify-content: flex-start;
  }
}
</style>