<template>
  <section class="auth-brand" aria-hidden="true">
    <span class="ab-circle ab-circle-a"></span>
    <span class="ab-circle ab-circle-b"></span>

    <div class="ab-inner">
      <div class="ab-top">
        <img class="ab-logo" :src="logoImg" alt="福享送" />
        <div class="ab-name">
          <span class="ab-brand">{{ SITE_NAME }}</span>
          <span class="ab-en">{{ SITE_EN }}</span>
        </div>
      </div>

      <h1 class="ab-slogan">{{ slogan }}</h1>

      <div class="ab-stage">
        <img v-show="!failed" class="ab-food" :src="foodImg" alt="校园美食" @error="failed = true" />
        <div v-if="failed" class="ab-food-fallback">🍜</div>
      </div>

      <ul class="ab-points">
        <li v-for="point in points" :key="point">
          <span class="ab-dot"></span>
          <span>{{ point }}</span>
        </li>
      </ul>
    </div>
  </section>
</template>

<script setup>
import { ref } from 'vue'
import { SITE_NAME, SITE_EN } from '@/utils/constants'
import logoImg from '@/assets/logo.png'
import foodImg from '@/assets/login/hero-food.jpg'

defineProps({
  slogan: { type: String, default: '校园美食，即刻送达' }
})

const failed = ref(false)
// 非数值品牌卖点，避免展示未经真实数据支撑的运营数字
const points = ['校园精选美食', '便捷下单', '订单进度可查']
</script>

<style scoped>
.auth-brand {
  position: relative;
  flex: 0 0 50%;
  display: flex;
  align-items: center;
  overflow: hidden;
  background: linear-gradient(160deg, #fff8f1 0%, #ffefe0 60%, #ffe7d2 100%);
}
.ab-circle {
  position: absolute;
  border-radius: 50%;
  background: rgba(242, 140, 69, 0.12);
  pointer-events: none;
}
.ab-circle-a {
  width: 320px;
  height: 320px;
  right: -120px;
  top: -120px;
}
.ab-circle-b {
  width: 200px;
  height: 200px;
  left: -70px;
  bottom: -70px;
  background: rgba(184, 95, 43, 0.08);
}
.ab-inner {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  width: 100%;
  padding: 44px 56px;
  box-sizing: border-box;
}
.ab-top {
  display: flex;
  align-items: center;
  gap: 12px;
}
.ab-logo {
  width: 46px;
  height: 46px;
  border-radius: 13px;
  object-fit: cover;
  box-shadow: 0 6px 16px rgba(184, 95, 43, 0.2);
}
.ab-name {
  display: flex;
  flex-direction: column;
  line-height: 1.2;
}
.ab-brand {
  font-size: 21px;
  font-weight: 800;
  letter-spacing: 1px;
  color: var(--a-text);
}
.ab-en {
  margin-top: 3px;
  font-size: 10px;
  letter-spacing: 3px;
  color: var(--a-text-2);
  font-family: var(--font-mono);
}
.ab-slogan {
  margin: 44px 0 0;
  font-size: 38px;
  font-weight: 800;
  letter-spacing: 1px;
  line-height: 1.3;
  color: var(--a-primary-deep);
}
.ab-stage {
  margin-top: 28px;
  width: min(70%, 420px);
  aspect-ratio: 1;
  align-self: center;
}
.ab-food {
  width: 100%;
  height: 100%;
  object-fit: cover;
  border-radius: 50%;
  border: 8px solid rgba(255, 255, 255, 0.92);
  box-shadow: 0 24px 50px rgba(184, 95, 43, 0.22);
}
.ab-food-fallback {
  width: 100%;
  height: 100%;
  border-radius: 50%;
  border: 8px solid rgba(255, 255, 255, 0.92);
  background: linear-gradient(135deg, #ffe3c2, #f7ab72);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 90px;
  box-shadow: 0 24px 50px rgba(184, 95, 43, 0.22);
}
.ab-points {
  margin: 30px 0 0;
  padding: 0;
  list-style: none;
  display: flex;
  flex-wrap: wrap;
  gap: 10px 22px;
}
.ab-points li {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  color: var(--a-text-2);
}
.ab-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--a-primary);
  flex-shrink: 0;
}

@media (max-width: 1024px) {
  .auth-brand {
    flex-basis: 42%;
  }
  .ab-inner {
    padding: 36px 32px;
  }
  .ab-slogan {
    font-size: 30px;
  }
  .ab-points {
    gap: 10px 14px;
  }
  .ab-points li {
    font-size: 13px;
  }
}
</style>
