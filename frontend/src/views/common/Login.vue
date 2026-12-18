<template>
  <div class="auth-page">
    <span class="glow glow-a"></span>
    <span class="glow glow-b"></span>

    <section class="poster-panel">
      <div class="poster-inner">
        <div class="brand-top">
          <div class="logo">{{ SITE_NAME.slice(0, 1) }}</div>
          <div class="brand-text">
            <h2>{{ SITE_NAME }}</h2>
            <p class="brand-en">{{ SITE_EN }}</p>
          </div>
        </div>

        <div class="hero-stage">
          <div class="hero-halo"></div>
          <div class="hero-ring"></div>

          <img
            v-show="!heroFailed"
            class="hero-food"
            :src="heroFood"
            alt="美食主视觉"
            @error="heroFailed = true"
          />
          <div v-if="heroFailed" class="hero-fallback">
            <span>🍜</span>
          </div>

          <!-- 漂浮外卖元素：外层缓慢浮动，内层 hover 放大 -->
          <div class="float-item rating-item">
            <div class="bubble">
              <span class="star">★</span>
              <div class="bubble-text">
                <div class="bubble-main">4.8 分</div>
                <div class="bubble-sub">月售 2000+</div>
              </div>
            </div>
          </div>

          <div class="float-item coupon-item">
            <div class="bubble coupon">满 20 减 5</div>
          </div>

          <div class="float-item rider-item">
            <div class="bubble rider">
              <el-icon><Bicycle /></el-icon>
              <span>30 分钟送达</span>
            </div>
          </div>

          <div class="float-item order-item">
            <div class="bubble order">
              <img class="order-thumb" :src="dishRice" alt="" />
              <div class="bubble-text">
                <div class="bubble-main">订单已送达</div>
                <div class="bubble-sub">骑手已完成配送</div>
              </div>
            </div>
          </div>

          <div class="float-item drink-item">
            <div class="bubble drink">
              <img class="drink-thumb" :src="dishDrink" alt="" />
            </div>
          </div>
        </div>

        <div class="poster-foot">
          <h1 class="slogan">校园点餐 · <span class="hl">一端搞定</span></h1>
          <p class="slogan-sub">学生点餐 · 商家入驻 · 平台管理，三端协同的校园外卖系统</p>
          <div class="foot-row">
            <div class="features">
              <span class="chip">三端协同</span>
              <span class="chip">演示模式免后端</span>
              <span class="chip">AI 点餐助手</span>
            </div>
            <span class="foot-tip">今日已服务 1,286 位同学</span>
          </div>
        </div>
      </div>
    </section>

    <section class="form-panel">
      <el-card class="auth-card" shadow="never">
        <span class="card-badge">欢迎回来</span>
        <div class="card-head">
          <h3>今天想吃点什么？</h3>
          <p>{{ SITE_TITLE }} · 登录后开始点餐</p>
        </div>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="handleLogin">
          <el-form-item label="用户名" prop="username">
            <el-input v-model="form.username" placeholder="请输入用户名" :prefix-icon="User" size="large" />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              type="password"
              show-password
              placeholder="请输入密码"
              :prefix-icon="Lock"
              size="large"
              @keyup.enter="handleLogin"
            />
          </el-form-item>
          <!-- 演示账号快捷填充：点击仅填入用户名/密码，不发起登录请求 -->
          <div class="demo-accounts">
            <span class="demo-label">演示账号</span>
            <div class="demo-chips">
              <el-button size="small" round class="demo-fill" @click="fillAccount('student1')">
                学生 student1
              </el-button>
              <el-button size="small" round class="demo-fill" @click="fillAccount('merchant1')">
                商家 merchant1
              </el-button>
              <el-button size="small" round class="demo-fill" @click="fillAccount('admin')">
                管理员 admin
              </el-button>
            </div>
          </div>

          <el-button type="primary" class="btn login-btn" size="large" :loading="loading" @click="handleLogin">
            登录
          </el-button>
          <el-button class="btn demo-btn" size="large" :disabled="loading" @click="handleDemo">
            使用演示数据进入（无需后端）
          </el-button>
        </el-form>

        <p class="tip">演示模式使用浏览器本地假数据，可完整体验点餐、下单与模拟支付</p>
        <p class="tip">还没有账号？<router-link class="link" to="/register">立即注册</router-link></p>
      </el-card>
    </section>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Bicycle, Lock, User } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { login } from '@/api/auth'
