<template>
  <div class="auth-theme auth-page">
    <AuthBrand slogan="校园美食，即刻送达" />

    <section class="form-panel" aria-label="登录">
      <div class="auth-card">
        <div class="mobile-brand" aria-hidden="true">
          <img class="mobile-logo" :src="logoImg" alt="" />
          <span class="mobile-brand-name">{{ SITE_NAME }}</span>
        </div>

        <header class="card-head">
          <p class="card-eyebrow">
            <span class="eyebrow-rule" aria-hidden="true"></span>
            WELCOME BACK
          </p>
          <h1>欢迎回来</h1>
          <p class="card-sub">登录福享送，开启校园美食时光</p>
        </header>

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
          <el-button
            type="primary"
            class="auth-submit login-btn"
            size="large"
            :loading="loading"
            :aria-busy="loading"
            @click="handleLogin"
          >
            {{ loading ? '登录中…' : '登录' }}
          </el-button>
        </el-form>

        <p class="link-line">还没有账号？<router-link class="link" to="/register">立即注册</router-link></p>

        <!-- 辅助演示区：体验演示账号（填充表单）与项目演示入口（本地 Mock）保持独立 -->
        <div class="demo-zone">
          <p class="demo-label">体验与演示</p>
          <div class="demo-actions">
            <button
              type="button"
              class="demo-toggle"
              :aria-expanded="showDemo"
              aria-controls="demo-accounts"
              @click="showDemo = !showDemo"
            >
              <span>体验演示账号</span>
              <el-icon class="demo-chevron" :class="{ 'is-open': showDemo }" aria-hidden="true">
                <ArrowDown />
              </el-icon>
            </button>
            <button type="button" class="demo-entry" :disabled="loading" @click="handleDemo">
              <span>项目演示入口</span>
              <el-icon aria-hidden="true"><ArrowRight /></el-icon>
            </button>
          </div>

          <transition name="demo-fade">
            <div v-show="showDemo" id="demo-accounts" class="demo-body">
              <p class="demo-hint">点击填入账号密码，仍需点击「登录」完成真实认证</p>
              <div class="demo-chips">
                <button
                  v-for="account in demoAccounts"
                  :key="account.username"
                  type="button"
                  class="demo-chip"
                  :aria-label="`填入${account.role}演示账号 ${account.username}`"
                  @click="fillAccount(account.username)"
                >
                  <span class="demo-role">{{ account.role }}</span>
                  <span class="demo-user">{{ account.username }}</span>
                </button>
              </div>
            </div>
          </transition>

          <p class="demo-note">演示账号仅填充表单，需点击「登录」完成认证；项目演示入口使用本地模拟数据，无需连接后端。</p>
        </div>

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
import logoImg from '@/assets/logo.png'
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
  formRef.value?.clearValidate(['username', 'password'])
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
/* —— 辅助演示区：低权重、不抢主表单焦点 —— */
.demo-zone {
  margin-top: 28px;
  padding-top: 18px;
  border-top: 1px solid var(--a-line);
}
.demo-label {
  margin: 0 0 8px;
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 1.6px;
  color: var(--a-text-3);
}
.demo-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 4px 16px;
}
.demo-toggle,
.demo-entry {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 4px 2px;
  border: none;
  border-radius: 4px;
  background: transparent;
  font-family: inherit;
  font-size: 13px;
  color: var(--a-text-3);
  cursor: pointer;
  transition: color 0.2s ease, opacity 0.2s ease;
}
.demo-toggle:hover,
.demo-entry:hover:not(:disabled) {
  color: var(--a-deep);
}
.demo-chevron {
  font-size: 12px;
  transition: transform 0.22s ease;
}
.demo-chevron.is-open {
  transform: rotate(180deg);
}
.demo-entry {
  font-weight: 600;
  color: var(--a-deep);
}
.demo-entry .el-icon {
  font-size: 12px;
  transition: transform 0.2s ease;
}
.demo-entry:hover:not(:disabled) .el-icon {
  transform: translateX(3px);
}
.demo-entry:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
.demo-note {
  margin: 10px 0 0;
  font-size: 12px;
  line-height: 1.65;
  color: var(--a-text-3);
}

/* —— 折叠的演示账号 —— */
.demo-body {
  margin-top: 12px;
}
.demo-hint {
  margin: 0 0 8px;
  font-size: 12px;
  line-height: 1.6;
  color: var(--a-text-3);
}
.demo-chips {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 8px;
}
.demo-chip {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 2px;
  padding: 9px 10px;
  border: 1px solid var(--a-line);
  border-radius: 9px;
  background: #fffdfa;
  font-family: inherit;
  text-align: left;
  cursor: pointer;
  transition: border-color 0.2s ease, background-color 0.2s ease, transform 0.2s ease;
}
.demo-chip:hover {
  border-color: var(--a-primary);
  background: #fff7ef;
  transform: translateY(-1px);
}
.demo-chip:active {
  transform: translateY(0);
}
.demo-role {
  font-size: 11px;
  color: var(--a-text-2);
}
.demo-user {
  font-family: var(--font-mono);
  font-size: 13px;
  font-weight: 600;
  color: var(--a-text);
}

/* —— 折叠过渡 —— */
.demo-fade-enter-active,
.demo-fade-leave-active {
  transition: opacity 0.24s ease, transform 0.24s ease;
}
.demo-fade-enter-from,
.demo-fade-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}

@media (prefers-reduced-motion: reduce) {
  .demo-chevron,
  .demo-entry .el-icon {
    transition: none;
  }
}
</style>
