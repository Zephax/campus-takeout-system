<template>
  <div class="s-page cart-page">
    <div class="s-page-head">
      <div>
        <h2>购物车</h2>
        <p class="s-sub">共 {{ totalQuantity }} 件商品，核对菜品与金额后选择配送方式提交订单</p>
      </div>
      <div class="head-actions">
        <el-button :loading="loading" @click="loadCarts">刷新</el-button>
        <el-button v-if="carts.length" :loading="clearing" @click="handleClear">清空购物车</el-button>
      </div>
    </div>

    <el-alert v-if="hint" class="hint" :title="hint" type="warning" :closable="false" show-icon />

    <div v-if="loading" class="s-skeleton">
      <el-skeleton :rows="6" animated />
    </div>

    <EmptyState v-else-if="!carts.length" emoji="🛒" title="购物车还是空的" description="去挑点好吃的吧">
      <el-button type="primary" @click="router.push('/student/home')">去逛店铺</el-button>
    </EmptyState>

    <div v-else id="cart-list" class="cart-list">
      <el-card
        v-for="cart in carts"
        :key="cart.cartId"
        class="cart-card"
        :class="{ highlight: highlightShopId && Number(highlightShopId) === Number(cart.shopId), unchecked: !isSelected(cart) }"
        shadow="never"
      >
        <template #header>
          <div class="card-head">
            <div class="shop">
              <el-checkbox
                :model-value="isSelected(cart)"
                @change="(val) => (selected[cart.cartId] = val)"
              />
              <span class="shop-name">{{ cart.shopName || '店铺' }}</span>
              <span class="sc-status" :class="cart.businessStatus === 'OPEN' ? 'open' : 'rest'">
                <span v-if="cart.businessStatus === 'OPEN'" class="sc-dot"></span>
                {{ cart.businessStatus === 'OPEN' ? '营业中' : '已打烊' }}
              </span>
              <span class="count">共 {{ cart.totalQuantity }} 件</span>
            </div>
            <el-button link type="primary" @click="router.push(`/student/shop/${cart.shopId}`)">
              继续加菜
            </el-button>
          </div>
        </template>

        <div class="item-list">
          <div v-for="item in cart.items" :key="item.itemId" class="item">
            <div class="thumb">
              <el-image v-if="item.image" :src="item.image" fit="cover" lazy class="thumb-img">
                <template #error>
                  <span class="thumb-text">{{ (item.productName || '?').slice(0, 1) }}</span>
                </template>
              </el-image>
              <span v-else class="thumb-text">{{ (item.productName || '?').slice(0, 1) }}</span>
            </div>
            <div class="info">
              <div class="name">
                {{ item.productName }}
                <span v-if="item.spicyLevel > 0" class="spicy" :class="'lv' + item.spicyLevel">
                  {{ spicyOf(item.spicyLevel).label }}
                </span>
                <span v-if="item.status !== 1" class="off-tag">已下架</span>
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
              :disabled="!canSubmit(cart) || !isSelected(cart)"
              @click="openConfirm(cart)"
            >
              提交订单
            </el-button>
            <p v-if="!isSelected(cart)" class="summary-tip warn">未勾选该店铺，暂不可提交</p>
            <p v-else class="summary-tip">金额由后端按最新价格与库存计算</p>
          </div>
        </div>
      </el-card>
    </div>

    <!-- 底部结算栏：全选 / 合计 / 结算（整店结算，不改变现有下单接口） -->
    <div v-if="carts.length && !loading" class="bottom-bar">
      <el-checkbox v-model="allSelected" class="bb-check">全选</el-checkbox>
      <div class="bb-info">
        <span class="bb-count">已选 {{ selectedQuantity }} 件</span>
        <span class="bb-total">合计 <span class="mono">¥{{ formatMoney(selectedTotal) }}</span></span>
      </div>
      <el-button
        type="primary"
        size="large"
        class="bb-btn"
        :disabled="!allSelected || clearing"
        @click="handleBottomCheckout"
      >
        去结算
      </el-button>
    </div>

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
import EmptyState from '@/components/student/EmptyState.vue'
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
const clearing = ref(false)
const selected = reactive({})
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

/* —— 勾选逻辑：默认全选；后端按整店结算，取消勾选时禁止提交 —— */
function isSelected(cart) {
  return selected[cart.cartId] !== false
}