import { setDemoMode } from '@/utils/demo'
import { SITE_EN, SITE_NAME, SITE_TITLE } from '@/utils/constants'
import heroFood from '@/assets/login/hero-food.jpg'
import dishRice from '@/assets/login/dish-rice.jpg'
import dishDrink from '@/assets/login/dish-drink.jpg'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const formRef = ref(null)
const loading = ref(false)
const heroFailed = ref(false)
const form = reactive({ username: 'student1', password: '123456' })
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const redirect = () => route.query.redirect || userStore.homePath

/** 演示账号快捷填充：仅赋值表单，不触发登录 */
function fillAccount(username) {
  form.username = username
  form.password = '123456'
}

async function handleLogin() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    const data = await login(form)
    setDemoMode(false)
    userStore.setToken(data.token)
    if (data.userInfo) {
      userStore.setUserInfo(data.userInfo)
    }
    ElMessage.success('登录成功')
    router.push(redirect())
  } catch (error) {
    // 真实接口的错误提示由 request.js 统一给出；后端未启动时请使用演示模式
  } finally {
    loading.value = false
  }
}

function handleDemo() {
  // 关键：演示模式下所有 api 直接返回本地假数据，不发请求，
  // 避免用假 token 请求受保护接口被 401 登出。
  setDemoMode(true)
  userStore.setToken('demo-token')
  userStore.setUserInfo({ id: 0, username: 'demo', nickname: '演示同学', role: 'STUDENT' })
  ElMessage.success('已进入演示模式')
  router.push(redirect())
}
</script>

<style scoped>
/* —— 整页：暖色渐变 + 淡网格 + 暖光斑 —— */
.auth-page {
  position: relative;
  height: 100%;
  display: flex;
  overflow: hidden;
  background: linear-gradient(135deg, #fff6e5 0%, #ffe2b8 50%, #ffd08a 100%);
}
.auth-page::before {
  content: '';
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(255, 138, 0, 0.05) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 138, 0, 0.05) 1px, transparent 1px);
  background-size: 44px 44px;
  pointer-events: none;
}
.auth-page::after {
  content: '';
  position: absolute;
  inset: 0;
  z-index: 0;
  background: radial-gradient(ellipse at center, transparent 55%, rgba(190, 105, 15, 0.12) 100%);
  pointer-events: none;
}
.glow {
  position: absolute;
  border-radius: 50%;
  pointer-events: none;
}
.glow-a {
  width: 430px;
  height: 430px;
  right: -130px;
  top: -150px;
  background: radial-gradient(circle, rgba(255, 195, 0, 0.3), transparent 70%);
}
.glow-b {
  width: 380px;
  height: 380px;
  left: 28%;
  bottom: -150px;
  background: radial-gradient(circle, rgba(255, 122, 0, 0.22), transparent 70%);
}

/* —— 左侧美食海报主视觉区 —— */
.poster-panel {
  position: relative;
  z-index: 1;
  flex: 0 0 57%;
  display: flex;
  align-items: center;
  overflow: hidden;
}
.poster-inner {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  width: 100%;
  height: 100%;
  padding: 34px 44px 28px;
}
.brand-top {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-shrink: 0;
}
.logo {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  background: var(--grad-brand);
  color: #fff;
  font-size: 21px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 6px 16px rgba(255, 138, 0, 0.35);
}
.brand-text h2 {
  margin: 0;
  font-size: 19px;
  letter-spacing: 1px;
  color: #4a2c0f;
}
.brand-en {
  margin: 3px 0 0;
  font-size: 10px;
  letter-spacing: 3px;
  font-family: var(--font-mono);
  color: #b07a3c;
}

