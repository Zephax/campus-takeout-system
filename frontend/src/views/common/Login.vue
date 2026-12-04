<template>
  <div class="login-page">
    <el-card class="login-card">
      <h2>校园外卖点餐系统</h2>
      <p class="sub">P10 · Vue 3 + Spring Boot</p>
      <el-form :model="form" @submit.prevent>
        <el-form-item>
          <el-input v-model="form.username" placeholder="用户名" :prefix-icon="User" />
        </el-form-item>
        <el-form-item>
          <el-input
            v-model="form.password"
            type="password"
            placeholder="密码"
            :prefix-icon="Lock"
            show-password
          />
        </el-form-item>
        <el-button type="primary" class="btn" :loading="loading" @click="handleLogin">登录</el-button>
        <el-button class="btn" @click="handleDemo">演示进入（无需后端）</el-button>
      </el-form>
      <p class="tip">骨架阶段登录接口待实现，可先用“演示进入”查看各页面</p>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { login } from '@/api/auth'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const form = reactive({ username: 'student1', password: '123456' })
const loading = ref(false)

async function handleLogin() {
  if (!form.username || !form.password) {
    ElMessage.warning('请输入用户名和密码')
    return
  }
  loading.value = true
  try {
    const data = await login(form)
    userStore.setToken(data.token)
    if (data.userInfo) {
      userStore.setUserInfo(data.userInfo)
    }
    ElMessage.success('登录成功')
    router.push(route.query.redirect || '/student/home')
  } catch (e) {
    // 骨架阶段 /api/auth/login 可能尚未实现，错误由拦截器提示
  } finally {
    loading.value = false
  }
}

function handleDemo() {
  userStore.setToken('demo-token')
  userStore.setUserInfo({ nickname: '演示用户', role: 'STUDENT' })
  ElMessage.success('已进入演示模式')
  router.push(route.query.redirect || '/student/home')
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
  width: 380px;
  text-align: center;
}
.login-card h2 {
  margin: 0 0 8px;
}
.sub {
  color: #909399;
  margin: 0 0 24px;
  font-size: 13px;
}
.btn {
  width: 100%;
  margin: 0 0 12px;
}
.tip {
  color: #c0c4cc;
  font-size: 12px;
  margin: 0;
}
</style>
