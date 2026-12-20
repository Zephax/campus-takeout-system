<template>
  <div class="cart-bar">
    <div class="cb-left">
      <div class="cb-icon">
        <el-icon :size="22"><ShoppingCart /></el-icon>
        <span v-if="quantity > 0" class="cb-badge">{{ quantity > 99 ? '99+' : quantity }}</span>
      </div>
      <div class="cb-info">
        <div class="cb-amount">
          <span class="cb-label">合计</span>
          <span class="cb-price mono">¥{{ formatMoney(amount) }}</span>
        </div>
        <div class="cb-tip">{{ tip }}</div>
      </div>
    </div>
    <el-button type="primary" size="large" class="cb-btn" :disabled="disabled" @click="$emit('checkout')">
      {{ buttonText }}
    </el-button>
  </div>
</template>

<script setup>
import { formatMoney } from '@/utils/format'

defineProps({
  quantity: { type: Number, default: 0 },
  amount: { type: [Number, String], default: 0 },
  tip: { type: String, default: '金额以后端结算为准' },
  disabled: { type: Boolean, default: false },
  buttonText: { type: String, default: '去结算' }
})
defineEmits(['checkout'])
</script>

<style scoped>
.cart-bar {
  position: sticky;
  bottom: 16px;
  z-index: 20;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 12px 18px;
  background: rgba(255, 255, 255, 0.96);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border: 1px solid var(--s-border);
  border-radius: var(--s-radius-lg);
  box-shadow: 0 10px 28px rgba(113, 59, 32, 0.14);
}
.cb-left {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}
.cb-icon {
  position: relative;
  width: 46px;
  height: 46px;
  border-radius: 50%;
  background: linear-gradient(135deg, #ffb52e, #ff8a24);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  box-shadow: 0 6px 14px rgba(255, 138, 36, 0.3);
}
.cb-badge {
  position: absolute;
  top: -4px;
  right: -6px;
  min-width: 18px;
  height: 18px;
  padding: 0 5px;
  border-radius: 999px;
  background: #e0523a;
  color: #fff;
  font-size: 11px;
  font-weight: 700;
  line-height: 18px;
  text-align: center;
}
.cb-info {
  min-width: 0;
}
.cb-amount {
  display: flex;
  align-items: baseline;
  gap: 6px;
}
.cb-label {
  font-size: 12px;
  color: var(--s-text-secondary);
}
.cb-price {
  color: var(--s-orange);
  font-size: 22px;
  font-weight: 800;
  line-height: 1.1;
}
.cb-tip {
  margin-top: 2px;
  font-size: 12px;
  color: var(--s-text-muted);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.cb-btn {
  flex-shrink: 0;
  min-width: 120px;
  height: 44px;
  border-radius: 999px;
}
@media (max-width: 768px) {
  .cart-bar {
    bottom: calc(72px + env(safe-area-inset-bottom));
    padding: 10px 14px;
  }
  .cb-btn {
    min-width: 96px;
    height: 40px;
  }
  .cb-price {
    font-size: 19px;
  }
}
</style>
