<template>
  <div class="page-container profile-page">
    <div class="page-head">
      <div>
        <h2>店铺资料</h2>
        <p class="sub">查看正式店铺资料，提交修改申请并跟踪审核结果</p>
      </div>
      <div class="head-actions">
        <el-button plain @click="router.push('/merchant/home')">
          <el-icon><Back /></el-icon>
          <span>返回首页</span>
        </el-button>
        <el-button :loading="loading" @click="loadAll">
          <el-icon><Refresh /></el-icon>
          <span>刷新</span>
        </el-button>
      </div>
    </div>

    <el-result
      v-if="loadError && !profile"
      icon="error"
      title="无法加载店铺资料"
      :sub-title="loadError"
    >
      <template #extra>
        <el-button type="primary" @click="loadAll">重新加载</el-button>
        <el-button @click="router.push('/merchant/home')">返回商家首页</el-button>
      </template>
    </el-result>

    <div v-else v-loading="loading">
      <!-- 审核结果 / 待审核提示 -->
      <el-alert
        v-if="profile?.pending"
        class="notice"
        type="warning"
        :closable="false"
        show-icon
        title="有资料修改申请正在审核中"
        description="审核通过前正式店铺资料不会变化；待审核期间不能重复提交新的修改申请。"
      />
      <el-alert
        v-else-if="profile?.latestRequest?.auditStatus === 'REJECTED'"
        class="notice"
        type="error"
        :closable="false"
        show-icon
        title="上一次资料修改申请被驳回"
        :description="`驳回原因：${profile.latestRequest.rejectReason || '管理员未填写具体原因'}。可调整资料后重新提交审核。`"
      />
      <el-alert
        v-else-if="profile?.latestRequest?.auditStatus === 'APPROVED'"
        class="notice"
        type="success"
        :closable="false"
        show-icon
        title="上一次资料修改申请已通过，正式店铺资料已更新"
      />
      <el-alert
        v-if="profile?.adminControlStatus === 'FORCE_CLOSED'"
        class="notice"
        type="error"
        :closable="false"
        show-icon
        title="店铺当前处于管理员强制关闭状态"
        :description="profile.adminControlReason ? `原因：${profile.adminControlReason}` : '请联系平台管理员解除强制关闭。'"
      />

      <el-row :gutter="16">
        <!-- 正式店铺资料 -->
        <el-col :xs="24" :lg="10">
          <el-card shadow="never" class="profile-card tech-card">
            <template #header>
              <div class="card-title">
                <span>正式店铺资料</span>
                <el-tag size="small" effect="plain" :type="profile?.businessStatus === 'OPEN' ? 'success' : 'info'">
                  {{ profile?.businessStatus === 'OPEN' ? '营业中' : '已打烊' }}
                </el-tag>
              </div>
            </template>
            <div class="shop-brief">
              <div class="logo-box">
                <el-image v-if="profile?.logo" :src="profile.logo" fit="cover" class="logo-img">
                  <template #error><el-icon><Shop /></el-icon></template>
                </el-image>
                <el-icon v-else><Shop /></el-icon>
              </div>
              <div class="brief-main">
                <h3>{{ profile?.shopName || '未设置' }}</h3>
                <p class="brief-type">{{ shopTypeName || '未识别店铺类型' }}</p>
              </div>
            </div>
            <el-descriptions :column="1" border class="profile-desc">
              <el-descriptions-item label="店铺简介">
                <span class="pre-line">{{ profile?.description || '暂无简介' }}</span>
              </el-descriptions-item>
              <el-descriptions-item label="店铺地址">{{ profile?.address || '未设置' }}</el-descriptions-item>
              <el-descriptions-item label="配送方式">
                <div class="tag-line">
                  <el-tag size="small" :type="profile?.deliveryEnabled ? 'success' : 'info'" effect="plain">
                    {{ profile?.deliveryEnabled ? '支持商家配送' : '不支持配送' }}
                  </el-tag>
                  <el-tag size="small" :type="profile?.pickupEnabled ? 'success' : 'info'" effect="plain">
                    {{ profile?.pickupEnabled ? '支持到店自取' : '不支持自取' }}
                  </el-tag>
                </div>
              </el-descriptions-item>
              <el-descriptions-item label="配送费">
                <span class="mono price">¥{{ Number(profile?.deliveryFee || 0).toFixed(2) }}</span>
                <span class="muted"> / 单</span>
              </el-descriptions-item>
              <el-descriptions-item label="管理员管控">
                <el-tag size="small" :type="profile?.adminControlStatus === 'FORCE_CLOSED' ? 'danger' : 'success'" effect="plain">
                  {{ profile?.adminControlStatus === 'FORCE_CLOSED' ? '强制关闭' : '正常' }}
                </el-tag>
                <span v-if="profile?.adminControlReason" class="force-text">（{{ profile.adminControlReason }}）</span>
              </el-descriptions-item>
            </el-descriptions>
          </el-card>

          <!-- 最近审核记录 -->
          <el-card v-if="profile?.latestRequest" shadow="never" class="history-card">
            <template #header>
              <div class="card-title">
                <span>最近一次修改申请</span>
                <el-tag size="small" :type="auditStatusOf(profile.latestRequest.auditStatus).type">
                  {{ auditStatusOf(profile.latestRequest.auditStatus).text }}
                </el-tag>
              </div>
            </template>
            <div class="history-meta">
              <span>提交时间：{{ formatDateTime(profile.latestRequest.createTime) }}</span>
              <span v-if="profile.latestRequest.auditTime">
                审核时间：{{ formatDateTime(profile.latestRequest.auditTime) }}
              </span>
            </div>
            <div v-if="profile.latestRequest.rejectReason" class="reject-reason">
              驳回原因：{{ profile.latestRequest.rejectReason }}
            </div>
            <div v-if="profile.latestRequest.changedFields?.length" class="change-list">
              <div v-for="field in profile.latestRequest.changedFields" :key="field.field" class="change-row">
                <span class="change-label">{{ field.label }}</span>
                <span class="old-text">{{ field.oldText || '（空）' }}</span>
                <el-icon class="arrow"><Right /></el-icon>
                <span class="new-text">{{ field.newText || '（空）' }}</span>
              </div>
            </div>
          </el-card>
        </el-col>

        <!-- 编辑并提交修改申请 -->
        <el-col :xs="24" :lg="14">
          <el-card shadow="never" class="edit-card tech-card">
            <template #header>
              <div class="card-title">
                <span>编辑资料并提交审核</span>
                <el-tag v-if="profile?.pending" size="small" type="warning" effect="plain">审核中，暂不可提交</el-tag>
                <el-tag v-else size="small" type="success" effect="plain">可提交修改</el-tag>
              </div>
            </template>
            <el-alert
              class="form-note"
              type="info"
              :closable="false"
              show-icon
              title="提交后不会立即修改正式店铺资料，需管理员审核通过后生效；驳回后可修改并重新提交。"
            />
            <el-form
              ref="formRef"
              :model="form"
              :rules="rules"
              label-width="92px"
              label-position="right"
              :disabled="Boolean(profile?.pending)"
              class="profile-form"
            >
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
                  placeholder="介绍店铺特色、招牌菜品等"
                />
              </el-form-item>
              <el-form-item label="店铺 Logo">
                <el-upload
                  ref="logoUploadRef"
                  class="image-uploader"
                  accept="image/jpeg,image/png,image/webp,image/gif"
                  :auto-upload="false"
                  :show-file-list="false"
                  :disabled="logoUploading || Boolean(profile?.pending)"
                  :on-change="handleLogoChange"
                >
                  <div v-if="form.logo" class="logo-preview">
                    <el-image :src="form.logo" fit="cover" class="logo-preview-img">
                      <template #error><span class="preview-error">图片加载失败</span></template>
                    </el-image>
                    <div class="logo-mask">
                      <span>点击更换</span>
                      <el-button link type="danger" size="small" :disabled="Boolean(profile?.pending)" @click.stop="form.logo = ''">
                        删除
                      </el-button>
                    </div>
                  </div>
                  <div v-else class="uploader-placeholder">
                    <el-icon v-if="logoUploading" class="is-loading"><Loading /></el-icon>
                    <el-icon v-else class="uploader-icon"><Plus /></el-icon>
                    <div class="uploader-text">{{ logoUploading ? '正在处理图片...' : '选择本地图片' }}</div>
                    <div class="uploader-tip">JPG / PNG / WEBP / GIF，≤ 5MB，自动压缩</div>
                  </div>
                </el-upload>
              </el-form-item>
              <el-form-item label="店铺地址" prop="address">
                <el-input v-model="form.address" maxlength="255" placeholder="例如：一食堂 2 楼 201" />
              </el-form-item>
              <el-row :gutter="16">
                <el-col :xs="24" :sm="12">
                  <el-form-item label="商家配送">
                    <div class="switch-line">
                      <el-switch v-model="form.deliveryEnabled" />
                      <span>{{ form.deliveryEnabled ? '支持配送' : '不支持配送' }}</span>
                    </div>
                  </el-form-item>
                </el-col>
                <el-col :xs="24" :sm="12">
                  <el-form-item label="到店自取">
                    <div class="switch-line">
                      <el-switch v-model="form.pickupEnabled" />
                      <span>{{ form.pickupEnabled ? '支持自取' : '不支持自取' }}</span>
                    </div>
                  </el-form-item>
                </el-col>
              </el-row>
              <el-form-item label="配送费" prop="deliveryFee">
                <el-input-number
                  v-model="form.deliveryFee"
                  :min="0"
                  :max="20"
                  :precision="2"
                  :step="0.5"
                  :disabled="Boolean(profile?.pending) || !form.deliveryEnabled"
                />
                <span class="field-tip">元 / 单，0 - 20 元</span>
              </el-form-item>
              <el-form-item>
                <div class="form-actions">
                  <el-button
                    type="primary"
                    :loading="submitting"
                    :disabled="Boolean(profile?.pending)"
                    @click="handleSubmit"
                  >
                    提交修改申请
                  </el-button>
                  <el-button :disabled="Boolean(profile?.pending)" @click="resetFormFromProfile">
                    恢复为正式资料
                  </el-button>
                  <span v-if="profile?.pending" class="pending-tip">待管理员审核通过后，才会更新正式店铺资料</span>
                </div>
              </el-form-item>
            </el-form>
          </el-card>
        </el-col>
      </el-row>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  getMerchantShopProfile,
  getMerchantShopTypes,
  submitMerchantShopChange
} from '@/api/merchant'
import { auditStatusOf } from '@/api/admin'
import { formatDateTime } from '@/utils/format'
import { compressImage, validateImageFile } from '@/utils/image'

