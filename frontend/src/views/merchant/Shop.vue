<template>
  <div class="page-container">
    <div class="page-head">
      <div>
        <h2>店铺设置</h2>
        <p class="sub">维护店铺基本资料，保存后学生端将展示最新信息</p>
      </div>
      <el-button type="primary" :loading="saving" @click="save">
        <el-icon><Check /></el-icon>
        <span>保存</span>
      </el-button>
    </div>

    <el-alert v-if="hint" class="hint" :title="hint" type="warning" :closable="false" show-icon />

    <el-card v-loading="loading" shadow="never" class="tech-card">
      <template #header>基本资料</template>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px" class="shop-form">
        <el-form-item label="店铺名称" prop="shopName">
          <el-input v-model="form.shopName" maxlength="100" show-word-limit placeholder="请输入店铺名称" />
        </el-form-item>
        <el-form-item label="店铺简介" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="3"
            maxlength="500"
            show-word-limit
            placeholder="一句话介绍你的店铺（选填）"
          />
        </el-form-item>
        <el-form-item label="店铺地址" prop="address">
          <el-input v-model="form.address" maxlength="255" show-word-limit placeholder="请输入店铺地址" />
        </el-form-item>
        <el-form-item label="配送费" prop="deliveryFee">
          <el-input-number v-model="form.deliveryFee" :min="0" :max="20" :precision="2" :step="0.5" />
          <span class="unit">元 / 单（商家配送时收取）</span>
        </el-form-item>
        <el-form-item label="配送方式">
          <div class="switch-row">
            <div class="switch-item">
              <el-switch v-model="form.deliveryEnabled" />
              <span>支持商家配送</span>
            </div>
            <div class="switch-item">
              <el-switch v-model="form.pickupEnabled" />
              <span>支持到店自取</span>
            </div>
          </div>
          <div class="form-tip">配送与自取至少开启一种，否则学生无法下单</div>
        </el-form-item>
        <el-form-item label="营业状态">
          <el-switch
            :model-value="form.businessStatus === 'OPEN'"
            :loading="statusSaving"
            active-text="营业中"
            inactive-text="已打烊"
            @change="onToggleStatus"
          />
          <span class="form-tip-inline">开关营业状态，顶部栏与学生端将同步更新</span>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { updateMyShop } from '@/api/merchant'
import { useMerchantShopStore } from '@/stores/merchantShop'
import { apiStatus } from '@/api/mock'
import { isDemoMode } from '@/utils/demo'

const loading = ref(true)
const saving = ref(false)
const statusSaving = ref(false)
const merchantShopStore = useMerchantShopStore()
const formRef = ref()
const form = reactive({
  shopName: '',
  description: '',
  address: '',
  deliveryFee: 0,
  deliveryEnabled: true,
  pickupEnabled: true,
  businessStatus: 'OPEN'
})

const rules = {
  shopName: [{ required: true, message: '请输入店铺名称', trigger: 'blur' }],
  address: [{ required: true, message: '请输入店铺地址', trigger: 'blur' }]
}

const hint = computed(() => {
  if (isDemoMode()) return '演示模式：店铺资料仅保存在本地，仅用于展示页面效果'
  if (apiStatus.degraded) return `后端接口暂不可用（${apiStatus.reason}），已降级为演示数据`
  return ''
})

async function load() {
  loading.value = true
  try {
    const data = await merchantShopStore.load()
    if (data) {
      form.shopName = data.shopName || ''
      form.description = data.description || ''
      form.address = data.address || ''
      form.deliveryFee = Number(data.deliveryFee ?? 0)
      form.deliveryEnabled = data.deliveryEnabled !== false
      form.pickupEnabled = data.pickupEnabled !== false
      form.businessStatus = data.businessStatus || 'OPEN'
    } else {
      ElMessage.warning('尚未创建店铺')
    }
  } finally {
    loading.value = false
  }
}

async function onToggleStatus(open) {
  statusSaving.value = true
  try {
    await merchantShopStore.toggleStatus(open ? 'OPEN' : 'CLOSED')
    form.businessStatus = merchantShopStore.businessStatus
    ElMessage.success(open ? '店铺已开始营业' : '店铺已打烊')
  } finally {
    statusSaving.value = false
  }
}

async function save() {
  if (formRef.value) {
    try {
      await formRef.value.validate()
    } catch (e) {
      return
    }
  }
  if (!form.deliveryEnabled && !form.pickupEnabled) {
    ElMessage.warning('配送与自取至少开启一种')
    return
  }
  saving.value = true
  try {
    const data = await updateMyShop({
      shopName: form.shopName,
      description: form.description,
      address: form.address,
      deliveryFee: form.deliveryFee,
      deliveryEnabled: form.deliveryEnabled,
      pickupEnabled: form.pickupEnabled
    })
    if (data) {
      merchantShopStore.shopName = data.shopName || merchantShopStore.shopName
      merchantShopStore.businessStatus = data.businessStatus || merchantShopStore.businessStatus
      form.businessStatus = data.businessStatus || form.businessStatus
    }
    ElMessage.success('店铺资料已保存')
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.page-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 16px;
}
.page-head h2 {
  margin: 0 0 6px;
  font-size: 22px;
}
.sub {
  margin: 0;
  color: var(--text-secondary);
  font-size: 13px;
}
.hint {
  margin-bottom: 12px;
}
.shop-form {
  max-width: 560px;
}
.unit {
  margin-left: 10px;
  color: var(--text-secondary);
  font-size: 12px;
}
.switch-row {
  display: flex;
  gap: 28px;
}
.switch-item {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--text-primary);
  font-size: 14px;
}
.form-tip {
  width: 100%;
  margin-top: 8px;
  color: #c0c4cc;
  font-size: 12px;
}
.form-tip-inline {
  margin-left: 10px;
  color: #c0c4cc;
  font-size: 12px;
}
</style>