<template>
  <div class="auth-theme auth-page auth-page--register">
    <AuthBrand slogan="校园美食，即刻送达" />

    <section class="form-panel" aria-label="注册">
      <div class="auth-card auth-card--register">
        <div class="mobile-brand" aria-hidden="true">
          <img class="mobile-logo" :src="logoImg" alt="" />
          <span class="mobile-brand-name">{{ SITE_NAME }}</span>
        </div>

        <header class="card-head">
          <p class="card-eyebrow">
            <span class="eyebrow-rule" aria-hidden="true"></span>
            JOIN FUXIANGSONG
          </p>
          <h1>创建账号</h1>
          <p class="card-sub">注册福享送，开启校园美食时光</p>
        </header>

        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-position="top"
          class="auth-form register-form"
          @submit.prevent="handleRegister"
        >
          <el-form-item label="注册身份">
            <div class="role-picker">
              <el-radio-group
                v-model="form.role"
                class="role-group"
                aria-label="注册身份"
                :disabled="loading"
              >
                <el-radio-button value="STUDENT">
                  <span class="role-option">
                    <span class="role-title">学生</span>
                    <span class="role-en">STUDENT</span>
                  </span>
                </el-radio-button>
                <el-radio-button value="MERCHANT">
                  <span class="role-option">
                    <span class="role-title">商家</span>
                    <span class="role-en">MERCHANT</span>
                  </span>
                </el-radio-button>
              </el-radio-group>
              <p class="role-hint">
                {{
                  form.role === 'MERCHANT'
                    ? '填写店铺信息并提交入驻申请，管理员审核通过后即可登录商家端。'
                    : '填写基础信息即可完成注册，注册成功后返回登录页开启点餐。'
                }}
              </p>
            </div>
          </el-form-item>

          <div class="form-row">
            <el-form-item label="用户名" prop="username">
              <el-input
                v-model="form.username"
                placeholder="3-50 个字符"
                :prefix-icon="User"
                size="large"
                autocomplete="username"
                maxlength="50"
                @keyup.enter="handleRegister"
              />
            </el-form-item>
            <el-form-item prop="nickname">
              <template #label>昵称<span class="label-optional">选填</span></template>
              <el-input
                v-model="form.nickname"
                placeholder="怎么称呼你"
                :prefix-icon="User"
                size="large"
                autocomplete="nickname"
                maxlength="50"
                @keyup.enter="handleRegister"
              />
            </el-form-item>
          </div>

          <div class="form-row">
            <el-form-item label="密码" prop="password">
              <el-input
                v-model="form.password"
                type="password"
                show-password
                placeholder="6-32 个字符"
                :prefix-icon="Lock"
                size="large"
                autocomplete="new-password"
                maxlength="32"
                @keyup.enter="handleRegister"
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
                autocomplete="new-password"
                maxlength="32"
                @keyup.enter="handleRegister"
              />
            </el-form-item>
          </div>

          <div class="form-row form-row--single">
            <el-form-item prop="phone">
              <template #label>手机号<span class="label-optional">选填</span></template>
              <el-input
                v-model="form.phone"
                placeholder="11 位手机号，便于接收订单通知"
                :prefix-icon="Phone"
                size="large"
                autocomplete="tel"
                maxlength="11"
                @keyup.enter="handleRegister"
              />
            </el-form-item>
          </div>

          <transition name="merchant-reveal">
            <div v-if="form.role === 'MERCHANT'" class="merchant-block">
              <p class="block-label">
                <span>商家入驻信息</span>
                <span class="block-line" aria-hidden="true"></span>
                <span class="block-en" aria-hidden="true">MERCHANT</span>
              </p>
              <div class="form-row">
                <el-form-item label="商家名称" prop="merchantName">
                  <el-input
                    v-model="form.merchantName"
                    placeholder="您的店铺名称"
                    :prefix-icon="Shop"
                    size="large"
                    autocomplete="organization"
                    maxlength="100"
                    @keyup.enter="handleRegister"
                  />
                </el-form-item>
                <el-form-item label="联系电话" prop="contactPhone">
                  <el-input
                    v-model="form.contactPhone"
                    placeholder="11 位手机号"
                    :prefix-icon="Phone"
                    size="large"
                    autocomplete="tel"
                    maxlength="11"
                    @keyup.enter="handleRegister"
                  />
                </el-form-item>
              </div>
            </div>
          </transition>

          <el-button
            type="primary"
            class="auth-submit register-btn"
            size="large"
            :loading="loading"
            :aria-busy="loading"
            @click="handleRegister"
          >
            {{ submitText }}
          </el-button>
        </el-form>

        <p class="link-line">已有账号？<router-link class="link" to="/login">返回登录</router-link></p>
        <p class="card-foot">© 2026 {{ SITE_NAME }} · 校园外卖点餐系统</p>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Lock, Phone, Shop, User } from '@element-plus/icons-vue'
import { register, registerMerchant } from '@/api/auth'
import { SITE_NAME } from '@/utils/constants'
import AuthBrand from '@/components/common/AuthBrand.vue'
import logoImg from '@/assets/logo.png'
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

const submitText = computed(() => {
  if (loading.value) return form.role === 'MERCHANT' ? '提交中…' : '注册中…'
  return form.role === 'MERCHANT' ? '提交入驻申请' : '注册'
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
  if (!formRef.value || loading.value) return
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
