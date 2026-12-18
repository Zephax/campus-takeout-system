<template>
  <div class="page-container cart-page">
    <div class="page-head">
      <div>
        <h2>购物车</h2>
        <p class="sub">核对菜品与金额，选择配送方式后提交订单</p>
      </div>
      <el-button :loading="loading" @click="loadCarts">刷新</el-button>
    </div>

    <el-alert v-if="hint" class="hint" :title="hint" type="warning" :closable="false" show-icon />

    <el-skeleton v-if="loading" :rows="6" animated class="skeleton" />

    <el-empty v-else-if="!carts.length" description="购物车还是空的，去挑点好吃的吧">
      <el-button type="primary" @click="router.push('/student/home')">去逛店铺</el-button>
    </el-empty>

    <template v-else>
      <el-card
        v-for="cart in carts"
        :key="cart.cartId"
        class="cart-card tech-card"
        :class="{ highlight: highlightShopId && Number(highlightShopId) === Number(cart.shopId) }"
        shadow="never"
      >
        <template #header>
          <div class="card-head">
            <div class="shop">
              <span class="shop-name">{{ cart.shopName || '店铺' }}</span>
              <el-tag size="small" :type="cart.businessStatus === 'OPEN' ? 'success' : 'info'">
                {{ cart.businessStatus === 'OPEN' ? '营业中' : '休息中' }}
              </el-tag>
              <span class="count">共 {{ cart.totalQuantity }} 件</span>
            </div>
            <el-button link type="primary" @click="router.push(`/student/shop/${cart.shopId}`)">
              继续加菜
            </el-button>
          </div>
        </template>

        <div class="item-list">
          <div v-for="item in cart.items" :key="item.itemId" class="item">
            <div class="thumb">{{ (item.productName || '?').slice(0, 1) }}</div>
            <div class="info">
              <div class="name">
                {{ item.productName }}
                <el-tag
                  v-if="item.spicyLevel > 0"
                  size="small"
                  :type="spicyOf(item.spicyLevel).type"
                  effect="plain"
                >
                  {{ spicyOf(item.spicyLevel).label }}
                </el-tag>
                <el-tag v-if="item.status !== 1" size="small" type="danger">已下架</el-tag>
              </div>
              <div class="unit mono">单价 ¥{{ formatMoney(item.price) }}</div>
            </div>
            <el-input-number
              v-model="item.quantity"
              size="small"
              :min="1"
              :max="Math.min(item.stock || 99, 99)"
              :disabled="Boolean(saving[item.itemId]) || item.status !== 1"
              @change="(value, oldValue) => handleQuantityChange(item, value, oldValue)"
            />
            <div class="subtotal mono">¥{{ formatMoney(Number(item.price || 0) * Number(item.quantity || 0)) }}</div>
            <el-button
              link
              type="danger"
              :disabled="Boolean(saving[item.itemId])"
              @click="handleRemove(item)"
            >
              删除
            </el-button>
          </div>
        </div>

        <el-divider />

        <div class="checkout">
          <div class="options">
            <div class="row">
              <span class="label">配送方式</span>
              <el-radio-group
                v-if="checkouts[cart.cartId]"
                v-model="checkouts[cart.cartId].deliveryType"
                :disabled="cart.businessStatus !== 'OPEN'"
              >
                <el-radio v-if="cart.deliveryEnabled" value="DELIVERY">商家配送</el-radio>
                <el-radio v-if="cart.pickupEnabled" value="PICKUP">到店自取</el-radio>
              </el-radio-group>
              <span v-if="!cart.deliveryEnabled && !cart.pickupEnabled" class="tip danger">
                该店铺暂不支持配送与自取，无法下单
              </span>
            </div>

            <div v-if="checkouts[cart.cartId]?.deliveryType === 'DELIVERY'" class="row">
              <span class="label">配送地址</span>
              <el-input
                v-model="checkouts[cart.cartId].address"
                maxlength="255"
                placeholder="例如：3 号宿舍楼 502"
                class="wide-input"
              />
            </div>

            <div class="row">
              <span class="label">备注</span>
              <el-input
                v-model="checkouts[cart.cartId].remark"
                maxlength="255"
                placeholder="口味、餐具等要求（选填）"
                class="wide-input"
              />
            </div>
          </div>

          <div class="summary">
            <div class="line">
              <span>商品金额</span>
              <span class="mono">¥{{ formatMoney(cart.totalAmount) }}</span>
            </div>
            <div class="line">
              <span>配送费</span>
              <span class="mono">¥{{ formatMoney(deliveryFeeOf(cart)) }}</span>
            </div>
            <div class="line total">
              <span>应付金额</span>
              <span class="pay mono">¥{{ formatMoney(payAmountOf(cart)) }}</span>
            </div>
            <el-button
              type="primary"
              size="large"
              class="submit"
              :loading="submitting === cart.cartId"
              :disabled="!canSubmit(cart)"
              @click="openConfirm(cart)"
            >
              提交订单
            </el-button>
            <p class="summary-tip">金额由后端按最新价格与库存计算</p>
          </div>
        </div>
      </el-card>
    </template>

    <el-dialog v-model="confirmVisible" title="确认订单" width="440px">
      <!-- 使用下单前的快照渲染，避免提交后购物车刷新导致弹框闪空数据 -->
      <el-descriptions v-if="confirmSnapshot" :column="1" border size="small">
        <el-descriptions-item label="店铺">{{ confirmSnapshot.shopName }}</el-descriptions-item>
        <el-descriptions-item label="商品金额">
          ¥{{ formatMoney(confirmSnapshot.totalAmount) }}
        </el-descriptions-item>
        <el-descriptions-item label="配送方式">
          {{ DELIVERY_TYPE_TEXT[confirmSnapshot.deliveryType] || '-' }}
        </el-descriptions-item>
        <el-descriptions-item v-if="confirmSnapshot.deliveryType === 'DELIVERY'" label="配送地址">
          {{ confirmSnapshot.address }}
        </el-descriptions-item>
        <el-descriptions-item v-if="confirmSnapshot.remark" label="备注">
          {{ confirmSnapshot.remark }}
        </el-descriptions-item>
        <el-descriptions-item label="配送费">¥{{ formatMoney(confirmSnapshot.deliveryFee) }}</el-descriptions-item>
        <el-descriptions-item label="应付金额">
          <span class="pay mono">¥{{ formatMoney(confirmPay) }}</span>
        </el-descriptions-item>
      </el-descriptions>
      <p class="confirm-tip">提交后菜品与金额以订单详情为准，待支付订单可在“我的订单”中取消。</p>
      <template #footer>
        <el-button @click="confirmVisible = false">再想想</el-button>
        <el-button type="primary" :loading="Boolean(submitting)" @click="submitOrder">确认提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { deleteCartItem, getCart, updateCartItem } from '@/api/cart'
