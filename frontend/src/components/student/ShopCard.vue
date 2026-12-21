<template>
  <article
    class="shop-card"
    :class="{ closed: shop.businessStatus !== 'OPEN' }"
    role="button"
    tabindex="0"
    @click="$emit('open', shop)"
    @keydown.enter="$emit('open', shop)"
  >
    <button
      type="button"
      class="sc-fav"
      :class="{ active: favorited, busy: favoriteBusy }"
      :aria-label="favorited ? '取消收藏' : '收藏店铺'"
      :title="favorited ? '取消收藏' : '收藏店铺'"
      @click.stop="onToggleFav"
    >
      <el-icon><component :is="favorited ? 'StarFilled' : 'Star'" /></el-icon>
    </button>
    <div class="sc-head">
      <div class="sc-logo" :style="{ background: logoBg }">
        <el-image v-if="shop.logo" :src="shop.logo" fit="cover" lazy class="sc-logo-img">
          <template #error>
            <span>{{ (shop.shopName || '店').slice(0, 1) }}</span>
          </template>
        </el-image>
        <span v-else>{{ (shop.shopName || '店').slice(0, 1) }}</span>
      </div>
      <div class="sc-main">
        <div class="sc-name-line">
          <span class="sc-name">{{ shop.shopName }}</span>
          <span class="sc-status" :class="shop.businessStatus === 'OPEN' ? 'open' : 'rest'">
            <span v-if="shop.businessStatus === 'OPEN'" class="sc-dot"></span>
            {{ shop.businessStatus === 'OPEN' ? '营业中' : '已打烊' }}
          </span>
        </div>
        <div class="sc-meta">
          <span v-if="rating" class="sc-rating">★ {{ rating }}</span>
          <span v-if="sales" class="sc-sales">月售 {{ sales }}</span>
          <span class="sc-addr">
            <el-icon><Location /></el-icon>
            {{ shop.address || '校内' }}
          </span>
        </div>
      </div>
    </div>

    <p class="sc-desc">{{ shop.description || '暂无简介' }}</p>

    <div class="sc-foot">
      <div class="sc-tags">
        <span v-if="shop.deliveryEnabled" class="sc-tag">商家配送 ¥{{ formatMoney(shop.deliveryFee) }}</span>
        <span v-if="shop.pickupEnabled" class="sc-tag">到店自取</span>
        <span v-if="!shop.deliveryEnabled && !shop.pickupEnabled" class="sc-tag off">暂不接单</span>
      </div>
      <span class="sc-enter">进店点餐 <el-icon><Right /></el-icon></span>
    </div>
  </article>
</template>

<script setup>
import { computed } from 'vue'
import { formatMoney } from '@/utils/format'

const props = defineProps({
  shop: { type: Object, required: true },
  rating: { type: String, default: '' },
  sales: { type: Number, default: 0 },
  favorited: { type: Boolean, default: false },
  favoriteBusy: { type: Boolean, default: false }
})
const emit = defineEmits(['open', 'toggle-favorite'])

function onToggleFav() {
  emit('toggle-favorite', props.shop)
}

const LOGO_BG = ['#f97316', '#ffb547', '#e85d3f', '#c2571a', '#e5895c', '#8a5636']
const logoBg = computed(() => LOGO_BG[Number(props.shop.id || 0) % LOGO_BG.length])
</script>

<style scoped>
.shop-card {
  position: relative;
  display: flex;
  flex-direction: column;
  height: 100%;
  padding: 18px;
  background: linear-gradient(180deg, #ffffff 0%, #fffaf4 100%);
  border: 1px solid #f3e8d8;
  border-radius: var(--s-radius-lg);
  box-shadow: var(--s-shadow-card);
  cursor: pointer;
  transition: transform 0.2s ease, box-shadow 0.2s ease, border-color 0.2s ease;
  outline: none;
}
.shop-card:hover,
.shop-card:focus-visible {
  transform: translateY(-3px);
  border-color: #ffcf8a;
  box-shadow: var(--s-shadow-hover);
}
.sc-fav {
  position: absolute;
  top: 12px;
  right: 12px;
  z-index: 2;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  border: none;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.9);
  color: var(--s-text-muted);
  font-size: 16px;
  cursor: pointer;
  box-shadow: 0 2px 8px rgba(113, 59, 32, 0.12);
  transition: color 0.2s ease, transform 0.2s ease, background 0.2s ease;
}
.sc-fav:hover {
  color: var(--s-orange);
  transform: scale(1.08);
}
.sc-fav.active {
  color: #f5a623;
}
.sc-fav.busy {
  pointer-events: none;
  opacity: 0.6;
}
.sc-head {
  display: flex;
  gap: 12px;
  align-items: center;
}
.sc-logo {
  width: 52px;
  height: 52px;
  border-radius: 14px;
  color: #fff;
  font-size: 22px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  overflow: hidden;
}
.sc-logo-img {
  width: 100%;
  height: 100%;
  display: block;
}
.sc-main {
  min-width: 0;
  flex: 1;
}
.sc-name-line {
  display: flex;
  align-items: center;
  gap: 8px;
}
.sc-name {
  font-size: 16px;
  font-weight: 700;
  color: var(--s-text-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.sc-status {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  flex-shrink: 0;
  padding: 2px 8px;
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
.sc-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 6px;
  font-size: 12px;
  color: var(--s-text-secondary);
}
.sc-rating {
  color: var(--s-orange);
  font-weight: 700;
}
.sc-addr {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.sc-desc {
  margin: 12px 0 0;
  color: var(--s-text-secondary);
  font-size: 13px;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  min-height: 42px;
}
.sc-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px dashed var(--s-border);
}
.sc-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
.sc-tag {
  padding: 3px 9px;
  border-radius: 6px;
  background: #fff4dd;
  color: var(--s-caramel);
  font-size: 11px;
  font-weight: 600;
}
.sc-tag.off {
  background: #fdecec;
  color: #d64545;
}
.sc-enter {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  flex-shrink: 0;
  color: var(--s-orange);
  font-size: 13px;
  font-weight: 700;
}
.shop-card.closed .sc-enter {
  color: var(--s-text-muted);
}
</style>