<template>
  <div class="auth-theme auth-page">
    <AuthBrand slogan="校园美食，即刻送达" />

    <section class="form-panel">
      <div class="auth-card">
        <div class="card-head">
          <h1>欢迎回来</h1>
          <p>登录福享送，开启校园美食体验</p>
        </div>

        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-position="top"
          class="auth-form"
          @submit.prevent="handleLogin"
        >
          <el-form-item label="用户名" prop="username">
            <el-input
              v-model="form.username"
              placeholder="请输入用户名"
              :prefix-icon="User"
              size="large"
              autocomplete="username"
            />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              type="password"
              show-password
              placeholder="请输入密码"
              :prefix-icon="Lock"
              size="large"
              autocomplete="current-password"
              @keyup.enter="handleLogin"
            />
          </el-form-item>
          <el-button type="primary" class="login-btn" size="large" :loading="loading" @click="handleLogin">
            登录
          </el-button>
        </el-form>

        <p class="link-line">还没有账号？<router-link class="link" to="/register">立即注册</router-link></p>

        <el-divider class="sec-divider"><span>体验与演示</span></el-divider>

        <!-- 演示账号快捷填充：次级折叠区，仅填充账号密码，仍需真实登录 -->
        <div class="demo-zone">
          <button type="button" class="demo-toggle" aria-expanded="showDemo" @click="showDemo = !showDemo">
            <el-icon><ArrowDown v-if="showDemo" /><ArrowRight v-else /></el-icon>
            <span>体验演示账号</span>
          </button>
          <transition name="fade">
            <div v-if="showDemo" class="demo-body">
              <p class="demo-hint">点击填入账号密码，仍需点击「登录」完成真实认证</p>
              <div class="demo-chips">
                <button
                  v-for="account in demoAccounts"
                  :key="account.username"
                  type="button"
                  class="demo-chip"
                  @click="fillAccount(account.username)"
                >
                  <span class="demo-role">{{ account.role }}</span>
                  <span class="demo-user">{{ account.username }}</span>
                </button>
              </div>
            </div>
          </transition>
        </div>

        <!-- 项目演示入口：本地 mock 演示，与快捷填充区分 -->
        <button type="button" class="demo-entry" :disabled="loading" @click="handleDemo">
          <span class="demo-entry-main">项目演示入口</span>
          <span class="demo-entry-sub">无需连接后端 · 使用本地模拟数据</span>
        </button>

        <p class="card-foot">© 2026 {{ SITE_NAME }} · 校园外卖点餐系统</p>
      </div>
    </section>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowDown, ArrowRight, Lock, User } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { login } from '@/api/auth'
import { setDemoMode } from '@/utils/demo'
import { SITE_NAME } from '@/utils/constants'
import AuthBrand from '@/components/common/AuthBrand.vue'
import '@/assets/auth.css'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const formRef = ref(null)
const loading = ref(false)
const showDemo = ref(false)
const form = reactive({ username: '', password: '' })
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const demoAccounts = [
  { role: '学生', username: 'student1' },
  { role: '商家', username: 'merchant1' },
  { role: '管理员', username: 'admin' }
]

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
  ElMessage.success('已进入本地演示模式，页面数据为本地模拟数据')
  router.push(redirect())
}
</script>

<style scoped>
.auth-page {
  display: flex;
  min-height: 100%;
}

/* —— 右侧表单区 —— */
.form-panel {
  position: relative;
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 36px 48px 36px 24px;
  overflow-y: auto;
}
.auth-card {
  width: 400px;
  max-width: 100%;
  padding: 34px 34px 24px;
  background: var(--a-card);
  border: 1px solid var(--a-border);
  border-radius: 20px;
  box-shadow: 0 18px 44px rgba(184, 95, 43, 0.12);
}
.card-head {
  margin-bottom: 22px;
}
.card-head h1 {
  margin: 0;
  font-size: 26px;
  font-weight: 800;
  color: var(--a-text);
}
.card-head p {
  margin: 8px 0 0;
  font-size: 14px;
  color: var(--a-text-2);
}
.auth-form :deep(.el-form-item__label) {
  color: var(--a-text);
  font-weight: 600;
}
.login-btn {
  width: 100%;
  height: 46px;
  margin-top: 6px;
  border-radius: 12px;
  font-size: 16px;
}
.link-line {
  margin: 16px 0 0;
  text-align: center;
  font-size: 13px;
  color: var(--a-text-2);
}
.link {
  color: var(--a-primary-deep);
  font-weight: 600;
  text-decoration: none;
}
.link:hover {
  text-decoration: underline;
}

.sec-divider {
  margin: 20px 0 12px;
}
.sec-divider :deep(.el-divider__text) {
  font-size: 12px;
  color: var(--a-text-2);
  background: #fff;
  padding: 0 12px;
}

/* —— 演示账号快捷填充（次级） —— */
.demo-zone {
  margin-bottom: 12px;
}
.demo-toggle {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 2px;
  border: none;
  background: transparent;
  color: var(--a-text-2);
  font-size: 13px;
  cursor: pointer;
}
.demo-toggle:hover {
  color: var(--a-primary-deep);
}
.demo-body {
  margin-top: 8px;
}
.demo-hint {
  margin: 0 0 8px;
  font-size: 12px;
  color: var(--a-text-2);
}
.demo-chips {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.demo-chip {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px 12px;
  border: 1px solid var(--a-border);
  border-radius: 10px;
  background: #fffdfa;
  text-align: left;
  cursor: pointer;
  transition: all 0.2s ease;
}
.demo-chip:hover {
  border-color: var(--a-primary);
  background: #fff6ee;
}
.demo-role {
  font-size: 12px;
  color: var(--a-text-2);
  flex-shrink: 0;
}
.demo-user {
  font-size: 13px;
  font-weight: 600;
  color: var(--a-text);
}

/* —— 项目演示入口（次级描边按钮） —— */
.demo-entry {
  width: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 3px;
  padding: 11px 12px;
  border: 1px dashed var(--a-border);
  border-radius: 12px;
  background: #fffdfa;
  cursor: pointer;
  transition: all 0.2s ease;
}
.demo-entry:hover:not(:disabled) {
  border-color: var(--a-primary);
  background: #fff6ee;
}
.demo-entry:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
.demo-entry-main {
  font-size: 14px;
  font-weight: 700;
  color: var(--a-primary-deep);
}
.demo-entry-sub {
  font-size: 12px;
  color: var(--a-text-2);
}

.card-foot {
  margin: 18px 0 0;
  text-align: center;
  font-size: 12px;
  color: var(--a-text-2);
}

/* —— 折叠过渡 —— */
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

/* —— 响应式 —— */
@media (max-width: 1024px) {
  .form-panel {
    padding: 32px 28px 32px 16px;
  }
}
@media (max-width: 767px) {
  .auth-page {
    flex-direction: column;
  }
  .form-panel {
    padding: 24px 16px;
    align-items: flex-start;
  }
  .auth-card {
    width: 100%;
    padding: 26px 22px 20px;
    border-radius: 16px;
  }
}
</style>
