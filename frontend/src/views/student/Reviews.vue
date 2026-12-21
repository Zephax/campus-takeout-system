<template>
  <div class="s-page reviews-page">
    <div class="s-page-head">
      <div>
        <h2>我的评价</h2>
        <p class="s-sub">仅已完成的订单可以评价，评价可附图片，商家可回复</p>
      </div>
      <el-button :loading="loading" @click="reloadAll">刷新</el-button>
    </div>

    <el-alert v-if="hint" class="hint" :title="hint" type="warning" :closable="false" show-icon />

    <el-tabs v-model="activeTab" class="review-tabs">
      <el-tab-pane :name="'pending'" :label="`待评价${pendingCount ? ` (${pendingCount})` : ''}`" />
      <el-tab-pane :name="'mine'" :label="`我的评价${mineTotal ? ` (${mineTotal})` : ''}`" />
    </el-tabs>

    <!-- 待评价 -->
    <div v-if="activeTab === 'pending'">
      <div v-if="loading" class="s-skeleton">
        <el-skeleton :rows="5" animated />
      </div>

      <EmptyState v-else-if="!pendingOrders.length" emoji="📝" title="暂无待评价订单" description="完成订单后即可在这里评价">
        <el-button type="primary" @click="router.push('/student/orders')">去订单页看看</el-button>
      </EmptyState>

      <article v-else v-for="order in pendingOrders" :key="order.id" class="review-card s-card">
        <div class="rc-head">
          <div class="rc-shop">{{ order.shopName || '店铺' }}</div>
          <span class="rc-time">{{ formatDateTime(order.createTime) }}</span>
        </div>
        <div class="rc-items">
          <div v-for="item in order.items" :key="item.id" class="rc-item">
            <el-image v-if="item.productImage" :src="item.productImage" fit="cover" class="rc-thumb">
              <template #error><span class="rc-thumb-text">{{ (item.productName || '?').slice(0, 1) }}</span></template>
            </el-image>
            <span v-else class="rc-thumb rc-thumb-text">{{ (item.productName || '?').slice(0, 1) }}</span>
            <span class="rc-name">{{ item.productName }}</span>
            <span class="rc-qty">×{{ item.quantity }}</span>
          </div>
        </div>
        <div class="rc-foot">
          <span class="rc-meta">订单号 {{ order.orderNo }}</span>
          <el-button size="small" type="primary" @click="openReview(order)">去评价</el-button>
        </div>
      </article>
    </div>

    <!-- 我的评价 -->
    <div v-else>
      <div v-if="loading" class="s-skeleton">
        <el-skeleton :rows="5" animated />
      </div>

      <EmptyState v-else-if="!myReviews.length" emoji="⭐" title="还没有评价" description="评价过的订单会出现在这里" />

      <div v-else class="mine-list">
        <div v-for="review in myReviews" :key="review.orderId" class="review-card s-card mine-card">
          <div class="rc-head">
            <div class="rc-shop">
              {{ review.shopName || '店铺' }}
              <el-tag v-if="review.orderNo" size="small" type="info" effect="plain" class="order-no-tag">{{ review.orderNo }}</el-tag>
            </div>
            <span class="rc-time">{{ formatDateTime(review.createTime) }}</span>
          </div>

          <div class="rc-items">
            <span v-for="item in review.items" :key="item.productId" class="rc-item-tag">
              {{ item.productName }} <span class="mono">{{ item.rating }}分</span>
            </span>
          </div>

          <div class="rc-stars" aria-hidden="true">
            <span v-for="n in 5" :key="n" class="rc-star" :class="{ on: n <= reviewAvg(review) }">★</span>
          </div>

          <p v-if="review.content" class="rc-content">{{ review.content }}</p>

          <div v-if="review.images && review.images.length" class="rc-images">
            <el-image
              v-for="(img, idx) in review.images"
              :key="idx"
              :src="img"
              fit="cover"
              class="rc-img"
              :preview-src-list="review.images"
              :initial-index="idx"
              preview-teleported
            >
              <template #error><span class="rc-img-error">加载失败</span></template>
            </el-image>
          </div>

          <div v-if="review.reply" class="rc-reply">
            <span class="reply-label">商家回复</span>
            <span class="reply-text">{{ review.reply }}</span>
            <span class="reply-time">{{ formatDateTime(review.replyTime) }}</span>
          </div>
        </div>

        <div v-if="myReviews.length < mineTotal" class="mine-more">
          <el-button size="small" text type="primary" :loading="loadingMore" @click="loadMoreMine">加载更多</el-button>
        </div>
      </div>
    </div>

    <!-- 评价弹窗 -->
    <el-dialog v-model="reviewVisible" title="评价订单" width="560px" :close-on-click-modal="false">
      <template v-if="reviewTarget">
        <div class="review-shop">{{ reviewTarget.shopName || '店铺' }} · 订单号 {{ reviewTarget.orderNo }}</div>

        <div class="review-tip-row">
          <span class="review-tip">为每个菜品打分</span>
          <el-button link type="primary" size="small" @click="fillAllFive">全部好评</el-button>
        </div>

        <div class="review-items">
          <div v-for="item in reviewTarget.items" :key="item.id" class="review-item">
            <span class="review-item-name">{{ item.productName }}</span>
            <el-rate v-model="reviewForm.ratings[item.productId]" :max="5" show-score score-template="{value} 分" />
          </div>
        </div>

        <div class="review-content">
          <div class="review-tip">整单文字评价（选填）</div>
          <el-input
            v-model="reviewForm.content"
            type="textarea"
            :rows="3"
            maxlength="500"
            show-word-limit
            placeholder="说说味道、分量或配送体验吧～"
          />
        </div>

        <div class="review-images">
          <div class="review-tip">晒图（选填，最多 6 张）</div>
          <div class="img-grid">
            <div v-for="(img, idx) in reviewForm.images" :key="idx" class="img-cell">
              <el-image :src="img" fit="cover" class="img-preview">
                <template #error><span class="img-error">加载失败</span></template>
              </el-image>
              <el-button class="img-remove" link type="danger" size="small" @click="removeImage(idx)">
                <el-icon><Delete /></el-icon>
              </el-button>
            </div>
            <el-upload
              v-if="reviewForm.images.length < 6"
              class="img-uploader"
              accept="image/jpeg,image/png,image/webp,image/gif"
              :auto-upload="false"
              :show-file-list="false"
              :disabled="imageUploading"
              :on-change="handleImageChange"
            >
              <div class="img-uploader-inner">
                <el-icon v-if="imageUploading" class="is-loading"><Loading /></el-icon>
                <el-icon v-else><Plus /></el-icon>
                <div class="uploader-text">{{ imageUploading ? '处理中…' : '添加图片' }}</div>
              </div>
            </el-upload>
          </div>
        </div>
      </template>

      <template #footer>
        <el-button :disabled="reviewSubmitting" @click="reviewVisible = false">取消</el-button>
        <el-button type="primary" :loading="reviewSubmitting" @click="submitReview">提交评价</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import EmptyState from '@/components/student/EmptyState.vue'
