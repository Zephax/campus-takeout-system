<template>
  <div class="page-container">
    <div class="page-head">
      <div>
        <h2>菜品管理</h2>
        <p class="sub">维护店铺菜品：新增、编辑、上下架，菜品介绍可先用 AI 生成初稿再人工修改</p>
      </div>
      <div class="head-actions">
        <el-button :loading="loading" @click="handleSearch">
          <el-icon><Refresh /></el-icon>
          <span>刷新</span>
        </el-button>
        <el-button type="primary" @click="openCreate">
          <el-icon><Plus /></el-icon>
          <span>新增菜品</span>
        </el-button>
      </div>
    </div>

    <el-alert v-if="hint" class="hint" :title="hint" type="warning" :closable="false" show-icon />

    <el-card shadow="never" class="filter-card">
      <el-input
        v-model="query.keyword"
        class="search"
        clearable
        placeholder="搜索菜品名称"
        @keyup.enter="handleSearch"
        @clear="handleSearch"
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
      </el-input>
      <el-select v-model="query.status" class="status-select" @change="handleSearch">
        <el-option label="全部状态" value="" />
        <el-option label="上架中" :value="1" />
        <el-option label="已下架" :value="0" />
      </el-select>
      <el-button type="primary" plain @click="handleSearch">查询</el-button>
      <el-button @click="resetQuery">重置</el-button>
    </el-card>

    <el-card shadow="never">
      <el-table v-loading="loading" :data="products" row-key="id" empty-text="暂无菜品，先新增一道吧">
        <el-table-column label="菜品" min-width="220">
          <template #default="{ row }">
            <div class="product-cell">
              <div class="thumb" :style="row.image ? null : { background: thumbColor(row.id) }">
                <img v-if="row.image" :src="row.image" alt="菜品图片" />
                <span v-else>{{ (row.name || '菜').slice(0, 1) }}</span>
              </div>
              <div class="product-meta">
                <div class="name">{{ row.name }}</div>
                <div class="desc">{{ row.description || '暂无介绍' }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="分类" width="100">
          <template #default="{ row }">{{ row.categoryName || categoryNameOf(row.categoryId) }}</template>
        </el-table-column>
        <el-table-column label="价格" width="100" align="right">
          <template #default="{ row }">¥{{ formatMoney(row.price) }}</template>
        </el-table-column>
        <el-table-column prop="stock" label="库存" width="90" align="center" />
        <el-table-column prop="sales" label="销量" width="90" align="center" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="productStatusOf(row.status).type">
              {{ productStatusOf(row.status).text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" align="center" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button
              link
              :type="row.status === 1 ? 'warning' : 'success'"
              :loading="togglingId === row.id"
              @click="toggleStatus(row)"
            >
              {{ row.status === 1 ? '下架' : '上架' }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="page"
        v-model:page-size="pageSize"
        class="pager"
        layout="total, sizes, prev, pager, next"
        :page-sizes="[10, 20, 50]"
        :total="total"
        background
        @current-change="loadProducts"
        @size-change="handleSizeChange"
      />
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      :title="form.id ? '编辑菜品' : '新增菜品'"
      width="560px"
      :close-on-click-modal="false"
      @closed="resetForm"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="88px">
        <el-form-item label="菜品名称" prop="name">
          <el-input v-model="form.name" maxlength="50" placeholder="例如：番茄炒蛋" />
        </el-form-item>
        <el-form-item label="分类" prop="categoryId">
          <el-select v-model="form.categoryId" class="full" placeholder="请选择分类">
            <el-option v-for="item in PRODUCT_CATEGORIES" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="价格" prop="price">
              <el-input-number v-model="form.price" class="full" :min="0.01" :max="9999" :precision="2" :step="1" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="库存" prop="stock" label-width="60px">
              <el-input-number v-model="form.stock" class="full" :min="0" :max="9999" :precision="0" :step="10" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="菜品图片">
          <el-input v-model="form.image" placeholder="图片地址（可选，留空显示文字占位）" />
        </el-form-item>
        <el-form-item label="菜品介绍" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="4"
            maxlength="200"
            show-word-limit
            placeholder="介绍口味、食材、适合人群等，学生端详情页会展示这段文字"
          />
          <div class="ai-row">
            <el-button size="small" :loading="aiLoading" @click="handleGenerateDescription">
              <el-icon><MagicStick /></el-icon>
              <span>AI 生成文案</span>
            </el-button>
            <span class="ai-tip">占位功能：接口就绪前用模板生成，生成后可直接修改</span>
          </div>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSubmit">
          {{ form.id ? '保存修改' : '确认新增' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createMerchantProduct,
  generateProductDescription,
  getMerchantProducts,
  PRODUCT_CATEGORIES,
  productStatusOf,
  updateMerchantProduct,
  updateMerchantProductStatus
} from '@/api/merchant'
import { apiStatus } from '@/api/mock'
import { isDemoMode } from '@/utils/demo'
import { formatMoney } from '@/utils/format'

const products = ref([])
const loading = ref(true)
const total = ref(0)
const page = ref(1)
const pageSize = ref(10)
const togglingId = ref(0)

const query = reactive({ keyword: '', status: '' })

const dialogVisible = ref(false)
const saving = ref(false)
const aiLoading = ref(false)
const formRef = ref(null)

const emptyForm = () => ({
  id: null,
  name: '',
  categoryId: PRODUCT_CATEGORIES[0].id,
  price: 12,
  stock: 50,
  image: '',
  description: ''
})

const form = reactive(emptyForm())

const rules = {
  name: [{ required: true, message: '请输入菜品名称', trigger: 'blur' }],
  categoryId: [{ required: true, message: '请选择菜品分类', trigger: 'change' }],
  price: [{ required: true, message: '请输入价格', trigger: 'change' }],
  stock: [{ required: true, message: '请输入库存', trigger: 'change' }]
}

const THUMB_COLORS = ['#409eff', '#67c23a', '#e6a23c', '#f56c6c', '#909399', '#8e6ef7']
const thumbColor = (id) => THUMB_COLORS[Number(id || 0) % THUMB_COLORS.length]
const categoryNameOf = (categoryId) =>
  PRODUCT_CATEGORIES.find((item) => item.id === Number(categoryId))?.name || '未分类'

const hint = computed(() => {
  if (isDemoMode()) return '演示模式：菜品数据保存在浏览器本地，新增/编辑/上下架不会影响真实数据'
  if (apiStatus.degraded) return `后端接口暂不可用（${apiStatus.reason}），已降级为本地演示数据`
  return ''
})

async function loadProducts() {
  loading.value = true
  try {
    const params = { keyword: query.keyword.trim(), page: page.value, size: pageSize.value }
    if (query.status !== '') params.status = query.status
    const data = await getMerchantProducts(params)
    const records = data?.records || data?.list || (Array.isArray(data) ? data : [])
    products.value = records
    total.value = Number(data?.total ?? records.length)
  } catch (error) {
    products.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  page.value = 1
  loadProducts()
}

function handleSizeChange() {
  page.value = 1
  loadProducts()
}

function resetQuery() {
  query.keyword = ''
  query.status = ''
  handleSearch()
}

function resetForm() {
  Object.assign(form, emptyForm())
  formRef.value?.clearValidate()
}

function openCreate() {
  Object.assign(form, emptyForm())
  dialogVisible.value = true
}

function openEdit(row) {
  Object.assign(form, {
    id: row.id,
    name: row.name,
    categoryId: row.categoryId ?? PRODUCT_CATEGORIES[0].id,
    price: Number(row.price),
    stock: Number(row.stock),
    image: row.image || '',
    description: row.description || ''
  })
  dialogVisible.value = true
}

async function handleSubmit() {
  try {
    await formRef.value.validate()
  } catch (error) {
    return
  }
  const payload = {
    name: form.name.trim(),
    categoryId: form.categoryId,
    price: Number(form.price),
    stock: Number(form.stock),
    image: form.image.trim(),
    description: form.description.trim()
  }
  saving.value = true
  try {
    if (form.id) {
      await updateMerchantProduct(form.id, payload)
      ElMessage.success('菜品已更新')
    } else {
      await createMerchantProduct(payload)
      ElMessage.success('菜品已新增')
      page.value = 1
    }
    dialogVisible.value = false
    loadProducts()
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row) {
  const next = row.status === 1 ? 0 : 1
  try {
    await ElMessageBox.confirm(
      next === 1
        ? `上架后「${row.name}」将出现在学生端，确定上架吗？`
        : `下架后「${row.name}」学生端不可见，已下单订单不受影响，确定下架吗？`,
      next === 1 ? '上架菜品' : '下架菜品',
      { type: 'warning', confirmButtonText: next === 1 ? '上架' : '下架', cancelButtonText: '取消' }
    )
  } catch (error) {
    return
  }
  togglingId.value = row.id
  try {
    const updated = await updateMerchantProductStatus(row.id, next)
    const index = products.value.findIndex((item) => item.id === row.id)
    if (index >= 0 && updated) products.value.splice(index, 1, updated)
    ElMessage.success(next === 1 ? '已上架' : '已下架')
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  } finally {
    togglingId.value = 0
  }
}

async function handleGenerateDescription() {
  if (!form.name.trim()) {
    ElMessage.warning('请先填写菜品名称，再生成文案')
    return
  }
  aiLoading.value = true
  try {
    const result = await generateProductDescription({
      name: form.name.trim(),
      categoryId: form.categoryId,
      categoryName: categoryNameOf(form.categoryId)
    })
    form.description = result?.description || ''
    ElMessage.success('已生成菜品介绍，可继续手动润色')
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  } finally {
    aiLoading.value = false
  }
}

onMounted(loadProducts)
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
.head-actions {
  display: flex;
  gap: 8px;
}
.hint {
  margin-bottom: 12px;
}
.filter-card {
  margin-bottom: 16px;
}
.filter-card :deep(.el-card__body) {
  display: flex;
  align-items: center;
  gap: 12px;
}
.search {
  max-width: 260px;
}
.status-select {
  width: 140px;
}
.product-cell {
  display: flex;
  align-items: center;
  gap: 12px;
}
.thumb {
  width: 40px;
  height: 40px;
  flex-shrink: 0;
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 16px;
  overflow: hidden;
}
.thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.product-meta {
  min-width: 0;
}
.product-meta .name {
  font-size: 14px;
  color: #303133;
}
.product-meta .desc {
  margin-top: 2px;
  color: #909399;
  font-size: 12px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 260px;
}
.pager {
  margin-top: 16px;
  justify-content: flex-end;
}
.full {
  width: 100%;
}
.ai-row {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 8px;
  flex-wrap: wrap;
}
.ai-tip {
  color: #c0c4cc;
  font-size: 12px;
}
</style>
