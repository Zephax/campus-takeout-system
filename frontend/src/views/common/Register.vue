<template>
  <div class="register-page">
    <el-card class="register-card" shadow="always">
      <div class="brand">
        <div class="logo">外</div>
        <div class="brand-text">
          <h2>校园外卖点餐系统</h2>
          <p>学生点餐 · 商家入驻</p>
        </div>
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

        <el-button type="primary" class="btn" size="large" :loading="loading" @click="handleRegister">
          {{ form.role === 'MERCHANT' ? '提交入驻申请' : '注册' }}
        </el-button>
      </el-form>

      <p class="tip">
        已有账号？
        <router-link class="link" to="/login">立即登录</router-link>
      </p>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Lock, Phone, Shop, User } from '@element-plus/icons-vue'
import { register, registerMerchant } from '@/api/auth'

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
.register-page {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #409eff, #67c23a);
}
.register-card {
  width: 420px;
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
.tip {
  margin: 8px 0 0;
  color: #c0c4cc;
  font-size: 12px;
  text-align: center;
  line-height: 1.6;
}
.link {
  color: #409eff;
  text-decoration: none;
}
</style>