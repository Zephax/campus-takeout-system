<template>
  <div class="page-container">
    <div class="page-head">
      <div>
        <h2>用户管理</h2>
        <p class="sub">查询平台账号，按角色筛选，对异常账号执行停用/启用</p>
      </div>
      <el-button :loading="loading" @click="loadUsers">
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
        placeholder="搜索账号 / 昵称 / 手机号"
        @keyup.enter="handleSearch"
        @clear="handleSearch"
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
      </el-input>
      <el-select v-model="query.role" class="select" placeholder="全部角色" clearable @change="handleSearch">
        <el-option v-for="(text, value) in USER_ROLE_TEXT" :key="value" :label="text" :value="value" />
      </el-select>
      <el-select v-model="query.status" class="select" placeholder="全部状态" clearable @change="handleSearch">
        <el-option label="启用" :value="1" />
        <el-option label="停用" :value="0" />
      </el-select>
      <el-button type="primary" plain @click="handleSearch">查询</el-button>
      <el-button @click="resetQuery">重置</el-button>
    </el-card>

    <el-card shadow="never" class="tech-card">
      <el-table v-loading="loading" :data="users" row-key="id" empty-text="没有匹配的用户">
        <el-table-column prop="id" label="ID" width="70" align="center" />
        <el-table-column label="账号" min-width="160">
          <template #default="{ row }">
            <div class="account">{{ row.username }}</div>
            <div class="nickname">{{ row.nickname || '未设置昵称' }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="phone" label="手机号" width="140">
          <template #default="{ row }">{{ row.phone || '-' }}</template>
        </el-table-column>
        <el-table-column label="角色" width="100" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="roleTagType(row.role)" effect="plain">
              {{ USER_ROLE_TEXT[row.role] || row.role }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="userStatusOf(row.status).type">
              {{ userStatusOf(row.status).text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="注册时间" width="160">
          <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="120" align="center" fixed="right">
          <template #default="{ row }">
            <el-tooltip :disabled="row.role !== 'ADMIN'" content="管理员账号不允许停用" placement="top">
              <span>
                <el-button
                  size="small"
                  plain
                  :type="row.status === 1 ? 'danger' : 'success'"
                  :disabled="row.role === 'ADMIN'"
                  :loading="togglingId === row.id"
                  @click="toggleStatus(row)"
                >
                  {{ row.status === 1 ? '停用' : '启用' }}
                </el-button>
              </span>
            </el-tooltip>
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
        @current-change="loadUsers"
      />
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getAdminUsers, updateAdminUserStatus, USER_ROLE_TEXT, userStatusOf } from '@/api/admin'
import { apiStatus } from '@/api/mock'
import { isDemoMode } from '@/utils/demo'
import { formatDateTime } from '@/utils/format'

const users = ref([])
const loading = ref(true)
const total = ref(0)
const page = ref(1)
const pageSize = ref(10)
const togglingId = ref(0)

const query = reactive({ keyword: '', role: '', status: '' })

const ROLE_TAG = { STUDENT: 'primary', MERCHANT: 'warning', ADMIN: 'danger' }
const roleTagType = (role) => ROLE_TAG[role] || 'info'

const hint = computed(() => {
  if (isDemoMode()) return '演示模式：用户数据为本地假数据，启停用只改变本地状态'
  if (apiStatus.degraded) return `后端接口暂不可用（${apiStatus.reason}），已降级为本地演示数据`
  return ''
})

async function loadUsers() {
  loading.value = true
  try {
    const params = { keyword: query.keyword.trim(), page: page.value, size: pageSize.value }
    if (query.role) params.role = query.role
    if (query.status !== '') params.status = query.status
    const data = await getAdminUsers(params)
    const records = data?.records || data?.list || (Array.isArray(data) ? data : [])
    users.value = records
    total.value = Number(data?.total ?? records.length)
  } catch (error) {
    users.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  page.value = 1
  loadUsers()
}

function resetQuery() {
  query.keyword = ''
  query.role = ''
  query.status = ''
  handleSearch()
}

async function toggleStatus(row) {
  const next = row.status === 1 ? 0 : 1
  try {
    await ElMessageBox.confirm(
      next === 0
        ? `停用后「${row.username}」将无法登录，确定停用吗？`
        : `启用后「${row.username}」可以重新登录，确定启用吗？`,
      next === 0 ? '停用账号' : '启用账号',
      { type: 'warning', confirmButtonText: next === 0 ? '停用' : '启用', cancelButtonText: '取消' }
    )
  } catch (error) {
    return
  }
  togglingId.value = row.id
  try {
    const updated = await updateAdminUserStatus(row.id, next)
    const index = users.value.findIndex((user) => user.id === row.id)
    if (index >= 0 && updated) users.value.splice(index, 1, updated)
    ElMessage.success(next === 1 ? '账号已启用' : '账号已停用')
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  } finally {
    togglingId.value = 0
  }
}

onMounted(loadUsers)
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
  max-width: 260px;
}
.select {
  width: 140px;
}
.account {
  font-size: 14px;
  color: #303133;
}
.nickname {
  margin-top: 2px;
  color: #9a8c7e;
  font-size: 12px;
}
.pager {
  margin-top: 16px;
  justify-content: flex-end;
}
</style>
