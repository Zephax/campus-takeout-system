<template>
  <div class="auth-page">
    <span class="orb orb-a"></span>
    <span class="orb orb-b"></span>

    <section class="brand-panel">
      <div class="deco deco-1"></div>
      <div class="deco deco-2"></div>
      <div class="deco deco-3"></div>
      <div class="brand-inner">
        <div class="brand-top">
          <div class="logo">{{ SITE_NAME.slice(0, 1) }}</div>
          <div class="brand-text">
            <h2>{{ SITE_NAME }}</h2>
            <p class="brand-en">{{ SITE_EN }}</p>
          </div>
        </div>

        <div class="brand-main">
          <h1>校园点餐<br />一端搞定</h1>
          <p>学生点餐 · 商家入驻 · 平台管理，三端协同的校园外卖系统</p>
          <div class="features">
            <span class="chip">三端协同</span>
            <span class="chip">演示模式免后端</span>
            <span class="chip">AI 点餐助手</span>
          </div>
        </div>

        <p class="brand-foot">{{ SITE_TITLE }}</p>
      </div>
    </section>

    <section class="form-panel">
      <el-card class="auth-card" shadow="never">
        <div class="card-head">
          <h3>欢迎登录</h3>
          <p>{{ SITE_TITLE }}</p>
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
import { Lock, User } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { login } from '@/api/auth'
import { setDemoMode } from '@/utils/demo'
import { SITE_EN, SITE_NAME, SITE_TITLE } from '@/utils/constants'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const formRef = ref(null)
const loading = ref(false)
const form = reactive({ username: 'student1', password: '123456' })
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const redirect = () => route.query.redirect || userStore.homePath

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
/* —— 整页暖白渐变 + 淡暖网格 + 柔和暖色光斑 —— */
.auth-page {
  position: relative;
  height: 100%;
  display: flex;
  overflow: hidden;
  background: linear-gradient(135deg, #fffbf5 0%, #fff3e3 100%);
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
.orb {
  position: absolute;
  border-radius: 50%;
  pointer-events: none;
}
.orb-a {
  width: 340px;
  height: 340px;
  right: -90px;
  top: -110px;
  background: radial-gradient(circle, rgba(255, 195, 0, 0.22), transparent 70%);
}
.orb-b {
  width: 300px;
  height: 300px;
  left: -80px;
  bottom: -90px;
  background: radial-gradient(circle, rgba(255, 122, 0, 0.16), transparent 70%);
}

/* —— 左侧品牌栏：暖黄→橙渐变面板 —— */
.brand-panel {
  position: relative;
  flex: 0 0 45%;
  display: flex;
  align-items: center;
  overflow: hidden;
  background: linear-gradient(135deg, #ffc300 0%, #ff8a00 100%);
  color: #fff;
}
.brand-panel::before {
  content: '';
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.12) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.12) 1px, transparent 1px);
  background-size: 40px 40px;
  animation: gridShift 18s linear infinite;
  pointer-events: none;
}
.deco {
  position: absolute;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.12);
  pointer-events: none;
}
.deco-1 {
  width: 340px;
  height: 340px;
  right: -120px;
  top: -120px;
}
.deco-2 {
  width: 200px;
  height: 200px;
  left: -70px;
  bottom: -70px;
  background: rgba(255, 255, 255, 0.1);
}
.deco-3 {
  width: 90px;
  height: 90px;
  right: 18%;
  bottom: 16%;
  background: rgba(255, 255, 255, 0.08);
  animation: drift 9s ease-in-out infinite;
}
.brand-inner {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  width: 100%;
  min-height: 100%;
  padding: 56px 52px;
}
.brand-top {
  display: flex;
  align-items: center;
  gap: 12px;
}
.logo {
  width: 46px;
  height: 46px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.2);
  border: 1px solid rgba(255, 255, 255, 0.45);
  color: #fff;
  font-size: 22px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 8px 22px rgba(0, 0, 0, 0.18);
}
.brand-text h2 {
  margin: 0;
  font-size: 20px;
  letter-spacing: 1px;
}
.brand-en {
  margin: 3px 0 0;
  font-size: 10px;
  letter-spacing: 3px;
  font-family: var(--font-mono);
  opacity: 0.75;
}
.brand-main {
  margin-top: 56px;
}
.brand-main h1 {
  margin: 0;
  font-size: 40px;
  line-height: 1.25;
  font-weight: 800;
  letter-spacing: 2px;
  text-shadow: 0 2px 10px rgba(150, 70, 0, 0.28);
}
.brand-main p {
  margin: 16px 0 0;
  font-size: 14px;
  line-height: 1.7;
  opacity: 0.95;
  max-width: 340px;
  text-shadow: 0 1px 6px rgba(150, 70, 0, 0.22);
}
.features {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 26px;
}
.chip {
  padding: 5px 14px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.16);
  border: 1px solid rgba(255, 255, 255, 0.35);
  font-size: 12px;
  backdrop-filter: blur(4px);
}
.brand-foot {
  margin-top: auto;
  padding-top: 40px;
  font-size: 12px;
  opacity: 0.65;
  font-family: var(--font-mono);
  letter-spacing: 1px;
}

/* —— 右侧表单区：浅底白卡 —— */
.form-panel {
  position: relative;
  z-index: 1;
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 32px;
  overflow-y: auto;
}
.auth-card {
  width: 420px;
  max-width: 100%;
  border-radius: 18px;
  border: 1px solid #f0e6d6;
  box-shadow: 0 18px 48px rgba(180, 110, 20, 0.14);
}
.auth-card :deep(.el-card__body) {
  padding: 32px 34px 26px;
}
.card-head {
  margin-bottom: 20px;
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

/* —— 窄屏：隐藏品牌栏，表单占满 —— */
@media (max-width: 900px) {
  .brand-panel {
    display: none;
  }
  .form-panel {
    padding: 20px;
  }
}
</style>