import { createOrder, DELIVERY_TYPE_TEXT } from '@/api/order'
import { apiStatus } from '@/api/mock'
import { isDemoMode } from '@/utils/demo'
import { formatMoney } from '@/utils/format'

const route = useRoute()
const router = useRouter()

const carts = ref([])
const checkouts = ref({})
const loading = ref(true)
const saving = reactive({})
const submitting = ref('')
const confirmVisible = ref(false)
const confirmSnapshot = ref(null)

const highlightShopId = computed(() => route.query.shopId || '')

const hint = computed(() => {
  if (isDemoMode()) return '演示模式：购物车与订单保存在浏览器本地，提交不会产生真实订单'
  if (apiStatus.degraded) return `后端接口暂不可用（${apiStatus.reason}），已降级为演示数据`
  return ''
})

const confirmPay = computed(() => {
  if (!confirmSnapshot.value) return 0
  return round2(
    Number(confirmSnapshot.value.totalAmount || 0) + Number(confirmSnapshot.value.deliveryFee || 0)
  )
})

const round2 = (value) => Math.round(Number(value || 0) * 100) / 100

const SPICY_LEVELS = [
  { value: 0, label: '不辣', type: 'info' },
  { value: 1, label: '微辣', type: 'success' },
  { value: 2, label: '中辣', type: 'warning' },
  { value: 3, label: '超辣', type: 'danger' }
]

function spicyOf(level) {
  return SPICY_LEVELS.find((item) => item.value === Number(level)) || SPICY_LEVELS[0]
}