const router = useRouter()

const loading = ref(true)
const submitting = ref(false)
const logoUploading = ref(false)
const loadError = ref('')
const profile = ref(null)
const shopTypes = ref([])

const formRef = ref(null)
const logoUploadRef = ref(null)
const form = reactive({
  shopName: '',
  description: '',
  logo: '',
  address: '',
  deliveryEnabled: true,
  pickupEnabled: true,
  deliveryFee: 0
})

const rules = {
  shopName: [{ required: true, message: '请输入店铺名称', trigger: 'blur' }],
  address: [{ required: true, message: '请输入店铺地址', trigger: 'blur' }],
  deliveryFee: [{ required: true, message: '请输入配送费', trigger: 'change' }]
}

const shopTypeName = computed(() => {
  const code = profile.value?.shopType
  if (!code) return ''
  return shopTypes.value.find((item) => item.code === code)?.name || code
})

function applySnapshot(snapshot = {}) {
  form.shopName = snapshot.shopName || ''
  form.description = snapshot.description || ''
  form.logo = snapshot.logo || ''
  form.address = snapshot.address || ''
  form.deliveryEnabled = snapshot.deliveryEnabled !== false
  form.pickupEnabled = snapshot.pickupEnabled !== false
  form.deliveryFee = Number(snapshot.deliveryFee ?? 0)
  formRef.value?.clearValidate()
}

