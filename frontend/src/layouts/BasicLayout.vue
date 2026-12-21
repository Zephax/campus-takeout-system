<template>
  <el-container class="layout">
    <el-aside width="220px" class="aside">
      <div class="side-inner">
        <div class="brand">
          <div class="brand-logo">{{ logoMark }}</div>
          <div class="brand-text">
            <span class="brand-name">{{ SITE_NAME }}</span>
            <span class="brand-en">{{ SITE_EN }}</span>
          </div>
        </div>

        <div v-if="roleMeta" class="role-badge" :style="{ '--role-color': roleMeta.color }">
          <span class="role-dot"></span>
          <span>{{ roleMeta.label }}</span>
        </div>

        <el-menu :default-active="activeMenu" router class="side-menu">
          <el-menu-item v-for="item in menuItems" :key="item.path" :index="item.path">
            <el-icon><component :is="item.icon" /></el-icon>
            <span>{{ item.title }}</span>
          </el-menu-item>
        </el-menu>

        <div class="side-footer">
          <div class="user-card">
            <div class="avatar">{{ avatarText }}</div>
            <div class="user-meta">
              <div class="nickname">{{ userStore.userInfo?.nickname || '未登录' }}</div>
              <div class="role">{{ roleMeta?.label || '' }}</div>
            </div>
            <el-button link class="logout" title="退出登录" @click="handleLogout">
              <el-icon><SwitchButton /></el-icon>
            </el-button>
          </div>
          <div class="system-info">
            <span>{{ SITE_EN }} · 0.1.0</span>
            <span v-if="demoMode" class="demo-chip">演示模式</span>
          </div>
        </div>
      </div>
    </el-aside>

    <el-container class="main">
      <el-header class="header">
        <div class="header-title">
          <span class="accent"></span>
          <span>{{ route.meta.title || SITE_TITLE }}</span>
        </div>
        <div v-if="isMerchant && merchantShopStore.shopName" class="header-shop">
          <el-icon class="shop-icon"><Shop /></el-icon>
          <span class="shop-name">{{ merchantShopStore.shopName }}</span>
          <el-tag v-if="merchantShopStore.businessStatus" :type="merchantShopStore.businessStatus === 'OPEN' ? 'success' : 'info'" size="small" effect="light">
            {{ merchantShopStore.businessStatus === 'OPEN' ? '营业中' : '已打烊' }}
          </el-tag>
        </div>
      </el-header>
      <el-main class="content">
        <router-view v-slot="{ Component, route: childRoute }">
          <transition name="fade-slide" mode="out-in">
            <component :is="Component" :key="childRoute.path" />
          </transition>
        </router-view>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { useMerchantShopStore } from '@/stores/merchantShop'
import { MENU_BY_ROLE, ROLE_META, SITE_EN, SITE_NAME, SITE_TITLE } from '@/utils/constants'
import { isDemoMode } from '@/utils/demo'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const merchantShopStore = useMerchantShopStore()

const activeMenu = computed(() => route.path)
const roleMeta = computed(() => ROLE_META[userStore.role] || null)
const menuItems = computed(() => MENU_BY_ROLE[userStore.role] || [])
const logoMark = computed(() => SITE_NAME.slice(0, 1))
const avatarText = computed(() => (userStore.userInfo?.nickname || '未').slice(0, 1))
const demoMode = computed(() => isDemoMode())

const isMerchant = computed(() => userStore.role === 'MERCHANT')

async function loadShop() {
  if (!isMerchant.value) {
    merchantShopStore.reset()
    return
  }
  try {
    await merchantShopStore.load()
  } catch (e) {
    merchantShopStore.reset()
  }
}

onMounted(loadShop)
watch(isMerchant, loadShop)

function handleLogout() {
  userStore.logout()
  router.push('/login')
}
</script>

<style scoped>
.layout {
  height: 100%;
}

/* —— 侧边栏：白底 + 右侧细分割线 —— */
.aside {
  display: flex;
  position: relative;
  overflow: hidden;
  background: var(--side-bg);
  border-right: 1px solid var(--border-color);
}
.side-inner {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  height: 100%;
  width: 100%;
}

