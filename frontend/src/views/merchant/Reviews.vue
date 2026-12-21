<template>
  <div class="page-container">
    <div class="page-head">
      <div>
        <h2>评价管理</h2>
        <p class="sub">查看本店顾客评价，及时回复提升口碑</p>
      </div>
      <el-button :loading="loading" @click="loadReviews">
        <el-icon><Refresh /></el-icon>
        <span>刷新</span>
      </el-button>
    </div>

    <el-alert v-if="hint" class="hint" :title="hint" type="warning" :closable="false" show-icon />

    <el-card shadow="never" class="tech-card">
      <el-table v-loading="loading" :data="reviews" empty-text="暂无顾客评价">
        <el-table-column label="订单号 / 评价时间" min-width="170">
          <template #default="{ row }">
            <div class="order-no">{{ row.orderNo }}</div>
            <div class="order-time">{{ formatDateTime(row.createTime) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="顾客" width="120">
          <template #default="{ row }">
            {{ row.userNickname || '匿名用户' }}
          </template>
        </el-table-column>
        <el-table-column label="菜品评分" min-width="220">
          <template #default="{ row }">
            <div v-for="item in row.items" :key="item.productId" class="item-line">
              <span class="item-name">{{ item.productName }}</span>
              <span class="item-stars" aria-hidden="true">
                <span v-for="n in 5" :key="n" class="star" :class="{ on: n <= Number(item.rating) }">★</span>
              </span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="评价内容" min-width="240">
          <template #default="{ row }">
            <div class="content">{{ row.content || '（未填写文字评价）' }}</div>
            <div v-if="row.images && row.images.length" class="img-thumbs">
              <el-image
                v-for="(img, idx) in row.images"
                :key="idx"
                :src="img"
                fit="cover"
                class="img-thumb"
                :preview-src-list="row.images"
                :initial-index="idx"
                preview-teleported
              >
                <template #error><span class="img-thumb-error">加载失败</span></template>
              </el-image>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="商家回复" min-width="200">
          <template #default="{ row }">
            <template v-if="row.reply">
              <div class="reply-text">{{ row.reply }}</div>
              <div class="reply-time">{{ formatDateTime(row.replyTime) }}</div>
            </template>
            <span v-else class="no-reply">暂未回复</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" align="center" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" plain @click="openReply(row)">
              {{ row.reply ? '修改回复' : '回复' }}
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
        @current-change="loadReviews"
      />
    </el-card>

    <el-dialog v-model="replyVisible" title="回复评价" width="520px">
      <template v-if="currentReview">
        <div class="dialog-review">
          <div class="dialog-head">
            <span class="dialog-user">{{ currentReview.userNickname || '匿名用户' }}</span>
            <span class="dialog-order">{{ currentReview.orderNo }}</span>
          </div>
          <div v-if="currentReview.content" class="dialog-content">{{ currentReview.content }}</div>
          <div v-if="currentReview.images && currentReview.images.length" class="dialog-images">
            <el-image
              v-for="(img, idx) in currentReview.images"
              :key="idx"
              :src="img"
              fit="cover"
              class="dialog-img"
              :preview-src-list="currentReview.images"
              :initial-index="idx"
              preview-teleported
            >
              <template #error><span class="dialog-img-error">加载失败</span></template>
            </el-image>
          </div>
        </div>
        <el-input
          v-model="replyForm"
          type="textarea"
          :rows="4"
          maxlength="500"
          show-word-limit
          placeholder="请输入回复内容，最多 500 字"
        />
      </template>
      <template #footer>
        <el-button @click="replyVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitReply">提交回复</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getMerchantReviews, replyMerchantReview } from '@/api/merchant'
import { apiStatus } from '@/api/mock'
import { isDemoMode } from '@/utils/demo'
import { formatDateTime } from '@/utils/format'

const reviews = ref([])
const loading = ref(true)
const total = ref(0)
const page = ref(1)
const pageSize = ref(10)

const replyVisible = ref(false)
const currentReview = ref(null)
const replyForm = ref('')
const submitting = ref(false)

const hint = computed(() => {
  if (isDemoMode()) return '演示模式：评价为本地假数据，回复仅保存在浏览器'
  if (apiStatus.degraded) return `后端接口暂不可用（${apiStatus.reason}），已降级为本地演示数据`
  return ''
})

async function loadReviews() {
  loading.value = true
  try {
    const data = await getMerchantReviews({ page: page.value, size: pageSize.value })
    const records = data?.records || data?.list || (Array.isArray(data) ? data : [])
    reviews.value = records
    total.value = Number(data?.total ?? records.length)
  } catch (error) {
    reviews.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function openReply(row) {
  currentReview.value = row
  replyForm.value = row.reply || ''
  replyVisible.value = true
}

async function submitReply() {
  const content = String(replyForm.value || '').trim()
  if (!content) {
    ElMessage.warning('请填写回复内容')
    return
  }
  submitting.value = true
  try {
    const updated = await replyMerchantReview(currentReview.value.orderId, { reply: content })
    const index = reviews.value.findIndex((item) => item.orderId === updated.orderId)
    if (index >= 0) reviews.value.splice(index, 1, updated)
    replyVisible.value = false
    ElMessage.success('回复成功')
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  } finally {
    submitting.value = false
  }
}

onMounted(loadReviews)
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
.order-no {
  font-size: 13px;
  color: #303133;
}
.order-time {
  margin-top: 2px;
  color: #909399;
  font-size: 12px;
}
.item-line {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  font-size: 13px;
  color: #606266;
}
.item-name {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.item-stars {
  display: inline-flex;
  gap: 1px;
  flex-shrink: 0;
}
.star {
  color: #e5e0d3;
  font-size: 13px;
  line-height: 1;
}
.star.on {
  color: #ffb020;
}
.content {
  color: #606266;
  font-size: 13px;
  line-height: 1.6;
  white-space: pre-wrap;
}
.img-thumbs {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 8px;
}
.img-thumb {
  width: 56px;
  height: 56px;
  border-radius: 6px;
  cursor: pointer;
  flex-shrink: 0;
}
.img-thumb-error {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
  font-size: 11px;
  color: #909399;
}
.reply-text {
  color: #303133;
  font-size: 13px;
  line-height: 1.6;
  white-space: pre-wrap;
}
.reply-time {
  margin-top: 2px;
  color: #909399;
  font-size: 12px;
}
.no-reply {
  color: #c0c4cc;
  font-size: 13px;
}
.pager {
  margin-top: 16px;
  justify-content: flex-end;
}
.dialog-review {
  padding: 12px 14px;
  margin-bottom: 14px;
  background: #f8fafd;
  border: 1px solid #ebeef5;
  border-radius: 10px;
}
.dialog-head {
  display: flex;
  align-items: baseline;
  gap: 10px;
}
.dialog-user {
  font-weight: 600;
  color: #303133;
  font-size: 14px;
}
.dialog-order {
  color: #909399;
  font-size: 12px;
}
.dialog-content {
  margin-top: 8px;
  color: #606266;
  font-size: 13px;
  line-height: 1.6;
  white-space: pre-wrap;
}
.dialog-images {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 10px;
}
.dialog-img {
  width: 72px;
  height: 72px;
  border-radius: 8px;
  cursor: pointer;
  flex-shrink: 0;
}
.dialog-img-error {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
  font-size: 11px;
  color: #909399;
}
</style>