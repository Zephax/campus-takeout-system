<template>
  <section class="food-banner">
    <div class="fb-copy">
      <span class="fb-badge">{{ SITE_NAME }} · 校园外卖</span>
      <h1 class="fb-title">{{ title }}</h1>
      <p class="fb-sub">{{ subtitle }}</p>
      <div v-if="$slots.search" class="fb-search">
        <slot name="search" />
      </div>
    </div>

    <div class="fb-art" aria-hidden="true">
      <span class="fb-circle fb-circle-lg"></span>
      <span class="fb-circle fb-circle-sm"></span>
      <img class="fb-food" :src="foodImg" alt="" />
      <img class="fb-logo" :src="logoImg" alt="" />
      <span class="fb-tag fb-tag-a">🍜 面食</span>
      <span class="fb-tag fb-tag-b">🧋 奶茶</span>
    </div>
  </section>
</template>

<script setup>
import { SITE_NAME } from '@/utils/constants'
import logoImg from '@/assets/logo.png'
import foodImg from '@/assets/login/hero-food.jpg'

defineProps({
  title: { type: String, default: '校园美食，一键送达' },
  subtitle: { type: String, default: '好吃的校园外卖，就从福享送开始。' }
})
</script>

<style scoped>
.food-banner {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 32px 36px;
  border-radius: 20px;
  background: linear-gradient(120deg, #fff8e8 0%, #ffefc9 55%, #ffe6ae 100%);
  border: 1px solid #f7e3b8;
  overflow: hidden;
}
.fb-copy {
  position: relative;
  z-index: 1;
  min-width: 0;
  flex: 1;
}
.fb-badge {
  display: inline-flex;
  align-items: center;
  padding: 4px 12px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.88);
  border: 1px solid rgba(255, 181, 71, 0.5);
  color: var(--s-caramel);
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.5px;
}
.fb-title {
  margin: 14px 0 0;
  font-size: 34px;
  font-weight: 800;
  letter-spacing: 1px;
  color: var(--s-brown);
  line-height: 1.25;
}
.fb-sub {
  margin: 10px 0 0;
  font-size: 14px;
  color: #9a6a44;
}
.fb-search {
  margin-top: 20px;
  max-width: 560px;
}

/* —— 右侧装饰：美食圆图 + Logo + 小标签 —— */
.fb-art {
  position: relative;
  width: 240px;
  height: 190px;
  flex-shrink: 0;
}
.fb-circle {
  position: absolute;
  border-radius: 50%;
}
.fb-circle-lg {
  width: 180px;
  height: 180px;
  right: 8px;
  top: 5px;
  background: rgba(255, 181, 46, 0.25);
}
.fb-circle-sm {
  width: 72px;
  height: 72px;
  right: 170px;
  bottom: 4px;
  background: rgba(255, 138, 36, 0.18);
}
.fb-food {
  position: absolute;
  right: 18px;
  top: 15px;
  width: 160px;
  height: 160px;
  border-radius: 50%;
  object-fit: cover;
  border: 6px solid rgba(255, 255, 255, 0.92);
  box-shadow: 0 16px 34px rgba(160, 90, 20, 0.22);
}
.fb-logo {
  position: absolute;
  left: 18px;
  top: 8px;
  width: 58px;
  height: 58px;
  border-radius: 16px;
  object-fit: cover;
  box-shadow: 0 8px 20px rgba(113, 59, 32, 0.22);
  transform: rotate(-6deg);
}
.fb-tag {
  position: absolute;
  padding: 5px 11px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.95);
  border: 1px solid rgba(255, 181, 71, 0.45);
  color: var(--s-caramel);
  font-size: 12px;
  font-weight: 600;
  box-shadow: 0 6px 16px rgba(160, 90, 20, 0.16);
}
.fb-tag-a {
  left: 0;
  bottom: 26px;
}
.fb-tag-b {
  right: 0;
  bottom: 0;
}

@media (max-width: 900px) {
  .fb-art {
    display: none;
  }
  .food-banner {
    padding: 24px 20px;
  }
  .fb-title {
    font-size: 26px;
  }
}
</style>