import { getMyReviews, getOrders, reviewOrder } from '@/api/order'
import { apiStatus } from '@/api/mock'
import { isDemoMode } from '@/utils/demo'
import { formatDateTime } from '@/utils/format'
import { compressImage, validateImageFile } from '@/utils/image'

const router = useRouter()

const activeTab = ref('pending')
const loading = ref(true)
const loadingMore = ref(false)

const pendingOrders = ref([])
const myReviews = ref([])
const mineTotal = ref(0)
const minePage = ref(1)
const MINE_PAGE_SIZE = 10

const reviewVisible = ref(false)
const reviewSubmitting = ref(false)
const reviewTarget = ref(null)
const imageUploading = ref(false)
const reviewForm = reactive({ ratings: {}, content: '', images: [] })

const pendingCount = computed(() => pendingOrders.value.length)

const hint = computed(() => {
  if (isDemoMode()) return '演示模式：订单为浏览器本地假数据，评价不会写入后端'
  if (apiStatus.degraded) return `后端接口暂不可用（${apiStatus.reason}），已降级为演示数据`
  return ''
})

function reviewAvg(review) {
  const items = Array.isArray(review.items) ? review.items : []
  if (!items.length) return 0
  const sum = items.reduce((acc, item) => acc + Number(item.rating || 0), 0)
  return Math.round(sum / items.length)
}