/* —— 主视觉舞台：圆形大图 + 光晕 + 漂浮气泡 —— */
.hero-stage {
  position: relative;
  flex: 1;
  min-height: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 8px 0;
}
.hero-halo {
  position: absolute;
  width: min(82%, 580px);
  aspect-ratio: 1;
  border-radius: 50%;
  background: radial-gradient(
    circle,
    rgba(255, 255, 255, 0.8) 0%,
    rgba(255, 233, 190, 0.55) 45%,
    transparent 72%
  );
  filter: blur(2px);
  pointer-events: none;
}
.hero-ring {
  position: absolute;
  width: min(80%, 560px);
  aspect-ratio: 1;
  border-radius: 50%;
  border: 1.5px dashed rgba(255, 255, 255, 0.7);
  animation: spin 40s linear infinite;
  pointer-events: none;
}
.hero-ring::before {
  content: '';
  position: absolute;
  top: -4px;
  left: 50%;
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--brand-cyan);
  box-shadow: 0 0 10px var(--brand-cyan);
}
.hero-food {
  position: relative;
  width: min(72%, 500px);
  aspect-ratio: 1;
  object-fit: cover;
  border-radius: 50%;
  border: 8px solid rgba(255, 255, 255, 0.88);
  box-shadow:
    0 30px 60px rgba(180, 100, 10, 0.28),
    0 8px 24px rgba(255, 122, 0, 0.18);
  animation: floatY 7s ease-in-out infinite;
}
.hero-fallback {
  position: relative;
  width: min(72%, 500px);
  aspect-ratio: 1;
  border-radius: 50%;
  border: 8px solid rgba(255, 255, 255, 0.88);
  background: radial-gradient(circle at 35% 30%, #ffd98a, #ff9a2e 60%, #ff7a00);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 110px;
  box-shadow: 0 30px 60px rgba(180, 100, 10, 0.28);
  animation: floatY 7s ease-in-out infinite;
}

/* —— 漂浮气泡（外层动画 / 内层 hover 放大） —— */
.float-item {
  position: absolute;
  z-index: 2;
}
.float-item > .bubble {
  transition: transform 0.25s ease, box-shadow 0.25s ease;
}
.float-item:hover > .bubble {
  transform: scale(1.07);
}
.bubble {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 9px 13px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.95);
  border: 1px solid rgba(255, 255, 255, 0.9);
  box-shadow: 0 14px 30px rgba(120, 60, 5, 0.22);
  backdrop-filter: blur(6px);
  -webkit-backdrop-filter: blur(6px);
}
.bubble-text {
  line-height: 1.25;
}
.bubble-main {
  font-size: 13px;
  font-weight: 700;
  color: #3d2a12;
}
.bubble-sub {
  font-size: 11px;
  color: #a08050;
}
.star {
  color: #ffb020;
  font-size: 15px;
}
.rating-item {
  top: 8%;
  right: 10%;
  animation: floatSoft 6.4s ease-in-out infinite;
  --tilt: 3deg;
}
.rating-item .bubble {
  padding: 11px 15px;
  gap: 9px;
}
.rating-item .bubble-main {
  font-size: 14px;
}
.rating-item .bubble-sub {
  font-size: 12px;
}
.rating-item .star {
  font-size: 17px;
}
.coupon-item {
  top: 20%;
  left: 8%;
  animation: floatSoft 7.2s ease-in-out -2.2s infinite;
  --tilt: -5deg;
}
.bubble.coupon {
  background: linear-gradient(135deg, #ff8a00, #ff5a1f);
  color: #fff;
  font-size: 13px;
  font-weight: 700;
  letter-spacing: 1px;
  padding: 8px 14px;
  border: none;
  border-radius: 10px;
  box-shadow: 0 10px 22px rgba(255, 100, 20, 0.35);
}
.rider-item {
  bottom: 32%;
  right: 8%;
  animation: floatSoft 7.8s ease-in-out -3.4s infinite;
  --tilt: 2deg;
}
.bubble.rider {
  font-size: 12px;
  font-weight: 600;
  color: #6b4a20;
  gap: 6px;
}
.bubble.rider .el-icon {
  color: var(--brand-primary);
  font-size: 16px;
}
.order-item {
  bottom: 6%;
  left: 10%;
  animation: floatSoft 6.8s ease-in-out -1.2s infinite;
  --tilt: -2deg;
}
.order-item .order-thumb {
  width: 46px;
  height: 46px;
}
.order-item .bubble-main {
  font-size: 14px;
}
.order-thumb {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  object-fit: cover;
  box-shadow: 0 2px 8px rgba(160, 90, 10, 0.2);
}
.drink-item {
  bottom: 8%;
  right: 12%;
  animation: floatSoft 8s ease-in-out -4s infinite;
  --tilt: 0deg;
}
.bubble.drink {
  padding: 5px;
  border-radius: 50%;
}
.drink-thumb {
  width: 54px;
  height: 54px;
  border-radius: 50%;
  object-fit: cover;
  display: block;
}

/* —— 海报底部品牌文案 —— */
.poster-foot {
  flex-shrink: 0;
  padding-bottom: 4px;
}
.slogan {
  position: relative;
  isolation: isolate;
  margin: 0;
  font-size: 34px;
  font-weight: 800;
  letter-spacing: 1px;
  color: #4a2c0f;
}
.hl {
  position: relative;
  display: inline-block;
}
.hl::after {
  content: '';
  position: absolute;
  left: -3px;
  right: -3px;
  bottom: 4px;
  height: 10px;
  border-radius: 5px;
  background: linear-gradient(90deg, rgba(255, 150, 40, 0.55), rgba(255, 200, 60, 0.4));
  transform: skewX(-10deg);
  z-index: -1;
}
.slogan-sub {
  margin: 8px 0 0;
  font-size: 13px;
  color: #8a6234;
}
.foot-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 14px;
}
.features {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}
.foot-tip {
  flex-shrink: 0;
  font-size: 12px;
  color: #a0764c;
  font-family: var(--font-mono);
  letter-spacing: 0.5px;
}
.chip {
  padding: 5px 13px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.65);
  border: 1px solid rgba(255, 160, 60, 0.45);
  color: #b35600;
  font-size: 12px;
  font-weight: 600;
  backdrop-filter: blur(4px);
}

