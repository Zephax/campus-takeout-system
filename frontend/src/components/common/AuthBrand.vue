<template>
  <section class="auth-brand" aria-label="福享送品牌介绍">
    <div class="ab-inner">
      <header class="ab-top ab-enter ab-d1">
        <div class="ab-lockup">
          <img class="ab-logo" :src="logoImg" alt="福享送标志" />
          <div class="ab-name">
            <span class="ab-brand">{{ SITE_NAME }}</span>
            <span class="ab-en">{{ SITE_EN }}</span>
          </div>
        </div>
        <span class="ab-top-note">校园外卖 · 温暖送达</span>
      </header>

      <div class="ab-copy ab-enter ab-d2">
        <p class="ab-eyebrow">
          <span class="ab-rule" aria-hidden="true"></span>
          CAMPUS FOOD, MADE WARM
        </p>
        <p class="ab-slogan">{{ slogan }}</p>
        <p class="ab-desc">从校园食堂到宿舍门口，让每一份美味都准时抵达。</p>
      </div>

      <div class="ab-stage ab-enter ab-d3">
        <span class="ab-frame" aria-hidden="true"></span>
        <figure class="ab-photo ab-photo-main">
          <img
            v-if="!failed"
            :src="foodImg"
            alt="福享送精选校园美食：拉面、鸡腿饭、炸鸡与冰奶茶"
            @error="failed = true"
          />
          <div v-else class="ab-food-fallback" aria-hidden="true">🍜</div>
        </figure>
        <figure class="ab-photo ab-photo-sub" aria-hidden="true">
          <img :src="sideImg" alt="" />
        </figure>
        <span class="ab-badge">
          <span class="ab-badge-dot" aria-hidden="true"></span>
          今日推荐 · 现做现送
        </span>
      </div>

      <ul class="ab-points ab-enter ab-d4">
        <li v-for="(point, index) in points" :key="point">
          <span class="ab-index" aria-hidden="true">0{{ index + 1 }}</span>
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
import sideImg from '@/assets/login/dish-drink.jpg'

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
  display: flex;
  min-width: 0;
  overflow: hidden;
  background: linear-gradient(155deg, #fdf4e8 0%, var(--a-paper) 52%, #f8e3ca 100%);
}
/* 右上角淡几何圆环，增加编辑感但不过度装饰 */
.auth-brand::before {
  content: '';
  position: absolute;
  right: -190px;
  top: -170px;
  width: 420px;
  height: 420px;
  border: 1px solid rgba(156, 84, 46, 0.14);
  border-radius: 50%;
  pointer-events: none;
}

.ab-inner {
  position: relative;
  z-index: 1;
  flex: 1;
  display: flex;
  flex-direction: column;
  width: 100%;
  padding: 36px clamp(32px, 4vw, 56px) 32px;
  box-sizing: border-box;
}

/* —— 品牌抬头 —— */
.ab-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}
.ab-lockup {
  display: flex;
  align-items: center;
  gap: 11px;
}
.ab-logo {
  width: 40px;
  height: 40px;
  border-radius: 11px;
  object-fit: cover;
  box-shadow:
    0 4px 12px rgba(156, 84, 46, 0.18),
    0 0 0 2px rgba(255, 181, 71, 0.4);
}
.ab-name {
  display: flex;
  flex-direction: column;
  line-height: 1.15;
}
.ab-brand {
  font-size: 20px;
  font-weight: 800;
  letter-spacing: 2px;
  color: var(--a-deep);
}
.ab-en {
  margin-top: 3px;
  font-family: var(--font-mono);
  font-size: 9px;
  letter-spacing: 2.6px;
  color: var(--a-deep-soft);
}
.ab-top-note {
  padding-left: 14px;
  border-left: 1px solid rgba(249, 115, 22, 0.28);
  font-size: 12px;
  letter-spacing: 1px;
  color: var(--a-deep-soft);
  white-space: nowrap;
}

/* —— 品牌文案 —— */
.ab-copy {
  margin-top: clamp(30px, 5.2vh, 56px);
}
.ab-eyebrow {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 0;
  font-family: var(--font-mono);
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 2.4px;
  color: var(--a-deep-soft);
}
.ab-rule {
  width: 26px;
  height: 1px;
  background: var(--a-deep);
  opacity: 0.6;
  flex-shrink: 0;
}
.ab-slogan {
  margin: 14px 0 0;
  font-size: clamp(32px, 3.5vw, 52px);
  font-weight: 700;
  letter-spacing: 1px;
  line-height: 1.22;
  color: var(--a-deep);
}
.ab-desc {
  margin: 16px 0 0;
  max-width: 26em;
  font-size: 15px;
  line-height: 1.85;
  color: var(--a-text-3);
}

