<template>
  <el-popover
    ref="popoverRef"
    placement="bottom-end"
    :width="340"
    trigger="click"
    popper-class="notify-popover"
    @show="openList"
  >
    <template #reference>
      <button class="notify-bell" type="button" title="消息通知">
        <el-badge :value="unreadCount" :hidden="!unreadCount" :max="99">
          <el-icon :size="20"><Bell /></el-icon>
        </el-badge>
      </button>
    </template>

    <div class="notify-panel">
      <div class="notify-head">
        <span class="notify-title">消息通知</span>
        <el-button v-if="unreadCount" link type="primary" size="small" @click="readAll">
          全部已读
        </el-button>
      </div>

      <div v-if="list.length" class="notify-list">
        <div
          v-for="item in list"
          :key="item.id"
          class="notify-item"
          :class="{ unread: !item.isRead }"
          @click="handleItemClick(item)"
        >
          <el-icon class="notify-icon"><component :is="typeOf(item.type).icon" /></el-icon>
          <div class="notify-body">
            <div class="notify-item-title">{{ item.title }}</div>
            <div class="notify-item-content">{{ item.content }}</div>
            <div class="notify-item-time">{{ formatTime(item.createTime) }}</div>
          </div>
        </div>
      </div>
      <el-empty v-else description="暂无通知" :image-size="60" />
    </div>
  </el-popover>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import {
  getUnreadCount,
  getNotifications,
  markNotificationRead,
  markAllNotificationsRead,
  notificationTypeOf
} from '@/api/notification'

const router = useRouter()
const userStore = useUserStore()

const popoverRef = ref(null)
const unreadCount = ref(0)
const list = ref([])
let timer = null

async function refresh() {
  try {
    unreadCount.value = Number(await getUnreadCount()) || 0
  } catch (e) {
    // 未读数刷新失败不影响页面使用
  }
}

async function openList() {
  await refresh()
  try {
    const data = await getNotifications({ page: 1, size: 20 })
    list.value = data?.records || []
  } catch (e) {
    list.value = []
  }
}

async function readAll() {
  try {
    await markAllNotificationsRead()
  } catch (e) {
    // 后端不可用时至少同步本地状态
  }
  list.value = list.value.map((item) => ({ ...item, isRead: 1 }))
  unreadCount.value = 0
}

async function handleItemClick(item) {
  if (!item.isRead) {
    item.isRead = 1
    unreadCount.value = Math.max(0, unreadCount.value - 1)
    try {
      await markNotificationRead(item.id)
    } catch (e) {
      // 标记失败不影响跳转
    }
  }
  navigate(item)
  popoverRef.value?.hide()
}

function navigate(item) {
  const merchant = userStore.role === 'MERCHANT'
  if (item.refType === 'order') {
    router.push(merchant ? '/merchant/orders' : '/student/orders')
  } else {
    router.push(merchant ? '/merchant/reviews' : '/student/reviews')
  }
}

function typeOf(type) {
  return notificationTypeOf(type)
}

function formatTime(iso) {
  if (!iso) return ''
  const date = new Date(iso)
  const now = new Date()
  const pad = (n) => String(n).padStart(2, '0')
  const hm = `${pad(date.getHours())}:${pad(date.getMinutes())}`
  if (date.toDateString() === now.toDateString()) return `今天 ${hm}`
  return `${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${hm}`
}

onMounted(() => {
  refresh()
  timer = setInterval(refresh, 30000)
})

onBeforeUnmount(() => {
  if (timer) clearInterval(timer)
})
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
.notify-popover {
  padding: 0;
}
.notify-panel {
  display: flex;
  flex-direction: column;
  max-height: 400px;
}
.notify-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  border-bottom: 1px solid #f0f0f0;
}
.notify-title {
  font-size: 14px;
  font-weight: 600;
  color: #333;
}
.notify-list {
  overflow-y: auto;
  padding: 6px 0;
}
.notify-item {
  position: relative;
  display: flex;
  gap: 10px;
  padding: 10px 16px;
  cursor: pointer;
  transition: background 0.15s ease;
}
.notify-item:hover {
  background: #fff8ef;
}
.notify-item.unread {
  background: #fffaf3;
}
.notify-item.unread::before {
  content: '';
  position: absolute;
  left: 6px;
  top: 50%;
  transform: translateY(-50%);
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #f56c6c;
}
.notify-icon {
  margin-top: 2px;
  color: #f97316;
  flex-shrink: 0;
}
.notify-body {
  flex: 1;
  min-width: 0;
}
.notify-item-title {
  font-size: 13px;
  font-weight: 600;
  color: #333;
}
.notify-item-content {
  margin-top: 3px;
  font-size: 12px;
  color: #666;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.notify-item-time {
  margin-top: 4px;
  font-size: 11px;
  color: #b0b0b0;
}
</style>