const allSelected = computed({
  get: () => carts.value.length > 0 && carts.value.every((cart) => isSelected(cart)),
  set: (val) => {
    carts.value.forEach((cart) => {
      selected[cart.cartId] = val
    })
  }
})

const totalQuantity = computed(() =>
  carts.value.reduce((sum, cart) => sum + Number(cart.totalQuantity || 0), 0)
)
const selectedQuantity = computed(() =>
  carts.value.filter(isSelected).reduce((sum, cart) => sum + Number(cart.totalQuantity || 0), 0)
)
const selectedTotal = computed(() =>
  carts.value.filter(isSelected).reduce((sum, cart) => sum + payAmountOf(cart), 0)
)

async function loadCarts() {
  loading.value = true
  try {
    const data = await getCart()
    const views = Array.isArray(data) ? data : []
    const nextCheckouts = {}
    views.forEach((cart) => {
      nextCheckouts[cart.cartId] = checkouts.value[cart.cartId] || defaultCheckout(cart)
      if (selected[cart.cartId] === undefined) selected[cart.cartId] = true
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
  if (selected[view.cartId] === undefined) selected[view.cartId] = true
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
    window.dispatchEvent(new Event('cart-updated'))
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
    window.dispatchEvent(new Event('cart-updated'))
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  }
}

async function handleClear() {
  if (!carts.value.length || clearing.value) return
  try {
    await ElMessageBox.confirm('确定清空购物车中的全部商品吗？', '清空购物车', {
      type: 'warning',
      confirmButtonText: '清空',
      cancelButtonText: '取消'
    })
  } catch (error) {
    return
  }
  clearing.value = true
  try {
    for (const cart of carts.value) {
      for (const item of cart.items || []) {
        await deleteCartItem(item.itemId)
      }
    }
    ElMessage.success('购物车已清空')
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  } finally {
    clearing.value = false
    await loadCarts()
    window.dispatchEvent(new Event('cart-updated'))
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
  if (!isSelected(cart)) {
    ElMessage.warning('请先勾选该店铺')
    return
  }
  if (!canSubmit(cart)) {
    if (cart.businessStatus !== 'OPEN') {
      ElMessage.warning('店铺已打烊，暂不能下单')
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

function handleBottomCheckout() {
  if (!carts.value.length) return
  if (!allSelected.value) {
    ElMessage.warning('暂不支持部分结算，请勾选全部店铺或删除不需要的商品')
    return
  }
  if (carts.value.length === 1) {
    openConfirm(carts.value[0])
    return
  }
  ElMessage.info('购物车包含多家店铺，请分别在各店铺卡片中提交订单')
  const el = document.querySelector('#cart-list')
  if (el) el.scrollIntoView({ behavior: 'smooth', block: 'start' })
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
    window.dispatchEvent(new Event('cart-updated'))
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
.head-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}
.hint {
  margin-bottom: 14px;
}
.cart-list {
  scroll-margin-top: 84px;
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
  background: linear-gradient(180deg, var(--warm-gold, #ffb547) 0%, var(--warm-orange, #f97316) 100%);
  z-index: 1;
  pointer-events: none;
}
.cart-card.highlight {
  border-color: var(--s-primary);
  box-shadow: 0 0 0 3px rgba(255, 181, 46, 0.2), var(--s-shadow-card);
}
.cart-card.unchecked {
  opacity: 0.72;
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}
.shop {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
.shop-name {
  font-size: 16px;
  font-weight: 700;
  color: var(--s-text-primary);
}
.sc-status {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 2px 9px;
  border-radius: 999px;
  font-size: 11px;
  font-weight: 600;
}
.sc-status.open {
  color: #2f9e44;
  background: #e9f7ec;
}
.sc-status.rest {
  color: var(--s-text-secondary);
  background: #f1f1ee;
}
.sc-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #2f9e44;
}
.count {
  color: var(--s-text-secondary);
  font-size: 12px;
}

.item {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 12px 8px;
  border-bottom: 1px solid #f4efe6;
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
  width: 56px;
  height: 56px;
  border-radius: 12px;
  background: linear-gradient(135deg, #fff6e3, #ffe9c7);
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  flex-shrink: 0;
  aspect-ratio: 1 / 1;
}
.thumb-img {
  width: 100%;
  height: 100%;
}
.thumb-text {
  font-size: 22px;
  font-weight: 800;
  color: #e8a13a;
  opacity: 0.85;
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
  flex-wrap: wrap;
  gap: 6px;
  color: var(--s-text-primary);
}
.spicy {
  padding: 1px 7px;
  border-radius: 6px;
  font-size: 11px;
  font-weight: 600;
}
.spicy.lv1 {
  color: #2f9e44;
  background: #e9f7ec;
}
.spicy.lv2 {
  color: #d97706;
  background: #fef3e2;
}
.spicy.lv3 {
  color: #dc2626;
  background: #fdecec;
}
.off-tag {
  padding: 1px 7px;
  border-radius: 6px;
  font-size: 11px;
  font-weight: 600;
  color: #dc2626;
  background: #fdecec;
}
.unit {
  margin-top: 4px;
  color: var(--s-text-secondary);
  font-size: 12px;
}
.subtotal {
  width: 90px;
  text-align: right;
  color: var(--s-price);
  font-weight: 700;
}
.checkout {
  display: flex;
  gap: 24px;
  flex-wrap: wrap;
  padding-top: 14px;
  border-top: 1px dashed var(--s-border);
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
  color: var(--s-text-secondary);
  font-size: 13px;
  flex-shrink: 0;
}
.wide-input {
  max-width: 420px;
}
.tip {
  color: var(--s-text-secondary);
  font-size: 12px;
}
.tip.danger {
  color: #dc2626;
}
.summary {
  width: 270px;
  padding: 16px 18px;
  background: linear-gradient(180deg, #fffdf9 0%, var(--s-cream) 100%);
  border: 1px solid #f5ddb0;
  border-radius: 14px;
  box-shadow: 0 6px 18px rgba(138, 86, 54, 0.08);
}
.line {
  display: flex;
  justify-content: space-between;
  margin-bottom: 8px;
  color: var(--s-text-secondary);
  font-size: 13px;
}
.line.total {
  margin: 12px 0;
  padding-top: 10px;
  border-top: 1px dashed #e3d2b8;
  color: var(--s-text-primary);
  font-size: 14px;
}
.pay {
  color: var(--s-price);
  font-size: 24px;
  font-weight: 800;
  font-family: var(--font-mono);
  font-variant-numeric: tabular-nums;
}
.submit {
  width: 100%;
}
.summary-tip {
  margin: 8px 0 0;
  color: var(--s-text-muted);
  font-size: 12px;
  text-align: center;
}
.summary-tip.warn {
  color: var(--s-orange);
}
.confirm-tip {
  margin: 12px 0 0;
  color: var(--s-text-secondary);
  font-size: 12px;
}

/* —— 底部结算栏 —— */
.bottom-bar {
  position: sticky;
  bottom: 16px;
  z-index: 20;
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 12px 18px;
  background: linear-gradient(135deg, rgba(255, 253, 249, 0.97) 0%, rgba(255, 248, 239, 0.97) 100%);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border: 1px solid #f7e3b8;
  border-radius: var(--s-radius-lg);
  box-shadow: 0 10px 28px rgba(113, 59, 32, 0.14);
}
.bb-check {
  flex-shrink: 0;
}
.bb-info {
  flex: 1;
  display: flex;
  align-items: baseline;
  justify-content: flex-end;
  gap: 16px;
  min-width: 0;
}
.bb-count {
  color: var(--s-text-secondary);
  font-size: 13px;
}
.bb-total {
  color: var(--s-text-primary);
  font-size: 14px;
}
.bb-total .mono {
  color: var(--s-price);
  font-size: 22px;
  font-weight: 800;
}
.bb-btn {
  flex-shrink: 0;
  min-width: 120px;
  height: 44px;
  border-radius: 999px;
}

@media (max-width: 768px) {
  .checkout {
    gap: 14px;
  }
  .summary {
    width: 100%;
  }
  .bottom-bar {
    bottom: calc(70px + env(safe-area-inset-bottom));
    padding: 10px 12px;
    gap: 10px;
  }
  .bb-btn {
    min-width: 96px;
    height: 40px;
  }
  .bb-count {
    display: none;
  }
  .bb-total .mono {
    font-size: 19px;
  }
  .item {
    flex-wrap: wrap;
  }
  .subtotal {
    width: auto;
  }
}
</style>
