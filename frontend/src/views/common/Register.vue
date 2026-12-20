<template>
  <div class="auth-theme auth-page">
    <AuthBrand slogan="校园美食，即刻送达" />

    <section class="form-panel">
      <div class="auth-card">
        <div class="card-head">
          <h1>创建账号</h1>
          <p>注册福享送，开启校园美食体验</p>
        </div>

        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-position="top"
          class="auth-form"
          @submit.prevent="handleRegister"
        >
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
            <el-input
              v-model="form.password"
              type="password"
              show-password
              placeholder="6-32 个字符"
              :prefix-icon="Lock"
              size="large"
            />
          </el-form-item>

          <el-form-item label="确认密码" prop="confirmPassword">
            <el-input
              v-model="form.confirmPassword"
              type="password"
              show-password
              placeholder="请再次输入密码"
              :prefix-icon="Lock"
              size="large"
            />
          </el-form-item>

          <el-form-item label="昵称" prop="nickname">
            <el-input v-model="form.nickname" placeholder="选填，最长 50 个字符" :prefix-icon="User" size="large" />
          </el-form-item>

          <el-form-item label="手机号" prop="phone">
            <el-input v-model="form.phone" placeholder="选填，11 位手机号" :prefix-icon="Phone" size="large" />
          </el-form-item>

          <template v-if="form.role === 'MERCHANT'">
            <el-form-item label="商家名称" prop="merchantName">
              <el-input
                v-model="form.merchantName"
                placeholder="必填，最长 100 个字符"
                :prefix-icon="Shop"
                size="large"
              />
            </el-form-item>
            <el-form-item label="联系电话" prop="contactPhone">
              <el-input
                v-model="form.contactPhone"
                placeholder="必填，11 位手机号"
                :prefix-icon="Phone"
                size="large"
              />
            </el-form-item>
          </template>

          <el-button
            type="primary"
            class="register-btn"
            size="large"
            :loading="loading"
            @click="handleRegister"
          >
            {{ form.role === 'MERCHANT' ? '提交入驻申请' : '注册' }}
          </el-button>
        </el-form>

        <p class="link-line">已有账号？<router-link class="link" to="/login">返回登录</router-link></p>
        <p class="card-foot">© 2026 {{ SITE_NAME }} · 校园外卖点餐系统</p>
      </div>
    </section>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Lock, Phone, Shop, User } from '@element-plus/icons-vue'
import { register, registerMerchant } from '@/api/auth'
import { SITE_NAME } from '@/utils/constants'
import AuthBrand from '@/components/common/AuthBrand.vue'
import '@/assets/auth.css'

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
.auth-page {
  display: flex;
  min-height: 100%;
}

/* —— 右侧表单区（注册表单较长，容器可滚动） —— */
.form-panel {
  position: relative;
  flex: 1;
  min-width: 0;
  display: flex;
  justify-content: center;
  padding: 32px 48px 32px 24px;
  overflow-y: auto;
}
.auth-card {
  width: 440px;
  max-width: 100%;
  margin: auto 0;
  padding: 30px 32px 22px;
  background: var(--a-card);
  border: 1px solid var(--a-border);
  border-radius: 20px;
  box-shadow: 0 18px 44px rgba(184, 95, 43, 0.12);
}
.card-head {
  margin-bottom: 20px;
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
.auth-form :deep(.el-form-item) {
  margin-bottom: 18px;
}
.auth-form :deep(.el-form-item__label) {
  color: var(--a-text);
  font-weight: 600;
}
.register-btn {
  width: 100%;
  height: 46px;
  margin-top: 2px;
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
.card-foot {
  margin: 14px 0 0;
  text-align: center;
  font-size: 12px;
  color: var(--a-text-2);
}

@media (max-width: 1024px) {
  .form-panel {
    padding: 28px 26px 28px 16px;
  }
}
@media (max-width: 767px) {
  .auth-page {
    flex-direction: column;
  }
  .form-panel {
    padding: 20px 16px;
  }
  .auth-card {
    width: 100%;
    padding: 24px 20px 18px;
    border-radius: 16px;
  }
}
</style>