/* —— 右侧悬浮白色登录卡 —— */
.form-panel {
  position: relative;
  z-index: 1;
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 32px 40px 32px 16px;
  overflow-y: auto;
}
.auth-card {
  position: relative;
  width: 420px;
  max-width: 100%;
  border-radius: 20px;
  border: 1px solid transparent;
  background:
    linear-gradient(#fff, #fff) padding-box,
    linear-gradient(135deg, rgba(255, 190, 40, 0.85), rgba(255, 122, 0, 0.3) 45%, rgba(255, 190, 40, 0.25))
      border-box;
  box-shadow:
    0 28px 64px rgba(160, 90, 10, 0.22),
    0 4px 14px rgba(160, 90, 10, 0.08);
  transition: box-shadow 0.25s ease;
  animation: cardIn 0.5s ease both;
}
.auth-card :deep(.el-card__body) {
  padding: 30px 32px 24px;
}
.card-badge {
  display: inline-flex;
  align-items: center;
  padding: 3px 11px;
  border-radius: 999px;
  background: #fff2e5;
  color: var(--brand-primary-strong);
  font-size: 12px;
  font-weight: 600;
  margin-bottom: 12px;
}
.card-head {
  margin-bottom: 18px;
}
.card-head h3 {
  margin: 0 0 6px;
  font-size: 22px;
  color: var(--text-primary);
}
.card-head p {
  margin: 0;
  color: var(--text-secondary);
  font-size: 13px;
}
/* 输入框聚焦：橙色光圈 */
.auth-card :deep(.el-input__wrapper.is-focus) {
  box-shadow:
    0 0 0 1px var(--brand-primary) inset,
    0 0 0 3px rgba(255, 122, 0, 0.18) !important;
}
/* 演示账号快填 */
.demo-accounts {
  margin: 2px 0 16px;
}
.demo-label {
  display: block;
  margin-bottom: 8px;
  font-size: 12px;
  color: var(--text-secondary);
}
.demo-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.demo-fill {
  height: 28px;
  padding: 0 13px;
  margin: 0;
  font-size: 12px;
  border-color: #ffd8a8;
  color: var(--brand-primary-strong);
  background: #fff;
}
.demo-fill:hover {
  border-color: var(--brand-primary);
  background: #fff8f0;
  color: var(--brand-primary);
}
.btn {
  width: 100%;
  margin: 0 0 12px;
}
.btn + .btn {
  margin-left: 0;
}
.login-btn {
  background: var(--grad-brand-btn);
  border: none;
}
.login-btn:hover {
  filter: brightness(1.06);
}
.demo-btn {
  border-color: #ffd8a8;
  color: var(--brand-primary-strong);
  background: #fff;
}
.demo-btn:hover {
  border-color: var(--brand-primary);
  background: #fff8f0;
  color: var(--brand-primary);
}
.tip {
  margin: 10px 0 0;
  color: #8a9099;
  font-size: 12px;
  text-align: center;
  line-height: 1.6;
}
.link {
  color: var(--brand-blue);
  font-weight: 600;
}
.link:hover {
  text-decoration: underline;
}

/* —— 动效 —— */
@keyframes floatY {
  0%,
  100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(-14px);
  }
}
@keyframes floatSoft {
  0%,
  100% {
    transform: translateY(0) rotate(var(--tilt, 0deg));
  }
  50% {
    transform: translateY(-10px) rotate(var(--tilt, 0deg));
  }
}
@keyframes cardIn {
  from {
    opacity: 0;
    transform: translateY(22px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}
@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

/* —— 窄屏：隐藏左侧美食主视觉，表单居中占满 —— */
@media (max-width: 900px) {
  .poster-panel {
    display: none;
  }
  .form-panel {
    padding: 20px;
  }
}
</style>
