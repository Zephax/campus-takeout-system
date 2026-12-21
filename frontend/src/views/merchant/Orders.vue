<template>
  <div class="page-container">
    <div class="page-head">
      <div>
        <h2>订单管理</h2>
        <p class="sub">待接单订单可直接接单或拒单，接单后开始制作，出餐完成点「完成」</p>
      </div>
      <el-button :loading="loading" @click="loadOrders">
        <el-icon><Refresh /></el-icon>
        <span>刷新</span>
      </el-button>
    </div>

    <el-alert v-if="hint" class="hint" :title="hint" type="warning" :closable="false" show-icon />

    <el-tabs v-model="activeStatus" class="status-tabs" @tab-change="handleTabChange">
      <el-tab-pane v-for="tab in statusTabs" :key="tab.value" :label="tab.label" :name="tab.value" />
    </el-tabs>

    <el-card shadow="never" class="tech-card">
      <div class="batch-bar">
        <el-button
          type="primary"
          plain
          :disabled="!selectedRows.length || batchAccepting"
          :loading="batchAccepting"
          @click="handleBatchAccept"
        >
          批量接单
        </el-button>
        <el-button :disabled="!selectedRows.length" @click="handleBatchPrint">
          <el-icon><Printer /></el-icon>
          <span>批量打印</span>
        </el-button>
        <div class="auto-accept">
          <span class="auto-accept-label">自动接单</span>
          <el-switch v-model="autoAccept" :loading="autoAccepting" @change="onAutoAcceptChange" />
        </div>
        <span v-if="selectedRows.length" class="selected-hint">已选 {{ selectedRows.length }} 笔</span>
      </div>

      <el-table
        ref="tableRef"
        v-loading="loading"
        :data="orders"
        row-key="id"
        empty-text="暂无相关订单"
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="48" align="center" />
        <el-table-column label="订单号 / 下单时间" min-width="180">
          <template #default="{ row }">
            <div class="order-no">{{ row.orderNo }}</div>
            <div class="order-time">{{ formatDateTime(row.createTime) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="菜品" min-width="220">
          <template #default="{ row }">
            <div v-for="item in row.items" :key="item.id" class="item-line">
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
              </span>
              <span class="item-qty">× {{ item.quantity }}</span>
            </div>
            <div v-if="row.remark" class="remark">备注：{{ row.remark }}</div>
          </template>
        </el-table-column>
        <el-table-column label="顾客 / 配送" min-width="180">
          <template #default="{ row }">
            <div>{{ row.receiverName || '顾客' }} {{ row.receiverPhone || '' }}</div>
            <div class="delivery">
              {{ DELIVERY_TYPE_TEXT[row.deliveryType] || '-' }}
            </div>
            <div v-if="row.address" class="address">{{ row.address }}</div>
          </template>
        </el-table-column>
        <el-table-column label="实付" width="100" align="right">
          <template #default="{ row }">
            <span class="amount mono">¥{{ formatMoney(row.payAmount) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="merchantOrderStatusOf(row).type">
              {{ merchantOrderStatusOf(row).text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="170" align="center" fixed="right">
          <template #default="{ row }">
            <template v-if="row.orderStatus === 'PENDING_ACCEPT' && !row.acceptTime">
              <el-button
                size="small"
                type="primary"
                plain
                :loading="actingId === row.id"
                @click="handleAccept(row)"
              >
                接单
              </el-button>
              <el-button
                size="small"
                type="danger"
                plain
                :loading="actingId === row.id"
                @click="handleReject(row)"
              >
                拒单
              </el-button>
            </template>
            <el-button
              v-else-if="row.orderStatus === 'PENDING_ACCEPT'"
              size="small"
              type="primary"
              plain
              :loading="actingId === row.id"
              @click="handlePrepare(row)"
            >
              开始制作
            </el-button>
            <el-button
              v-else-if="row.orderStatus === 'PREPARING'"
              size="small"
              type="success"
              plain
              :loading="actingId === row.id"
              @click="handleComplete(row)"
            >
              完成
            </el-button>
            <el-button size="small" @click="openDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="page"
        v-model:page-size="pageSize"
        class="pager"
        layout="total, prev, pager, next"
        :page-size="pageSize"
        :total="total"
        background
        @current-change="loadOrders"
      />
    </el-card>

    <el-drawer v-model="detailVisible" title="订单详情" size="440px">
      <template v-if="currentOrder">
        <el-descriptions :column="1" border size="small">
          <el-descriptions-item label="订单号">{{ currentOrder.orderNo }}</el-descriptions-item>
          <el-descriptions-item label="订单状态">
            <el-tag size="small" :type="merchantOrderStatusOf(currentOrder).type">
              {{ merchantOrderStatusOf(currentOrder).text }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="顾客">
            {{ currentOrder.receiverName || '-' }} {{ currentOrder.receiverPhone || '' }}
          </el-descriptions-item>
          <el-descriptions-item label="配送方式">
            {{ DELIVERY_TYPE_TEXT[currentOrder.deliveryType] || '-' }}
          </el-descriptions-item>
          <el-descriptions-item v-if="currentOrder.address" label="配送地址">
            {{ currentOrder.address }}
          </el-descriptions-item>
          <el-descriptions-item label="下单时间">
            {{ formatDateTime(currentOrder.createTime) }}
          </el-descriptions-item>
          <el-descriptions-item label="支付时间">
            {{ currentOrder.payTime ? formatDateTime(currentOrder.payTime) : '未支付' }}
          </el-descriptions-item>
          <el-descriptions-item v-if="currentOrder.rejectReason" label="拒单原因">
            {{ currentOrder.rejectReason }}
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
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  acceptMerchantOrder,
  completeMerchantOrder,
  getMerchantOrders,
  merchantOrderStatusOf,
  prepareMerchantOrder,
  rejectMerchantOrder
} from '@/api/merchant'
import { DELIVERY_TYPE_TEXT } from '@/api/order'
import { apiStatus } from '@/api/mock'
import { isDemoMode } from '@/utils/demo'
import { formatDateTime, formatMoney } from '@/utils/format'

const route = useRoute()

const statusTabs = [
  { label: '全部', value: '' },
  { label: '待接单', value: 'PENDING_ACCEPT' },
  { label: '制作中', value: 'PREPARING' },
  { label: '已完成', value: 'COMPLETED' },
  { label: '已拒单', value: 'REJECTED' },
  { label: '已取消', value: 'CANCELLED' }
]

const orders = ref([])
const loading = ref(true)
const total = ref(0)
const page = ref(1)
const pageSize = ref(10)
const actingId = ref(0)

const tableRef = ref()
const selectedRows = ref([])
const batchAccepting = ref(false)
const autoAccepting = ref(false)
const AUTO_ACCEPT_KEY = 'takeout.merchantAutoAccept'
const autoAccept = ref(readAutoAccept())

const activeStatus = ref(
  statusTabs.some((tab) => tab.value === route.query.status) ? String(route.query.status) : ''
)

const detailVisible = ref(false)
const currentOrder = ref(null)

const SPICY_LEVELS = [
  { value: 0, label: '不辣', type: 'info' },
  { value: 1, label: '微辣', type: 'success' },
  { value: 2, label: '中辣', type: 'warning' },
  { value: 3, label: '超辣', type: 'danger' }
]

function spicyOf(level) {
  return SPICY_LEVELS.find((item) => item.value === Number(level)) || SPICY_LEVELS[0]
}

const hint = computed(() => {
  if (isDemoMode()) return '演示模式：订单为本地假数据，接单/拒单/制作/完成只改变本地状态'
  if (apiStatus.degraded) return `后端接口暂不可用（${apiStatus.reason}），已降级为本地演示数据`
  return ''
})

async function loadOrders() {
  loading.value = true
  try {
    const params = { page: page.value, size: pageSize.value }
    if (activeStatus.value) params.status = activeStatus.value
    const data = await getMerchantOrders(params)
    const records = data?.records || data?.list || (Array.isArray(data) ? data : [])
    orders.value = records
    total.value = Number(data?.total ?? records.length)
    if (currentOrder.value) {
      currentOrder.value = records.find((order) => order.id === currentOrder.value.id) || currentOrder.value
    }
  } catch (error) {
    orders.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
  if (autoAccept.value && !autoAccepting.value) {
    await applyAutoAccept()
  }
}

function handleTabChange() {
  page.value = 1
  loadOrders()
}

function replaceOrder(updated) {
  if (!updated) return
  const index = orders.value.findIndex((order) => order.id === updated.id)
  if (index >= 0) {
    // 状态筛选下更新后可能不再属于当前 Tab，刷新列表更准确
    if (activeStatus.value && updated.orderStatus !== activeStatus.value) {
      loadOrders()
    } else {
      orders.value.splice(index, 1, updated)
    }
  }
  if (currentOrder.value?.id === updated.id) currentOrder.value = updated
}

async function handleAccept(row) {
  try {
    await ElMessageBox.confirm(`确认接单「${row.orderNo}」吗？接单后请尽快开始制作。`, '接单', {
      type: 'warning',
      confirmButtonText: '接单',
      cancelButtonText: '再等等'
    })
  } catch (error) {
    return
  }
  actingId.value = row.id
  try {
    const updated = await acceptMerchantOrder(row.id)
    replaceOrder(updated)
    ElMessage.success('已接单，可点击「开始制作」')
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  } finally {
    actingId.value = 0
  }
}

async function handleReject(row) {
  let reason = ''
  try {
    const result = await ElMessageBox.prompt('请填写拒单原因，将展示给顾客（如食材售罄）', '拒单', {
      type: 'warning',
      confirmButtonText: '确认拒单',
      cancelButtonText: '取消',
      inputPlaceholder: '拒单原因',
      inputValidator: (value) => (String(value || '').trim() ? true : '请填写拒单原因')
    })
    reason = String(result.value || '').trim()
  } catch (error) {
    return
  }
  actingId.value = row.id
  try {
    const updated = await rejectMerchantOrder(row.id, reason)
    replaceOrder(updated)
    ElMessage.success('已拒单，顾客将收到退款')
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  } finally {
    actingId.value = 0
  }
}

async function handlePrepare(row) {
  actingId.value = row.id
  try {
    const updated = await prepareMerchantOrder(row.id)
    replaceOrder(updated)
    ElMessage.success('已开始制作')
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  } finally {
    actingId.value = 0
  }
}

async function handleComplete(row) {
  try {
    await ElMessageBox.confirm(`确认「${row.orderNo}」已出餐/已交付？完成后不可撤销。`, '完成订单', {
      type: 'warning',
      confirmButtonText: '确认完成',
      cancelButtonText: '取消'
    })
  } catch (error) {
    return
  }
  actingId.value = row.id
  try {
    const updated = await completeMerchantOrder(row.id)
    replaceOrder(updated)
    ElMessage.success('订单已完成')
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  } finally {
    actingId.value = 0
  }
}

function openDetail(row) {
  currentOrder.value = row
  detailVisible.value = true
}

function readAutoAccept() {
  try {
    return localStorage.getItem(AUTO_ACCEPT_KEY) === '1'
  } catch (error) {
    return false
  }
}

function escapeHtml(value) {
  return String(value ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
}

function handleSelectionChange(rows) {
  selectedRows.value = rows
}

async function handleBatchAccept() {
  const targets = selectedRows.value.filter(
    (order) => order.orderStatus === 'PENDING_ACCEPT' && !order.acceptTime
  )
  if (!targets.length) {
    ElMessage.warning('请先勾选「待接单」状态的订单')
    return
  }
  try {
    await ElMessageBox.confirm(`确认批量接单 ${targets.length} 笔订单吗？接单后请尽快开始制作。`, '批量接单', {
      type: 'warning',
      confirmButtonText: '批量接单',
      cancelButtonText: '取消'
    })
  } catch (error) {
    return
  }
  batchAccepting.value = true
  let ok = 0
  try {
    for (const order of targets) {
      try {
        const updated = await acceptMerchantOrder(order.id)
        replaceOrder(updated)
        ok++
      } catch (error) {
        // 单笔失败不影响其余订单，错误提示已由接口层给出
      }
    }
    if (ok) {
      ElMessage.success(`批量接单完成：成功 ${ok} 笔`)
      tableRef.value?.clearSelection()
    }
  } finally {
    batchAccepting.value = false
  }
}

function handleBatchPrint() {
  const list = selectedRows.value
  if (!list.length) {
    ElMessage.warning('请先勾选要打印的订单')
    return
  }
  const printWindow = window.open('', '_blank', 'width=820,height=640')
  if (!printWindow) {
    ElMessage.error('打印窗口被浏览器拦截，请允许弹出窗口后重试')
    return
  }
  const tickets = list
    .map((order) => {
      const items = (order.items || [])
        .map(
          (item) =>
            `<tr><td>${escapeHtml(item.productName)}</td><td>${item.quantity}</td><td>¥${formatMoney(item.subtotal)}</td></tr>`
        )
        .join('')
      return `<div class="ticket">
        <div class="ticket-head">${escapeHtml(order.shopName || '')}</div>
        <div class="ticket-line"><span>订单号</span><span>${escapeHtml(order.orderNo)}</span></div>
        <div class="ticket-line"><span>下单时间</span><span>${formatDateTime(order.createTime)}</span></div>
        <div class="ticket-line"><span>配送方式</span><span>${escapeHtml(DELIVERY_TYPE_TEXT[order.deliveryType] || '-')}</span></div>
        <div class="ticket-line"><span>顾客</span><span>${escapeHtml(order.receiverName || '-')} ${escapeHtml(order.receiverPhone || '')}</span></div>
        ${order.address ? `<div class="ticket-line"><span>地址</span><span>${escapeHtml(order.address)}</span></div>` : ''}
        ${order.remark ? `<div class="ticket-line"><span>备注</span><span>${escapeHtml(order.remark)}</span></div>` : ''}
        <table class="ticket-items"><thead><tr><th>菜品</th><th>数量</th><th>小计</th></tr></thead><tbody>${items}</tbody></table>
        <div class="ticket-total"><span>实付</span><span>¥${formatMoney(order.payAmount)}</span></div>
      </div>`
    })
    .join('')
  printWindow.document.write(`<!doctype html><html><head><meta charset="utf-8"><title>订单小票</title>
    <style>
      body{font-family:'Microsoft YaHei',sans-serif;color:#303133;padding:24px;background:#fff;margin:0;}
      .ticket{border:1px solid #dcdfe6;border-radius:8px;padding:16px;margin-bottom:16px;page-break-inside:avoid;}
      .ticket-head{font-size:16px;font-weight:600;margin-bottom:10px;}
      .ticket-line{display:flex;justify-content:space-between;font-size:12px;margin-bottom:6px;color:#606266;}
      .ticket-items{width:100%;border-collapse:collapse;margin-top:8px;font-size:12px;}
      .ticket-items th,.ticket-items td{border:1px solid #ebeef5;padding:4px 8px;text-align:left;}
      .ticket-items th{background:#f5f7fa;}
      .ticket-total{display:flex;justify-content:space-between;margin-top:8px;font-weight:600;font-size:14px;color:#f56c6c;}
      @media print{.no-print{display:none;}}
    </style></head><body>${tickets}<div class="no-print" style="text-align:center;margin-top:16px;"><button onclick="window.print()">打印</button></div></body></html>`)
  printWindow.document.close()
  printWindow.focus()
}

function onAutoAcceptChange(enabled) {
  try {
    localStorage.setItem(AUTO_ACCEPT_KEY, enabled ? '1' : '0')
  } catch (error) {
    // 存储不可用只影响刷新后保留
  }
  if (enabled) {
    applyAutoAccept()
  }
}

async function applyAutoAccept() {
  if (!autoAccept.value || autoAccepting.value) return
  const pending = orders.value.filter((order) => order.orderStatus === 'PENDING_ACCEPT' && !order.acceptTime)
  if (!pending.length) return
  autoAccepting.value = true
  let ok = 0
  try {
    for (const order of pending) {
      try {
        const updated = await acceptMerchantOrder(order.id)
        replaceOrder(updated)
        ok++
      } catch (error) {
        // 单笔失败继续处理其余订单
      }
    }
    if (ok) {
      ElMessage.success(`自动接单已接收 ${ok} 笔新订单`)
    }
  } finally {
    autoAccepting.value = false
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
  color: var(--text-secondary);
  font-size: 13px;
}
.hint {
  margin-bottom: 12px;
}
.batch-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  padding: 12px 16px;
  margin-bottom: 12px;
  background: #f8fafd;
  border: 1px solid #ebeef5;
  border-radius: 10px;
}
.auto-accept {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 0 4px 0 8px;
}
.auto-accept-label {
  font-size: 13px;
  color: #606266;
}
.selected-hint {
  margin-left: auto;
  font-size: 12px;
  color: #909399;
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
  background: #fbf4ea;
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
  box-shadow: 0 6px 16px rgba(249, 115, 22, 0.3);
}
.order-no {
  font-size: 13px;
  color: #303133;
}
.order-time {
  margin-top: 2px;
  color: #909399;
  font-size: 12px;
}
.item-line {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  font-size: 13px;
  color: #606266;
}
.item-name {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.item-qty {
  color: #909399;
  flex-shrink: 0;
}
.remark {
  margin-top: 4px;
  color: #e6a23c;
  font-size: 12px;
}
.delivery {
  color: #606266;
  font-size: 12px;
}
.address {
  color: #909399;
  font-size: 12px;
}
.amount {
  color: var(--warm-caramel-orange, #c2571a);
  font-weight: 600;
}
.pager {
  margin-top: 16px;
  justify-content: flex-end;
}
.items-table {
  margin-top: 16px;
}
.detail-amounts {
  margin-top: 16px;
  padding: 14px 16px;
  background: linear-gradient(180deg, #fffbf5 0%, #fff3e3 100%);
  border: 1px solid #f5ddb0;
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
  border-top: 1px dashed #e6d3b8;
  color: #303133;
}
.pay {
  color: var(--warm-caramel-orange, #c2571a);
  font-weight: 600;
}
</style>