<template>
  <el-popover
    ref="popoverRef"
    placement="bottom-end"
    :width="300"
    trigger="click"
    popper-class="admin-pending-popover"
    @show="handleShow"
  >
    <template #reference>
      <button class="notify-bell" type="button" title="待审核任务">
        <el-badge :is-dot="adminPending.total > 0">
          <el-icon :size="20"><Bell /></el-icon>
        </el-badge>
      </button>
    </template>

    <div class="pending-panel">
      <div class="pending-head">
        <span class="pending-title">待审核任务</span>
        <el-button link type="primary" size="small" @click="adminPending.refresh()">
          刷新
        </el-button>
      </div>

      <div v-if="adminPending.total" class="pending-list">
        <div
          v-for="item in queueRows"
          :key="item.key"
          class="pending-item"
          :class="{ empty: !item.count }"
          @click="handleRowClick(item)"
        >
          <el-icon class="pending-icon"><component :is="item.icon" /></el-icon>
          <div class="pending-body">
            <div class="pending-item-title">{{ item.title }}</div>
            <div class="pending-item-desc">{{ item.count ? `${item.count} 项待处理` : '已清空' }}</div>
          </div>
          <el-icon class="pending-arrow"><ArrowRight /></el-icon>
        </div>
      </div>
      <el-empty v-else description="暂无待审核任务" :image-size="60" />
    </div>
  </el-popover>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAdminPendingStore } from '@/stores/adminPending'

const router = useRouter()
const adminPending = useAdminPendingStore()
const popoverRef = ref(null)

const queueRows = computed(() => [
  { key: 'merchant', tab: 'merchant', title: '商家入驻审核', icon: 'Shop', count: adminPending.merchantPending },
  { key: 'shopChange', tab: 'shopChange', title: '店铺资料修改审核', icon: 'EditPen', count: adminPending.shopChangePending },
  { key: 'report', tab: 'report', title: '举报审核', icon: 'Warning', count: adminPending.reportPending }
])

async function handleShow() {
  await adminPending.refresh()
}

function handleRowClick(item) {
  if (!item.count) return
  popoverRef.value?.hide()
  router.push({ path: '/admin/merchants', query: { tab: item.tab } })
}
</script>

<style scoped>
.notify-bell {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  border: none;
  border-radius: 999px;
  background: transparent;
  color: var(--s-text-primary, #3c3c3c);
  cursor: pointer;
  transition: background 0.2s ease, color 0.2s ease;
}
.notify-bell:hover {
  background: var(--s-bg-cream, #fff7ec);
  color: var(--s-orange, #f97316);
}
.notify-bell :deep(.el-badge__content) {
  border: none;
}
</style>

<style>
/* 弹层挂在 body 下，需用全局样式定制 */
.admin-pending-popover {
  padding: 0;
}
.pending-panel {
  display: flex;
  flex-direction: column;
}
.pending-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  border-bottom: 1px solid #f0f0f0;
}
.pending-title {
  font-size: 14px;
  font-weight: 600;
  color: #333;
}
.pending-list {
  padding: 6px 0;
}
.pending-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 16px;
  cursor: pointer;
  transition: background 0.15s ease;
}
.pending-item:hover {
  background: #fff8ef;
}
.pending-item.empty {
  cursor: default;
}
.pending-item.empty:hover {
  background: transparent;
}
.pending-item.empty .pending-icon,
.pending-item.empty .pending-item-title,
.pending-item.empty .pending-item-desc {
  color: #b0b0b0;
}
.pending-item.empty .pending-arrow {
  display: none;
}
.pending-icon {
  color: #f97316;
  flex-shrink: 0;
}
.pending-body {
  flex: 1;
  min-width: 0;
}
.pending-item-title {
  font-size: 13px;
  font-weight: 600;
  color: #333;
}
.pending-item-desc {
  margin-top: 2px;
  font-size: 12px;
  color: #999;
}
.pending-item:not(.empty) .pending-item-desc {
  color: #f56c6c;
}
.pending-arrow {
  color: #c0c4cc;
  flex-shrink: 0;
}
</style>