/* —— 美食摄影主视觉 —— */
.ab-stage {
  position: relative;
  flex: 1 1 auto;
  min-height: 210px;
  margin-top: clamp(24px, 3.8vh, 38px);
}
.ab-frame {
  position: absolute;
  inset: 14px -14px -14px 14px;
  border: 1px solid rgba(156, 84, 46, 0.22);
  border-radius: 18px;
  pointer-events: none;
}
.ab-photo {
  margin: 0;
  overflow: hidden;
  border-radius: 18px;
}
.ab-photo-main {
  position: absolute;
  inset: 0;
  z-index: 1;
  background: #eeddc9;
  box-shadow: 0 20px 40px -24px rgba(80, 44, 20, 0.35);
}
.ab-photo-main img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: center 55%;
}
.ab-food-fallback {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 72px;
  background: linear-gradient(135deg, #f6d9bb, #eab17c);
}
.ab-photo-sub {
  position: absolute;
  right: 18px;
  bottom: 18px;
  z-index: 2;
  width: clamp(96px, 8vw, 128px);
  aspect-ratio: 1;
  border: 5px solid var(--a-bg);
  border-radius: 16px;
  box-shadow: 0 12px 26px -10px rgba(60, 32, 14, 0.35);
}
.ab-photo-sub img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.ab-badge {
  position: absolute;
  left: 16px;
  top: 16px;
  z-index: 2;
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 7px 12px;
  border-radius: 999px;
  background: rgba(255, 249, 243, 0.94);
  border: 1px solid rgba(255, 181, 71, 0.45);
  color: #6b4024;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.5px;
  box-shadow: 0 6px 16px -8px rgba(60, 32, 14, 0.3);
  backdrop-filter: blur(6px);
  pointer-events: none;
}
.ab-badge-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--a-gold);
  flex-shrink: 0;
}

/* —— 品牌服务特点：编号式文字行，而非图标卡片 —— */
.ab-points {
  display: flex;
  flex-wrap: wrap;
  gap: 10px 26px;
  margin: clamp(22px, 3vh, 30px) 0 0;
  padding: 18px 0 0;
  list-style: none;
  border-top: 1px solid rgba(156, 84, 46, 0.16);
}
.ab-points li {
  display: inline-flex;
  align-items: baseline;
  gap: 7px;
  font-size: 13px;
  letter-spacing: 0.2px;
  color: #6f6154;
}
.ab-index {
  font-family: var(--font-mono);
  font-size: 10px;
  letter-spacing: 1px;
  color: var(--a-deep);
  opacity: 0.75;
}

/* —— 轻量渐入 —— */
.ab-enter {
  animation: abRise 0.38s cubic-bezier(0.22, 0.61, 0.36, 1) both;
}
.ab-d1 {
  animation-delay: 0.02s;
}
.ab-d2 {
  animation-delay: 0.08s;
}
.ab-d3 {
  animation-delay: 0.14s;
}
.ab-d4 {
  animation-delay: 0.2s;
}
@keyframes abRise {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@media (prefers-reduced-motion: reduce) {
  .ab-enter {
    animation: none;
  }
}

/* —— 平板端 —— */
@media (max-width: 1100px) {
  .ab-inner {
    padding: 28px clamp(22px, 3vw, 36px) 26px;
  }
  .ab-top-note {
    display: none;
  }
  .ab-copy {
    margin-top: clamp(22px, 4vh, 36px);
  }
  .ab-slogan {
    font-size: clamp(28px, 3.2vw, 38px);
  }
  .ab-desc {
    font-size: 14px;
    margin-top: 12px;
  }
  .ab-photo-sub {
    right: 12px;
    bottom: 12px;
    width: 92px;
    border-width: 4px;
  }
  .ab-points {
    gap: 8px 18px;
    padding-top: 14px;
  }
  .ab-points li {
    font-size: 12px;
  }
}

/* 矮屏桌面：隐藏副图，给主图留空间 */
@media (max-height: 720px) and (min-width: 768px) {
  .ab-photo-sub {
    display: none;
  }
  .ab-copy {
    margin-top: 22px;
  }
  .ab-stage {
    min-height: 170px;
    margin-top: 20px;
  }
}

/* —— 手机端：品牌区位于表单下方，转为紧凑横幅 —— */
@media (max-width: 767px) {
  .auth-brand::before {
    display: none;
  }
  .ab-inner {
    padding: 28px 20px 34px;
  }
  .ab-copy {
    margin-top: 24px;
  }
  .ab-slogan {
    font-size: 28px;
  }
  .ab-desc {
    margin-top: 10px;
  }
  .ab-stage {
    flex: none;
    height: 190px;
    min-height: 0;
    margin-top: 20px;
  }
  .ab-frame {
    display: none;
  }
  .ab-photo-sub {
    width: 82px;
    right: 12px;
    bottom: 12px;
  }
  .ab-badge {
    left: 12px;
    top: 12px;
    padding: 6px 10px;
    font-size: 11px;
  }
  .ab-points {
    margin-top: 20px;
    padding-top: 14px;
  }
}
</style>