function resetFormFromProfile() {
  if (!profile.value) return
  applySnapshot(profile.value)
}

function fillFormByLatest() {
  const data = profile.value
  if (!data) return
  const latest = data.latestRequest
  if (!data.pending && latest && latest.auditStatus === 'REJECTED' && latest.newData) {
    // 被驳回后保留上次提交的内容，方便调整后重新提交
    applySnapshot(latest.newData)
  } else {
    applySnapshot(data)
  }
}

async function loadAll() {
  loading.value = true
  loadError.value = ''
  try {
    const data = await getMerchantShopProfile()
    profile.value = data
    fillFormByLatest()
    if (!shopTypes.value.length) {
      try {
        shopTypes.value = (await getMerchantShopTypes()) || []
      } catch (error) {
        shopTypes.value = []
      }
    }
  } catch (error) {
    if (!profile.value) loadError.value = error?.message || '无法加载店铺资料'
  } finally {
    loading.value = false
  }
}

async function handleLogoChange(uploadFile) {
  const file = uploadFile?.raw
  const message = validateImageFile(file)
  if (message) {
    ElMessage.error(message)
    logoUploadRef.value?.clearFiles()
    return
  }
  logoUploading.value = true
  try {
    form.logo = await compressImage(file, 600, 0.85)
  } catch (error) {
    ElMessage.error(error?.message || '图片处理失败，请换一张图片')
  } finally {
    logoUploading.value = false
    logoUploadRef.value?.clearFiles()
  }
}

