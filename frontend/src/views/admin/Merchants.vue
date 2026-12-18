<template>
  <div class="page-container">
    <div class="page-head">
      <div>
        <h2>商家管理</h2>
        <p class="sub">审核商家入驻申请，控制已入驻商家的营业状态</p>
      </div>
      <el-button :loading="loading" @click="loadMerchants">
        <el-icon><Refresh /></el-icon>
        <span>刷新</span>
      </el-button>
    </div>

    <el-alert v-if="hint" class="hint" :title="hint" type="warning" :closable="false" show-icon />

    <el-card shadow="never" class="filter-card">
      <el-input
        v-model="query.keyword"
        class="search"
        clearable
        placeholder="搜索商家名称 / 店铺 / 联系电话"
        @keyup.enter="handleSearch"
        @clear="handleSearch"
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
      </el-input>
      <el-select v-model="query.auditStatus" class="select" placeholder="全部审核状态" clearable @change="handleSearch">
        <el-option v-for="(item, value) in AUDIT_STATUS" :key="value" :label="item.text" :value="value" />
      </el-select>
      <el-button type="primary" plain @click="handleSearch">查询</el-button>
      <el-button @click="resetQuery">重置</el-button>
    </el-card>

    <el-card shadow="never" class="tech-card">
      <el-table v-loading="loading" :data="merchants" row-key="id" empty-text="没有匹配的商家">
        <el-table-column label="商家 / 店铺" min-width="220">
          <template #default="{ row }">
            <div class="merchant-name">{{ row.merchantName }}</div>
            <div class="shop-name">{{ row.shopName || '（尚未创建店铺）' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="关联账号" width="130">
          <template #default="{ row }">{{ row.username || '-' }}</template>
        </el-table-column>
        <el-table-column prop="contactPhone" label="联系电话" width="140">
          <template #default="{ row }">{{ row.contactPhone || '-' }}</template>
        </el-table-column>
        <el-table-column label="审核状态" width="110" align="center">
          <template #default="{ row }">
            <el-tooltip
              v-if="row.auditStatus === 'REJECTED' && row.rejectReason"
              :content="`驳回原因：${row.rejectReason}`"
              placement="top"
            >
              <el-tag size="small" :type="auditStatusOf(row.auditStatus).type">
                {{ auditStatusOf(row.auditStatus).text }}
              </el-tag>
            </el-tooltip>
            <el-tag v-else size="small" :type="auditStatusOf(row.auditStatus).type">
              {{ auditStatusOf(row.auditStatus).text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="营业状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="businessStatusOf(row.businessStatus).type" effect="plain">
              {{ businessStatusOf(row.businessStatus).text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="入驻时间" width="160">
          <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="190" align="center" fixed="right">
          <template #default="{ row }">
            <template v-if="row.auditStatus === 'PENDING'">
              <el-button
                size="small"
                type="success"
                plain
                :loading="actingId === row.id"
                @click="handleAudit(row, 'APPROVED')"
              >
                通过
              </el-button>
              <el-button
                size="small"
                type="danger"
                plain
                :loading="actingId === row.id"
                @click="handleAudit(row, 'REJECTED')"
              >
                驳回
              </el-button>
            </template>
            <template v-else-if="row.auditStatus === 'APPROVED'">
              <el-button
                size="small"
                plain
                :type="row.businessStatus === 'OPEN' ? 'warning' : 'success'"
                :loading="actingId === row.id"
                @click="toggleShopStatus(row)"
              >
                {{ row.businessStatus === 'OPEN' ? '打烊' : '开店' }}
              </el-button>
            </template>
            <el-button
              v-else
              size="small"
              type="primary"
              plain
              :loading="actingId === row.id"
              @click="handleAudit(row, 'APPROVED')"
            >
              复核通过
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="page"
        v-model:page-size="pageSize"
        class="pager"
        layout="total, prev, pager, next"
        :page-size="pageSize"
        :total="total"
        background
        @current-change="loadMerchants"
      />
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  auditAdminMerchant,
  AUDIT_STATUS,
  auditStatusOf,
  businessStatusOf,
  getAdminMerchants,
  updateAdminMerchantShopStatus
} from '@/api/admin'
import { apiStatus } from '@/api/mock'
import { isDemoMode } from '@/utils/demo'
import { formatDateTime } from '@/utils/format'

const merchants = ref([])
const loading = ref(true)
const total = ref(0)
const page = ref(1)
const pageSize = ref(10)
const actingId = ref(0)

const query = reactive({ keyword: '', auditStatus: '' })

const hint = computed(() => {
  if (isDemoMode()) return '演示模式：商家数据为本地假数据，审核与开/打烊只改变本地状态'
  if (apiStatus.degraded) return `后端接口暂不可用（${apiStatus.reason}），已降级为本地演示数据`
  return ''
})

async function loadMerchants() {
  loading.value = true
  try {
    const params = { keyword: query.keyword.trim(), page: page.value, size: pageSize.value }
    if (query.auditStatus) params.auditStatus = query.auditStatus
    const data = await getAdminMerchants(params)
    const records = data?.records || data?.list || (Array.isArray(data) ? data : [])
    merchants.value = records
    total.value = Number(data?.total ?? records.length)
  } catch (error) {
    merchants.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  page.value = 1
  loadMerchants()
}

function resetQuery() {
  query.keyword = ''
  query.auditStatus = ''
  handleSearch()
}

function replaceMerchant(updated) {
  if (!updated) return
  const index = merchants.value.findIndex((item) => item.id === updated.id)
  if (index >= 0) merchants.value.splice(index, 1, updated)
}

async function handleAudit(row, auditStatus) {
  const approved = auditStatus === 'APPROVED'
  let rejectReason = ''
  if (approved) {
    try {
      await ElMessageBox.confirm(
        `通过后「${row.merchantName}」即可上架店铺接单，确认审核通过吗？`,
        '审核通过',
        { type: 'warning', confirmButtonText: '通过', cancelButtonText: '取消' }
      )
    } catch (error) {
      return
    }
  } else {
    try {
      const { value } = await ElMessageBox.prompt(
        `驳回后「${row.merchantName}」无法营业，需商家重新提交资料，请填写驳回原因：`,
        '审核驳回',
        {
          type: 'warning',
          confirmButtonText: '驳回',
          cancelButtonText: '取消',
          inputType: 'textarea',
          inputPlaceholder: '证照信息不完整，请补充后重新提交',
          inputValidator: (val) => {
            if (!val || !String(val).trim()) return '驳回原因不能为空'
            if (String(val).trim().length > 200) return '驳回原因最长 200 字'
            return true
          }
        }
      )
      rejectReason = String(value || '').trim()
    } catch (error) {
      return
    }
  }
  actingId.value = row.id
  try {
    const updated = await auditAdminMerchant(row.id, auditStatus, rejectReason)
    replaceMerchant(updated)
    ElMessage.success(approved ? '已通过审核' : '已驳回')
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  } finally {
    actingId.value = 0
  }
}

async function toggleShopStatus(row) {
  const next = row.businessStatus === 'OPEN' ? 'CLOSED' : 'OPEN'
  try {
    await ElMessageBox.confirm(
      next === 'CLOSED'
        ? `打烊后「${row.shopName || row.merchantName}」将不再接单，确定打烊吗？`
        : `开店后「${row.shopName || row.merchantName}」可正常接单，确定开店吗？`,
      next === 'CLOSED' ? '打烊' : '开店',
      { type: 'warning', confirmButtonText: next === 'CLOSED' ? '打烊' : '开店', cancelButtonText: '取消' }
    )
  } catch (error) {
    return
  }
  actingId.value = row.id
  try {
    const updated = await updateAdminMerchantShopStatus(row.id, next)
    replaceMerchant(updated)
    ElMessage.success(next === 'OPEN' ? '已开店' : '已打烊')
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  } finally {
    actingId.value = 0
  }
}

onMounted(loadMerchants)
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
  color: #909399;
  font-size: 13px;
}
.hint {
  margin-bottom: 12px;
}
.filter-card {
  margin-bottom: 16px;
  background: #fff;
}
.filter-card :deep(.el-card__body) {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}
.search {
  max-width: 280px;
}
.select {
  width: 160px;
}
.merchant-name {
  font-size: 14px;
  color: #303133;
}
.shop-name {
  margin-top: 2px;
  color: #7a879c;
  font-size: 12px;
}
.pager {
  margin-top: 16px;
  justify-content: flex-end;
}
</style>