function defaultCheckout(cart) {
  let deliveryType = ''
  if (cart.deliveryEnabled) {
    deliveryType = 'DELIVERY'
  } else if (cart.pickupEnabled) {
    deliveryType = 'PICKUP'
  }
  return { deliveryType, address: '', remark: '' }
}

async function loadCarts() {
  loading.value = true
  try {
    const data = await getCart()
    const views = Array.isArray(data) ? data : []
    const nextCheckouts = {}
    views.forEach((cart) => {
      nextCheckouts[cart.cartId] = checkouts.value[cart.cartId] || defaultCheckout(cart)
    })
    // 先准备好结算表单再渲染列表，模板里可直接下标访问
    checkouts.value = nextCheckouts
    carts.value = views
  } catch (error) {
    carts.value = []
    checkouts.value = {}
  } finally {
    loading.value = false
  }
}

function replaceCart(view) {
  if (!view) return
  const index = carts.value.findIndex((cart) => cart.cartId === view.cartId)
  if (!view.items || !view.items.length) {
    if (index >= 0) carts.value.splice(index, 1)
    delete checkouts.value[view.cartId]
    return
  }
  if (index >= 0) {
    carts.value.splice(index, 1, view)
  } else {
    carts.value.push(view)
  }
  if (!checkouts.value[view.cartId]) {
    checkouts.value[view.cartId] = defaultCheckout(view)
  }
}

async function handleQuantityChange(item, value, oldValue) {
  if (saving[item.itemId]) return
  const target = Number(value)
  if (!target || target < 1) {
    item.quantity = oldValue || 1
    return
  }
  saving[item.itemId] = true
  try {
    const view = await updateCartItem(item.itemId, target)
    replaceCart(view)
  } catch (error) {
    item.quantity = oldValue || 1
  } finally {
    saving[item.itemId] = false
  }
}