/* —— Logo 区 —— */
.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 20px 18px 12px;
}
.brand-logo {
  width: 40px;
  height: 40px;
  border-radius: 12px;
  background: var(--grad-brand);
  color: #fff;
  font-size: 20px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  box-shadow: 0 4px 12px rgba(255, 138, 0, 0.35);
}
.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.2;
  min-width: 0;
}
.brand-name {
  font-size: 18px;
  font-weight: 700;
  letter-spacing: 1px;
  color: var(--text-primary);
}
.brand-en {
  margin-top: 3px;
  font-size: 10px;
  letter-spacing: 3px;
  color: var(--side-text-dim);
  font-family: var(--font-mono);
}

/* —— 角色徽章 —— */
.role-badge {
  align-self: flex-start;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin: 0 18px 8px;
  padding: 3px 10px;
  border-radius: 999px;
  font-size: 11px;
  color: var(--role-color);
  background: var(--side-active-bg);
  border: 1px solid var(--role-color);
}
.role-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--role-color);
}

/* —— 平铺菜单 —— */
.side-menu {
  flex: 1;
  border-right: none;
  background: transparent;
  padding: 4px 12px;
  --el-menu-bg-color: transparent;
  --el-menu-text-color: var(--side-text);
  --el-menu-hover-bg-color: transparent;
  --el-menu-active-color: var(--brand-primary);
  --el-menu-item-height: 46px;
}
.side-menu :deep(.el-menu-item) {
  position: relative;
  margin: 4px 0;
  border-radius: 10px;
  color: var(--side-text);
  transition: color 0.2s ease, background 0.2s ease;
}
.side-menu :deep(.el-menu-item .el-icon) {
  color: #8a9099;
  transition: transform 0.2s ease, color 0.2s ease;
}
.side-menu :deep(.el-menu-item:hover) {
  background: #fff8ec;
  color: var(--text-primary);
}
.side-menu :deep(.el-menu-item:hover .el-icon) {
  transform: scale(1.08);
  color: var(--brand-primary);
}
.side-menu :deep(.el-menu-item.is-active) {
  color: var(--brand-primary);
  font-weight: 600;
  background: var(--side-active-bg);
}
.side-menu :deep(.el-menu-item.is-active .el-icon) {
  color: var(--brand-primary);
}
.side-menu :deep(.el-menu-item.is-active::before) {
  content: '';
  position: absolute;
  left: 0;
  top: 50%;
  transform: translateY(-50%);
  width: 3px;
  height: 20px;
  border-radius: 2px;
  background: var(--brand-primary);
  box-shadow: 0 0 8px rgba(255, 122, 0, 0.45);
}

/* —— 底部用户卡片 —— */
.side-footer {
  padding: 12px;
  border-top: 1px solid var(--border-color);
}
.user-card {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  border-radius: 12px;
  background: #f7f7f8;
  border: 1px solid var(--border-color);
}
.avatar {
  width: 38px;
  height: 38px;
  border-radius: 50%;
  background: var(--grad-brand);
  color: #fff;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  box-shadow: 0 3px 10px rgba(255, 138, 0, 0.3);
}
.user-meta {
  flex: 1;
  min-width: 0;
}
.nickname {
  color: var(--text-primary);
  font-size: 13px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.role {
  color: var(--side-text-dim);
  font-size: 11px;
}
.logout {
  color: var(--side-text-dim);
  flex-shrink: 0;
}
.logout:hover {
  color: #f56c6c;
}
.system-info {
  margin-top: 8px;
  padding: 0 4px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: #a8aeb7;
  font-size: 10px;
  font-family: var(--font-mono);
  letter-spacing: 1px;
}
.demo-chip {
  color: var(--brand-primary);
}

/* —— 内容区 —— */
.main {
  min-width: 0;
}
.header {
  display: flex;
  align-items: center;
  height: 60px;
  padding: 0 24px;
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(14px);
  -webkit-backdrop-filter: blur(14px);
  border-bottom: 1px solid var(--border-color);
}
.header-title {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary);
}
.accent {
  width: 4px;
  height: 18px;
  border-radius: 2px;
  background: var(--grad-brand);
  box-shadow: 0 0 8px rgba(255, 138, 0, 0.35);
}
.header-shop {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 14px;
  border-radius: 999px;
  background: var(--side-active-bg);
  border: 1px solid var(--border-color);
}
.shop-icon {
  color: var(--brand-primary);
  font-size: 16px;
  flex-shrink: 0;
}
.shop-name {
  max-width: 260px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 15px;
  font-weight: 700;
  color: var(--text-primary);
}
.content {
  padding: 0;
  background: var(--content-bg);
}
</style>