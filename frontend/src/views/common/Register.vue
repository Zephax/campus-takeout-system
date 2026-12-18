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
          <h1 class="slogan">加入我们 · <span class="hl">开启点餐之旅</span></h1>
          <p class="slogan-sub">学生可在线点餐下单，商家可提交入驻申请，审核通过后即可上架菜品</p>
          <div class="foot-row">
            <div class="features">
              <span class="chip">三端协同</span>
              <span class="chip">演示模式免后端</span>
              <span class="chip">AI 点餐助手</span>
            </div>
            <span class="foot-tip">已有 300+ 同学与商家加入</span>
          </div>
        </div>
      </div>
    </section>

    <section class="form-panel">
      <el-card class="auth-card" shadow="never">
        <span class="card-badge">新用户</span>
        <div class="card-head">
          <h3>创建你的账号</h3>
          <p>{{ SITE_TITLE }} · 学生注册 / 商家入驻</p>
        </div>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="handleRegister">
          <el-form-item label="注册身份">
            <el-radio-group v-model="form.role">
              <el-radio-button value="STUDENT">学生</el-radio-button>
              <el-radio-button value="MERCHANT">商家</el-radio-button>
            </el-radio-group>
          </el-form-item>

          <el-form-item label="用户名" prop="username">
            <el-input v-model="form.username" placeholder="3-50 个字符" :prefix-icon="User" size="large" />
          </el-form-item>

          <el-form-item label="密码" prop="password">
            <el-input v-model="form.password" type="password" show-password placeholder="6-32 个字符" :prefix-icon="Lock" size="large" />
          </el-form-item>

          <el-form-item label="确认密码" prop="confirmPassword">
            <el-input v-model="form.confirmPassword" type="password" show-password placeholder="请再次输入密码" :prefix-icon="Lock" size="large" />
          </el-form-item>

          <el-form-item label="昵称" prop="nickname">
            <el-input v-model="form.nickname" placeholder="选填，最长 50 个字符" :prefix-icon="User" size="large" />
          </el-form-item>

          <el-form-item label="手机号" prop="phone">
            <el-input v-model="form.phone" placeholder="选填，11 位手机号" :prefix-icon="Phone" size="large" />
          </el-form-item>

          <template v-if="form.role === 'MERCHANT'">
            <el-form-item label="商家名称" prop="merchantName">
              <el-input v-model="form.merchantName" placeholder="必填，最长 100 个字符" :prefix-icon="Shop" size="large" />
            </el-form-item>
            <el-form-item label="联系电话" prop="contactPhone">
              <el-input v-model="form.contactPhone" placeholder="必填，11 位手机号" :prefix-icon="Phone" size="large" />
            </el-form-item>
          </template>

          <el-button type="primary" class="btn submit-btn" size="large" :loading="loading" @click="handleRegister">
            {{ form.role === 'MERCHANT' ? '提交入驻申请' : '注册' }}
          </el-button>
        </el-form>

        <p class="tip">
          已有账号？
          <router-link class="link" to="/login">立即登录</router-link>
        </p>
      </el-card>
    </section>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Bicycle, Lock, Phone, Shop, User } from '@element-plus/icons-vue'
import { register, registerMerchant } from '@/api/auth'
import { SITE_EN, SITE_NAME, SITE_TITLE } from '@/utils/constants'
import heroFood from '@/assets/login/hero-food.jpg'
import dishRice from '@/assets/login/dish-rice.jpg'
import dishDrink from '@/assets/login/dish-drink.jpg'

const router = useRouter()

const formRef = ref(null)
const loading = ref(false)
const heroFailed = ref(false)
const form = reactive({
  role: 'STUDENT',
  username: '',
  password: '',
  confirmPassword: '',
  nickname: '',
  phone: '',
  merchantName: '',
  contactPhone: ''
})

const validateConfirmPassword = (rule, value, callback) => {
  if (!value) {
    callback(new Error('请再次输入密码'))
  } else if (value !== form.password) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 50, message: '用户名长度需为 3-50 个字符', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度需为 6-32 个字符', trigger: 'blur' }
  ],
  confirmPassword: [{ validator: validateConfirmPassword, trigger: 'blur' }],
  nickname: [{ max: 50, message: '昵称最长 50 个字符', trigger: 'blur' }],
  phone: [{ pattern: /^$|^1\d{10}$/, message: '手机号格式不正确', trigger: 'blur' }],
  merchantName: [
    { required: true, message: '请输入商家名称', trigger: 'blur' },
    { max: 100, message: '商家名称最长 100 个字符', trigger: 'blur' }
  ],
  contactPhone: [
    { required: true, message: '请输入联系电话', trigger: 'blur' },
    { pattern: /^1\d{10}$/, message: '联系电话格式不正确', trigger: 'blur' }
  ]
}

async function handleRegister() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    const base = {
      username: form.username,
      password: form.password,
      nickname: form.nickname,
      phone: form.phone
    }
    if (form.role === 'MERCHANT') {
      await registerMerchant({
        ...base,
        merchantName: form.merchantName,
        contactPhone: form.contactPhone
      })
      ElMessage.success('入驻申请已提交，请等待管理员审核后登录')
    } else {
      await register(base)
      ElMessage.success('注册成功，请登录')
    }
    router.push({ path: '/login', query: { username: form.username } })
  } catch (error) {
    // 真实接口的错误提示由 request.js 统一给出，本页不重复提示
  } finally {
    loading.value = false
  }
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
  font-size: 30px;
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

/* —— 右侧悬浮白色注册卡 —— */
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
  width: 440px;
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
.btn {
  width: 100%;
  margin: 4px 0 0;
}
.submit-btn {
  background: var(--grad-brand-btn);
  border: none;
}
.submit-btn:hover {
  filter: brightness(1.06);
}
.tip {
  margin: 8px 0 0;
  color: #8a9099;
  font-size: 13px;
  text-align: center;
  line-height: 1.5;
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