async function handleSubmit() {
  if (profile.value?.pending) {
    ElMessage.warning('已有待审核的修改申请，请等待审核结果')
    return
  }
  try {
    await formRef.value.validate()
  } catch (error) {
    return
  }
  if (!form.deliveryEnabled && !form.pickupEnabled) {
    ElMessage.error('商家配送与到店自取至少开启一项')
    return
  }
  const payload = {
    shopName: form.shopName.trim(),
    description: form.description.trim(),
    logo: form.logo,
    address: form.address.trim(),
    deliveryFee: Number(form.deliveryFee),
    deliveryEnabled: form.deliveryEnabled,
    pickupEnabled: form.pickupEnabled
  }
  submitting.value = true
  try {
    await submitMerchantShopChange(payload)
    ElMessage.success('修改申请已提交，请等待管理员审核')
    await loadAll()
  } catch (error) {
    // 错误提示由 request.js / mock 层给出
  } finally {
    submitting.value = false
  }
}

onMounted(loadAll)
</script>

<style scoped>
.page-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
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
.head-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}
.notice {
  margin-bottom: 12px;
}
.profile-card,
.edit-card {
  margin-bottom: 16px;
}
.history-card {
  margin-bottom: 16px;
}
.card-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  font-weight: 600;
}
.shop-brief {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 16px;
}
.logo-box {
  width: 72px;
  height: 72px;
  border-radius: 16px;
  background: #fff3e5;
  color: var(--brand-primary);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 30px;
  overflow: hidden;
  flex-shrink: 0;
}
.logo-img {
  width: 100%;
  height: 100%;
}
.brief-main h3 {
  margin: 0;
  font-size: 18px;
  color: var(--text-primary);
}
.brief-type {
  margin: 6px 0 0;
  color: var(--text-secondary);
  font-size: 12px;
}
.profile-desc :deep(.el-descriptions__label) {
  width: 96px;
  color: var(--text-secondary);
}
.pre-line {
  white-space: pre-line;
  line-height: 1.6;
}
.tag-line {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}
.price {
  color: var(--warm-caramel-orange, #c2571a);
  font-weight: 600;
}
.muted {
  color: var(--text-secondary);
  font-size: 12px;
}
.force-text {
  color: #d94848;
  font-size: 12px;
}
.history-meta {
  display: flex;
  flex-direction: column;
  gap: 4px;
  color: var(--text-secondary);
  font-size: 12px;
}
.reject-reason {
  margin-top: 10px;
  padding: 8px 10px;
  border-radius: var(--radius-sm);
  background: #fef0f0;
  color: #d94848;
  font-size: 13px;
  line-height: 1.6;
}
.change-list {
  margin-top: 12px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.change-row {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  flex-wrap: wrap;
  font-size: 12px;
  line-height: 1.6;
  padding: 8px 10px;
  border: 1px solid var(--border-color);
  border-radius: var(--radius-sm);
  background: #fdfaf6;
}
.change-label {
  min-width: 64px;
  font-weight: 600;
  color: var(--text-primary);
}
.old-text {
  color: var(--text-secondary);
  text-decoration: line-through;
  word-break: break-all;
}
.new-text {
  color: var(--brand-primary-strong);
  font-weight: 600;
  word-break: break-all;
}
.arrow {
  color: var(--text-secondary);
  margin-top: 2px;
}
.form-note {
  margin-bottom: 16px;
}
.profile-form :deep(.el-form-item) {
  margin-bottom: 18px;
}
.switch-line {
  display: flex;
  align-items: center;
  gap: 10px;
  color: var(--text-regular);
  font-size: 13px;
}
.field-tip {
  margin-left: 10px;
  color: var(--text-secondary);
  font-size: 12px;
}
.form-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.pending-tip {
  color: #b88230;
  font-size: 12px;
}
.image-uploader :deep(.el-upload) {
  display: block;
}
.logo-preview {
  position: relative;
  width: 112px;
  height: 112px;
  border-radius: var(--radius-md);
  overflow: hidden;
  border: 1px solid var(--border-color);
}
.logo-preview-img {
  width: 100%;
  height: 100%;
  display: block;
}
.preview-error {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
  font-size: 12px;
  color: var(--text-secondary);
  background: #faf7f2;
}
.logo-mask {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  color: #fff;
  font-size: 12px;
  background: rgba(31, 35, 41, 0.55);
  opacity: 0;
  transition: opacity 0.2s;
}
.logo-preview:hover .logo-mask {
  opacity: 1;
}
.uploader-placeholder {
  width: 112px;
  height: 112px;
  border: 1px dashed #e6d9c8;
  border-radius: var(--radius-md);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  padding: 8px;
  color: var(--text-secondary);
  background: #fffbf6;
  transition: border-color 0.2s;
}
.uploader-placeholder:hover {
  border-color: var(--brand-primary);
}
.uploader-icon {
  font-size: 22px;
  color: var(--brand-primary);
}
.uploader-text {
  font-size: 12px;
}
.uploader-tip {
  font-size: 10px;
  text-align: center;
  line-height: 1.4;
  color: #b0a294;
}
@media (max-width: 768px) {
  .page-container {
    padding: 14px;
  }
  .page-head {
    flex-direction: column;
  }
  .profile-form :deep(.el-form-item__label) {
    width: auto !important;
    text-align: left;
  }
  .profile-form :deep(.el-form-item) {
    flex-direction: column;
    align-items: stretch;
  }
  .profile-form :deep(.el-form-item__content) {
    margin-left: 0 !important;
  }
  .field-tip {
    display: block;
    margin: 8px 0 0;
  }
  .pending-tip {
    display: block;
    margin-top: 8px;
  }
}
</style>