async function loadPending() {
  try {
    const data = await getOrders()
    const list = Array.isArray(data) ? data : []
    pendingOrders.value = list.filter((order) => order.orderStatus === 'COMPLETED' && !order.reviewed)
  } catch (error) {
    pendingOrders.value = []
  }
}

async function loadMine(reset = true) {
  if (reset) {
    minePage.value = 1
  }
  try {
    const data = await getMyReviews({ page: minePage.value, size: MINE_PAGE_SIZE })
    const records = Array.isArray(data?.records) ? data.records : []
    if (reset) {
      myReviews.value = records
    } else {
      myReviews.value = myReviews.value.concat(records)
    }
    mineTotal.value = Number(data?.total ?? records.length)
  } catch (error) {
    if (reset) myReviews.value = []
  }
}

async function reloadAll() {
  loading.value = true
  try {
    await Promise.all([loadPending(), loadMine(true)])
  } finally {
    loading.value = false
  }
}

async function loadMoreMine() {
  if (loadingMore.value) return
  loadingMore.value = true
  minePage.value += 1
  try {
    await loadMine(false)
  } finally {
    loadingMore.value = false
  }
}

function openReview(order) {
  if (!order || !order.items?.length) return
  reviewTarget.value = order
  const ratings = {}
  order.items.forEach((item) => {
    ratings[item.productId] = 0
  })
  reviewForm.ratings = ratings
  reviewForm.content = ''
  reviewForm.images = []
  reviewVisible.value = true
}

function fillAllFive() {
  if (!reviewTarget.value) return
  const ratings = {}
  reviewTarget.value.items.forEach((item) => {
    ratings[item.productId] = 5
  })
  reviewForm.ratings = ratings
}

async function handleImageChange(uploadFile) {
  const file = uploadFile?.raw
  const message = validateImageFile(file)
  if (message) {
    ElMessage.error(message)
    return
  }
  imageUploading.value = true
  try {
    const dataUrl = await compressImage(file, 800, 0.8)
    reviewForm.images.push(dataUrl)
  } catch (error) {
    ElMessage.error(error?.message || '图片处理失败，请换一张图片')
  } finally {
    imageUploading.value = false
  }
}

function removeImage(index) {
  reviewForm.images.splice(index, 1)
}

async function submitReview() {
  const target = reviewTarget.value
  if (!target) return
  const items = (target.items || []).map((item) => ({
    productId: item.productId,
    rating: Number(reviewForm.ratings[item.productId] || 0)
  }))
  if (items.some((item) => item.rating < 1)) {
    ElMessage.warning('请为每个菜品打分（1-5 星）')
    return
  }
  reviewSubmitting.value = true
  try {
    await reviewOrder(target.id, {
      content: reviewForm.content,
      images: reviewForm.images,
      items
    })
    reviewVisible.value = false
    ElMessage.success('评价成功，感谢你的反馈')
    await reloadAll()
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  } finally {
    reviewSubmitting.value = false
  }
}

onMounted(reloadAll)
</script>

<style scoped>
.hint {
  margin-bottom: 14px;
}

