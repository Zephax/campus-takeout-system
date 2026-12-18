<template>
  <div class="login-page">
    <el-card class="login-card" shadow="always">
      <div class="brand">
        <div class="logo">外</div>
        <div class="brand-text">
          <h2>校园外卖点餐系统</h2>
          <p>学生点餐 · 商家入驻</p>
        </div>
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
        <el-button type="primary" class="btn" size="large" :loading="loading" @click="handleLogin">
          登录
        </el-button>
        <el-button class="btn" size="large" :disabled="loading" @click="handleDemo">
          使用演示数据进入（无需后端）
        </el-button>
      </el-form>

      <p class="tip">演示模式使用浏览器本地假数据，可完整体验点餐、下单与模拟支付</p>
      <p class="tip">还没有账号？<router-link to="/register" style="color: #409eff; text-decoration: none">立即注册</router-link></p>
    </el-card>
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
.login-page {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #409eff, #67c23a);
}
.login-card {
  width: 400px;
  max-width: calc(100vw - 32px);
  border-radius: 12px;
}
.brand {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 20px;
}
.logo {
  width: 46px;
  height: 46px;
  border-radius: 12px;
  background: linear-gradient(135deg, #409eff, #67c23a);
  color: #fff;
  font-size: 22px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.brand-text h2 {
  margin: 0;
  font-size: 18px;
}
.brand-text p {
  margin: 4px 0 0;
  color: #909399;
  font-size: 12px;
}
.btn {
  width: 100%;
  margin: 0 0 12px;
}
.btn + .btn {
  margin-left: 0;
}
.tip {
  margin: 8px 0 0;
  color: #c0c4cc;
  font-size: 12px;
  text-align: center;
  line-height: 1.6;
}
</style>