async function handleRemove(item) {
  try {
    await ElMessageBox.confirm(`确定从购物车删除「${item.productName}」吗？`, '删除商品', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch (error) {
    return
  }
  try {
    const view = await deleteCartItem(item.itemId)
    replaceCart(view)
    ElMessage.success('已删除')
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  }
}

function deliveryFeeOf(cart) {
  const checkout = checkouts.value[cart.cartId]
  if (!checkout || checkout.deliveryType !== 'DELIVERY') return 0
  return Number(cart.deliveryFee || 0)
}

function payAmountOf(cart) {
  return round2(Number(cart.totalAmount || 0) + deliveryFeeOf(cart))
}

function canSubmit(cart) {
  const checkout = checkouts.value[cart.cartId]
  if (!checkout) return false
  if (cart.businessStatus !== 'OPEN') return false
  if (!cart.items || !cart.items.length) return false
  if (cart.items.some((item) => item.status !== 1)) return false
  if (!checkout.deliveryType) return false
  if (checkout.deliveryType === 'DELIVERY' && !String(checkout.address || '').trim()) return false
  return true
}

function openConfirm(cart) {
  if (!canSubmit(cart)) {
    if (cart.businessStatus !== 'OPEN') {
      ElMessage.warning('店铺休息中，暂不能下单')
    } else if (cart.items.some((item) => item.status !== 1)) {
      ElMessage.warning('有菜品已下架，请删除后再下单')
    } else if (!checkouts.value[cart.cartId]?.deliveryType) {
      ElMessage.warning('该店铺暂不支持配送与自取')
    } else {
      ElMessage.warning('请填写配送地址')
    }
    return
  }
  const checkout = checkouts.value[cart.cartId]
  confirmSnapshot.value = {
    cartId: cart.cartId,
    shopId: cart.shopId,
    shopName: cart.shopName,
    totalAmount: Number(cart.totalAmount || 0),
    deliveryType: checkout.deliveryType,
    address: checkout.address || '',
    remark: checkout.remark || '',
    deliveryFee: deliveryFeeOf(cart)
  }
  confirmVisible.value = true
}

async function submitOrder() {
  const snapshot = confirmSnapshot.value
  if (!snapshot || submitting.value) return

  submitting.value = snapshot.cartId
  try {
    const order = await createOrder({
      shopId: snapshot.shopId,
      deliveryType: snapshot.deliveryType,
      address: snapshot.deliveryType === 'DELIVERY' ? snapshot.address.trim() : undefined,
      remark: snapshot.remark.trim() || undefined
    })
    confirmVisible.value = false
    ElMessage.success(`下单成功，订单号 ${order.orderNo}`)
    await loadCarts()
    let goPay = false
    try {
      await ElMessageBox.confirm(
        `订单应付 ¥${formatMoney(order.payAmount)}，是否现在去完成模拟支付？`,
        '订单已创建',
        { confirmButtonText: '去支付', cancelButtonText: '稍后支付', type: 'success' }
      )
      goPay = true
    } catch (error) {
      // 用户选择稍后支付，停留在购物车即可
    } finally {
      // 跳转前显式关闭弹框，避免遮罩残留到订单页挡住点击
      ElMessageBox.close()
    }
    if (goPay) {
      await nextTick()
      router.push({ path: '/student/orders', query: { status: 'PENDING_PAYMENT' } })
    }
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  } finally {
    submitting.value = ''
  }
}

onMounted(loadCarts)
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
.skeleton {
  padding: 16px;
  background: #fff;
  border-radius: 14px;
}
.cart-card {
  position: relative;
  overflow: hidden;
  margin-bottom: 16px;
  padding-left: 4px;
}
/* 卡片左侧暖色识别条 */
.cart-card::after {
  content: '';
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 4px;
  background: linear-gradient(180deg, #ffc300 0%, #ff7a00 100%);
  z-index: 1;
  pointer-events: none;
}
.cart-card.highlight {
  border-color: var(--brand-primary);
  box-shadow: 0 0 0 3px rgba(255, 122, 0, 0.14), var(--shadow-card);
}
.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.shop {
  display: flex;
  align-items: center;
  gap: 10px;
}
.shop-name {
  font-size: 16px;
  font-weight: 600;
}
.count {
  color: #909399;
  font-size: 12px;
}
.item {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 12px 8px;
  border-bottom: 1px solid #f2f3f5;
  border-radius: 10px;
  transition: background 0.2s ease;
}
.item:hover {
  background: #fffaf2;
  border-bottom-color: transparent;
}
.item:last-child {
  border-bottom: none;
}
.thumb {
  width: 52px;
  height: 52px;
  border-radius: 8px;
  background: #f0f2f5;
  color: #a8abb2;
  font-size: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.info {
  flex: 1;
  min-width: 0;
}
.name {
  font-size: 14px;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 6px;
}
.unit {
  margin-top: 4px;
  color: #909399;
  font-size: 12px;
}
.subtotal {
  width: 90px;
  text-align: right;
  color: #f56c6c;
  font-weight: 600;
}
.checkout {
  display: flex;
  gap: 24px;
  flex-wrap: wrap;
}
.options {
  flex: 1;
  min-width: 280px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.row {
  display: flex;
  align-items: center;
  gap: 12px;
}
.label {
  width: 68px;
  color: #606266;
  font-size: 13px;
  flex-shrink: 0;
}
.wide-input {
  max-width: 420px;
}
.tip {
  color: #909399;
  font-size: 12px;
}
.tip.danger {
  color: #f56c6c;
}
.summary {
  width: 270px;
  padding: 16px 18px;
  background: linear-gradient(180deg, #fffbf5 0%, #fff3e3 100%);
  border: 1px solid #ffe3c2;
  border-radius: 14px;
  box-shadow: 0 8px 22px rgba(255, 122, 0, 0.12);
}
.line {
  display: flex;
  justify-content: space-between;
  margin-bottom: 8px;
  color: #606266;
  font-size: 13px;
}
.line.total {
  margin: 12px 0;
  padding-top: 10px;
  border-top: 1px dashed #dcdfe6;
  color: #303133;
  font-size: 14px;
}
.pay {
  color: var(--brand-price);
  font-size: 24px;
  font-weight: 700;
  font-family: var(--font-mono);
  font-variant-numeric: tabular-nums;
}
.submit {
  width: 100%;
}
.summary-tip {
  margin: 8px 0 0;
  color: #98a1b3;
  font-size: 12px;
  text-align: center;
}
.confirm-tip {
  margin: 12px 0 0;
  color: #909399;
  font-size: 12px;
}
</style>