.review-tabs {
  margin-bottom: 4px;
}
.review-tabs :deep(.el-tabs__nav-wrap::after) {
  display: none;
}
.review-tabs :deep(.el-tabs__active-bar) {
  display: none;
}
.review-tabs :deep(.el-tabs__item) {
  height: 36px;
  line-height: 36px;
  padding: 0 18px;
  margin-right: 8px;
  border-radius: 999px;
  background: var(--s-bg-card);
  border: 1px solid var(--s-border);
  color: var(--s-text-secondary);
  font-size: 13px;
  transition: all 0.2s ease;
}
.review-tabs :deep(.el-tabs__item:hover) {
  color: var(--s-orange);
  border-color: #ffcf8a;
}
.review-tabs :deep(.el-tabs__item.is-active) {
  background: linear-gradient(135deg, var(--warm-gold, #ffb547), var(--warm-orange, #f97316));
  border-color: transparent;
  color: #5a2d12;
  font-weight: 700;
  box-shadow: 0 6px 16px rgba(249, 115, 22, 0.28);
}

.review-card {
  margin-bottom: 14px;
  padding: 16px 18px;
}
.rc-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding-bottom: 12px;
  border-bottom: 1px dashed var(--s-border);
}
.rc-shop {
  font-weight: 700;
  color: var(--s-text-primary);
  display: flex;
  align-items: center;
  gap: 8px;
}
.rc-time {
  font-size: 12px;
  color: var(--s-text-secondary);
}
.rc-items {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin: 12px 0;
}
.rc-item {
  display: flex;
  align-items: center;
  gap: 8px;
  width: calc(50% - 4px);
  min-width: 200px;
}
.rc-thumb {
  width: 40px;
  height: 40px;
  border-radius: 8px;
  flex: none;
  background: var(--s-bg-cream);
}
.rc-thumb-text {
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--s-text-secondary);
  font-weight: 700;
}
.rc-name {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.rc-qty {
  color: var(--s-text-secondary);
  font-size: 13px;
}
.rc-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}
.rc-meta {
  font-size: 12px;
  color: var(--s-text-secondary);
}

.mine-card .rc-items {
  margin-bottom: 4px;
}
.rc-item-tag {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 2px 10px;
  border-radius: 999px;
  background: var(--s-bg-cream);
  color: var(--s-text-secondary);
  font-size: 12px;
}
.rc-stars {
  display: flex;
  gap: 2px;
  margin: 4px 0 8px;
}
.rc-star {
  color: #e3e6ec;
  font-size: 16px;
}
.rc-star.on {
  color: #ffb547;
}
.rc-content {
  margin: 0;
  color: var(--s-text-primary);
  font-size: 14px;
  line-height: 1.6;
  white-space: pre-wrap;
}
.rc-images {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 10px;
}
.rc-img {
  width: 84px;
  height: 84px;
  border-radius: 8px;
  cursor: pointer;
}
.rc-img-error {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
  font-size: 11px;
  color: var(--s-text-secondary);
}
.rc-reply {
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  gap: 8px;
  margin-top: 12px;
  padding: 10px 12px;
  border-radius: 8px;
  background: var(--s-bg-cream);
}
.reply-label {
  font-size: 12px;
  color: var(--s-orange);
  font-weight: 700;
}
.reply-text {
  flex: 1;
  font-size: 13px;
  color: var(--s-text-primary);
}
.reply-time {
  font-size: 12px;
  color: var(--s-text-secondary);
}
.mine-more {
  text-align: center;
  padding: 4px 0 12px;
}

.review-shop {
  padding: 10px 12px;
  margin-bottom: 14px;
  border-radius: 8px;
  background: var(--s-bg-cream);
  color: var(--s-text-secondary);
  font-size: 13px;
}
.review-tip-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}
.review-tip {
  font-size: 13px;
  font-weight: 700;
  color: var(--s-text-primary);
}
.review-items {
  margin-bottom: 14px;
}
.review-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 8px 0;
  border-bottom: 1px dashed var(--s-border);
}
.review-item-name {
  font-size: 14px;
  color: var(--s-text-primary);
}
.review-content {
  margin-bottom: 14px;
}
.review-content .review-tip {
  margin-bottom: 8px;
}
.review-images .review-tip {
  margin-bottom: 8px;
}
.img-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}
.img-cell {
  position: relative;
  width: 84px;
  height: 84px;
}
.img-preview {
  width: 100%;
  height: 100%;
  border-radius: 8px;
}
.img-error {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
  font-size: 11px;
  color: var(--s-text-secondary);
}
.img-remove {
  position: absolute;
  top: -8px;
  right: -8px;
  width: 20px;
  height: 20px;
  border-radius: 50%;
  background: #fff;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.2);
}
.img-uploader {
  width: 84px;
  height: 84px;
}
.img-uploader :deep(.el-upload) {
  width: 100%;
  height: 100%;
  border: 1px dashed var(--s-border);
  border-radius: 8px;
  cursor: pointer;
  transition: border-color 0.2s ease;
}
.img-uploader :deep(.el-upload:hover) {
  border-color: var(--s-orange);
}
.img-uploader-inner {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  gap: 4px;
  color: var(--s-text-secondary);
  font-size: 12px;
}
</style>