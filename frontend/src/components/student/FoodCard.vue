<template>
  <article class="food-card">
    <div class="fc-cover" @click="$emit('open', product)">
      <el-image v-if="product.image" :src="product.image" fit="cover" lazy class="fc-img">
        <template #error>
          <span class="fc-letter">{{ (product.name || '菜').slice(0, 1) }}</span>
        </template>
      </el-image>
      <span v-else class="fc-letter">{{ (product.name || '菜').slice(0, 1) }}</span>
      <span v-if="product.spicyLevel > 0" class="fc-spicy">{{ spicyLabel }}</span>
      <button
        type="button"
        class="fc-fav"
        :class="{ active: favorited, busy: favoriteBusy }"
        :aria-label="favorited ? '取消收藏' : '收藏菜品'"
        :title="favorited ? '取消收藏' : '收藏菜品'"
        @click.stop="onToggleFav"
      >
        <el-icon><component :is="favorited ? 'StarFilled' : 'Star'" /></el-icon>
      </button>
    </div>

    <div class="fc-body">
      <div class="fc-name" @click="$emit('open', product)">{{ product.name }}</div>
      <div class="fc-desc">{{ product.description || '暂无描述' }}</div>
      <div class="fc-meta">
        <span v-if="product.reviewCount" class="fc-rating">★ {{ Number(product.avgRating).toFixed(1) }}</span>
        <span class="fc-sales">月售 {{ product.sales || 0 }}</span>
        <span v-if="shopName" class="fc-shop">{{ shopName }}</span>
      </div>
      <div class="fc-foot">
        <div class="fc-price">
          <span class="fc-yen">¥</span><span class="mono">{{ formatMoney(product.price) }}</span>
        </div>
        <el-button
          type="primary"
          circle
          size="small"
          class="fc-add"
          :loading="adding"
          :disabled="!canAdd || (product.stock ?? 0) < 1"
          :title="addTip"
          @click.stop="$emit('add', product)"
        >
          <el-icon v-if="!adding"><Plus /></el-icon>
        </el-button>
      </div>
    </div>
  </article>
</template>

<script setup>
import { computed } from 'vue'
import { formatMoney } from '@/utils/format'

const props = defineProps({
  product: { type: Object, required: true },
  shopName: { type: String, default: '' },
  canAdd: { type: Boolean, default: true },
  adding: { type: Boolean, default: false },
  addTip: { type: String, default: '加入购物车' },
  favorited: { type: Boolean, default: false },
  favoriteBusy: { type: Boolean, default: false }
})
const emit = defineEmits(['add', 'open', 'toggle-favorite'])

function onToggleFav() {
  emit('toggle-favorite', props.product)
}

const SPICY = { 1: '微辣', 2: '中辣', 3: '超辣' }
const spicyLabel = computed(() => SPICY[Number(props.product.spicyLevel)] || '')
</script>

<style scoped>
.food-card {
  display: flex;
  flex-direction: column;
  background: linear-gradient(180deg, #ffffff 0%, #fffaf4 100%);
  border: 1px solid #f3e8d8;
  border-radius: var(--s-radius-lg);
  overflow: hidden;
  box-shadow: var(--s-shadow-card);
  transition: transform 0.2s ease, box-shadow 0.2s ease, border-color 0.2s ease;
}
.food-card:hover {
  transform: translateY(-3px);
  border-color: #ffcf8a;
  box-shadow: var(--s-shadow-hover);
}
.fc-cover {
  position: relative;
  width: 100%;
  aspect-ratio: 1 / 1;
  background: linear-gradient(135deg, #fff6e3, #ffe9c7);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  overflow: hidden;
}
.fc-img {
  width: 100%;
  height: 100%;
  display: block;
}
.fc-letter {
  font-size: 44px;
  font-weight: 800;
  color: #e8a13a;
  opacity: 0.85;
}
.fc-spicy {
  position: absolute;
  left: 10px;
  top: 10px;
  padding: 2px 8px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.92);
  color: var(--s-price);
  font-size: 11px;
  font-weight: 700;
}
.fc-fav {
  position: absolute;
  right: 10px;
  top: 8px;
  z-index: 2;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  border: none;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.9);
  color: var(--s-text-muted);
  font-size: 15px;
  cursor: pointer;
  box-shadow: 0 2px 8px rgba(113, 59, 32, 0.12);
  transition: color 0.2s ease, transform 0.2s ease, background 0.2s ease;
}
.fc-fav:hover {
  color: var(--s-orange);
  transform: scale(1.08);
}
.fc-fav.active {
  color: #f5a623;
}
.fc-fav.busy {
  pointer-events: none;
  opacity: 0.6;
}
.fc-body {
  display: flex;
  flex-direction: column;
  flex: 1;
  padding: 12px 14px 14px;
}
.fc-name {
  font-size: 15px;
  font-weight: 700;
  color: var(--s-text-primary);
  cursor: pointer;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.fc-name:hover {
  color: var(--s-orange);
}
.fc-desc {
  margin-top: 4px;
  color: var(--s-text-secondary);
  font-size: 12px;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  overflow: hidden;
  min-height: 18px;
}
.fc-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 8px;
  font-size: 12px;
  color: var(--s-text-muted);
}
.fc-rating {
  color: #b45309;
  font-weight: 700;
}
.fc-shop {
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.fc-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: auto;
  padding-top: 10px;
}
.fc-price {
  color: var(--s-price);
  font-size: 19px;
  font-weight: 800;
  line-height: 1;
}
.fc-yen {
  font-size: 13px;
  margin-right: 1px;
}
.fc-add {
  flex-shrink: 0;
}
</style>