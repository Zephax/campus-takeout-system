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
          <h1>加入校园外卖<br />开启点餐之旅</h1>
          <p>学生可在线点餐下单，商家可提交入驻申请，审核通过后即可上架菜品</p>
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
          <h3>创建账号</h3>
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
import { Lock, Phone, Shop, User } from '@element-plus/icons-vue'
import { register, registerMerchant } from '@/api/auth'
import { SITE_EN, SITE_NAME, SITE_TITLE } from '@/utils/constants'

const router = useRouter()

const formRef = ref(null)
const loading = ref(false)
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
  font-size: 38px;
  line-height: 1.28;
  font-weight: 800;
  letter-spacing: 2px;
  text-shadow: 0 2px 10px rgba(150, 70, 0, 0.28);
}
.brand-main p {
  margin: 16px 0 0;
  font-size: 14px;
  line-height: 1.7;
  opacity: 0.95;
  max-width: 330px;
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

/* —— 右侧表单区：浅底白卡，内容过长时内部滚动 —— */
.form-panel {
  position: relative;
  z-index: 1;
  flex: 1;
  display: flex;
  padding: 32px;
  overflow-y: auto;
}
.auth-card {
  margin: auto;
  width: 440px;
  max-width: 100%;
  border-radius: 18px;
  border: 1px solid #f0e6d6;
  box-shadow: 0 18px 48px rgba(180, 110, 20, 0.14);
}
.auth-card :deep(.el-card__body) {
  padding: 30px 34px 24px;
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
  margin: 12px 0 0;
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
