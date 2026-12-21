<template>
  <div class="student-app">
    <header class="s-header">
      <div class="s-header-inner">
        <router-link to="/student/home" class="s-brand">
          <img class="s-brand-logo" :src="logoImg" :alt="SITE_NAME" />
          <span class="s-brand-text">
            <span class="s-brand-name">{{ SITE_NAME }}</span>
            <span class="s-brand-en">{{ SITE_EN }}</span>
          </span>
        </router-link>

        <nav class="s-nav" aria-label="学生端导航">
          <router-link
            v-for="item in navItems"
            :key="item.key"
            :to="item.to"
            class="s-nav-item"
            :class="{ active: isActive(item) }"
          >
            <el-icon><component :is="item.icon" /></el-icon>
            <span>{{ item.title }}</span>
          </router-link>
        </nav>

        <div class="s-header-right">
          <span v-if="demoMode" class="s-demo-chip" title="当前为本地演示模式，数据为本地模拟数据">演示模式</span>
          <NotificationBell />
          <router-link to="/student/cart" class="s-cart" title="购物车">
            <el-badge :value="cartCount" :hidden="!cartCount" :max="99">
              <el-icon :size="21"><ShoppingCart /></el-icon>
            </el-badge>
            <span class="s-cart-text">购物车</span>
          </router-link>

          <el-dropdown trigger="click" @command="handleCommand">
            <span class="s-user">
              <span class="s-avatar">{{ avatarText }}</span>
              <span class="s-nickname">{{ nickname }}</span>
              <el-icon class="s-user-arrow"><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item disabled>当前身份：学生</el-dropdown-item>
                <el-dropdown-item divided command="logout">
                  <el-icon><SwitchButton /></el-icon>
                  退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </header>

    <main class="s-main">
      <router-view v-slot="{ Component, route: childRoute }">
        <transition name="fade-slide" mode="out-in">
          <component :is="Component" :key="childRoute.path" />
        </transition>
      </router-view>
    </main>

    <footer class="s-footer">
      <span>{{ SITE_NAME }} · 校园外卖点餐系统</span>
      <span class="s-footer-dot">·</span>
      <span>学生点餐 · 商家入驻 · 平台管理</span>
    </footer>

    <!-- 移动端底部导航 -->
    <nav class="s-tabbar" aria-label="移动端导航">
      <router-link
        v-for="item in tabItems"
        :key="item.key"
        :to="item.to"
        class="s-tab-item"
        :class="{ active: isTabActive(item) }"
      >
        <span class="s-tab-icon">
          <el-icon :size="20"><component :is="item.icon" /></el-icon>
          <span v-if="item.key === 'cart' && cartCount" class="s-tab-badge">
            {{ cartCount > 99 ? '99+' : cartCount }}
          </span>
        </span>
        <span>{{ item.title }}</span>
      </router-link>
    </nav>

    <!-- AI 点餐悬浮入口（AI 页面自身不显示） -->
    <router-link v-if="route.path !== '/student/ai'" to="/student/ai" class="s-ai-float" title="福小厨">
      <el-icon><MagicStick /></el-icon>
      <span>福小厨</span>
    </router-link>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { SITE_EN, SITE_NAME } from '@/utils/constants'
import { getCart } from '@/api/cart'
import { isDemoMode } from '@/utils/demo'
import NotificationBell from '@/components/common/NotificationBell.vue'
import logoImg from '@/assets/logo.png'
import '@/assets/student.css'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const navItems = [
  { key: 'home', title: '首页', icon: 'House', to: '/student/home' },
  { key: 'shops', title: '美食店铺', icon: 'Food', to: { path: '/student/home', hash: '#shops' } },
  { key: 'orders', title: '我的订单', icon: 'Tickets', to: '/student/orders' },
  { key: 'reviews', title: '我的评价', icon: 'Star', to: '/student/reviews' },
  { key: 'favorites', title: '我的收藏', icon: 'Star', to: '/student/favorites' },
  { key: 'ai', title: '福小厨', icon: 'MagicStick', to: '/student/ai' }
]

const tabItems = [
  { key: 'home', title: '首页', icon: 'House', to: '/student/home' },
  { key: 'orders', title: '订单', icon: 'Tickets', to: '/student/orders' },
  { key: 'reviews', title: '评价', icon: 'Star', to: '/student/reviews' },
  { key: 'favorites', title: '收藏', icon: 'Star', to: '/student/favorites' },
  { key: 'ai', title: '福小厨', icon: 'MagicStick', to: '/student/ai' },
  { key: 'cart', title: '购物车', icon: 'ShoppingCart', to: '/student/cart' }
]

const avatarText = computed(() => (userStore.userInfo?.nickname || '同').slice(0, 1))
const nickname = computed(() => userStore.userInfo?.nickname || '同学')

function isActive(item) {
  if (item.key === 'shops') {
    return route.path === '/student/home' && route.hash === '#shops'
  }
  if (item.key === 'home') {
    return route.path === '/student/home' && route.hash !== '#shops'
  }
  return route.path === item.to
}

function isTabActive(item) {
  if (item.key === 'home') return route.path.startsWith('/student/home') || route.path.startsWith('/student/shop/')
  return route.path === item.to
}

const cartCount = ref(0)
const demoMode = ref(isDemoMode())

async function refreshCartCount() {
  try {
    const data = await getCart()
    const list = Array.isArray(data) ? data : []
    cartCount.value = list.reduce((sum, cart) => sum + Number(cart.totalQuantity || 0), 0)
  } catch (error) {
    // 角标刷新失败不影响页面使用
  }
}

function handleCommand(command) {
  if (command !== 'logout') return
  userStore.logout()
  router.push('/login')
}

watch(
  () => route.fullPath,
  () => {
    refreshCartCount()
    demoMode.value = isDemoMode()
  }
)

onMounted(() => {
  demoMode.value = isDemoMode()
  refreshCartCount()
  window.addEventListener('cart-updated', refreshCartCount)
})

onBeforeUnmount(() => {
  window.removeEventListener('cart-updated', refreshCartCount)
})
</script>

<style scoped>
/* —— 顶部导航栏 —— */
.s-header {
  position: sticky;
  top: 0;
  z-index: 100;
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border-bottom: 1px solid var(--s-border);
}
.s-header-inner {
  max-width: 1200px;
  margin: 0 auto;
  height: 64px;
  padding: 0 24px;
  display: flex;
  align-items: center;
  gap: 28px;
}
.s-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}
.s-brand-logo {
  width: 40px;
  height: 40px;
  border-radius: 11px;
  object-fit: cover;
  box-shadow: 0 4px 12px rgba(255, 138, 36, 0.28);
}
.s-brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.15;
}
.s-brand-name {
  font-size: 19px;
  font-weight: 800;
  letter-spacing: 1px;
  color: var(--s-brown);
}
.s-brand-en {
  font-size: 9px;
  letter-spacing: 2.5px;
  color: var(--s-text-muted);
  font-family: var(--font-mono);
}

.s-nav {
  display: flex;
  align-items: center;
  gap: 6px;
  flex: 1;
  min-width: 0;
}
.s-nav-item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 38px;
  padding: 0 16px;
  border-radius: 999px;
  color: var(--s-text-secondary);
  font-size: 14px;
  font-weight: 500;
  white-space: nowrap;
  transition: background 0.2s ease, color 0.2s ease;
}
.s-nav-item:hover {
  color: var(--s-brown);
  background: var(--s-bg-cream);
}
.s-nav-item.active {
  color: var(--s-brown);
  font-weight: 700;
  background: var(--s-bg-cream);
  box-shadow: inset 0 0 0 1px #ffe3ad;
}

.s-header-right {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-shrink: 0;
}
.s-cart {
  position: relative;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: var(--s-text-primary);
  font-size: 14px;
  padding: 6px 10px;
  border-radius: 999px;
  transition: background 0.2s ease, color 0.2s ease;
}
.s-demo-chip {
  display: inline-flex;
  align-items: center;
  padding: 3px 10px;
  border-radius: 999px;
  background: #fef3e2;
  border: 1px solid #f7d9a8;
  color: #b85f2b;
  font-size: 12px;
  font-weight: 600;
  white-space: nowrap;
}
.s-cart:hover {
  background: var(--s-bg-cream);
  color: var(--s-orange);
}
.s-cart :deep(.el-badge__content) {
  border: none;
  background: var(--s-orange);
  color: #fff;
}
.s-user {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  padding: 4px 8px 4px 4px;
  border-radius: 999px;
  transition: background 0.2s ease;
  outline: none;
}
.s-user:hover {
  background: var(--s-bg-cream);
}
.s-avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: linear-gradient(135deg, var(--warm-gold, #ffb547), var(--warm-orange, #f97316));
  color: #fff;
  font-size: 14px;
  font-weight: 700;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}
.s-nickname {
  font-size: 13px;
  color: var(--s-text-primary);
  max-width: 96px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.s-user-arrow {
  color: var(--s-text-muted);
  font-size: 12px;
}

/* —— 内容区 & 页脚 —— */
.s-main {
  flex: 1;
  min-width: 0;
}
.s-footer {
  padding: 20px 24px 28px;
  text-align: center;
  color: var(--s-text-muted);
  font-size: 12px;
  display: flex;
  justify-content: center;
  gap: 8px;
  flex-wrap: wrap;
}

/* —— 移动端底部导航 —— */
.s-tabbar {
  display: none;
}
.s-tab-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  font-size: 11px;
  color: var(--s-text-secondary);
}
.s-tab-item.active {
  color: var(--s-orange);
  font-weight: 600;
}
.s-tab-icon {
  position: relative;
  display: inline-flex;
}
.s-tab-badge {
  position: absolute;
  top: -6px;
  right: -12px;
  min-width: 16px;
  height: 16px;
  padding: 0 4px;
  border-radius: 999px;
  background: var(--s-orange);
  color: #fff;
  font-size: 10px;
  line-height: 16px;
  text-align: center;
}

/* —— AI 悬浮入口 —— */
.s-ai-float {
  position: fixed;
  right: 28px;
  bottom: 32px;
  z-index: 90;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 10px 18px;
  border-radius: 999px;
  background: linear-gradient(135deg, var(--warm-gold, #ffb547), var(--warm-orange, #f97316));
  color: #5a2d12;
  font-size: 13px;
  font-weight: 700;
  box-shadow: 0 8px 22px rgba(249, 115, 22, 0.35);
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}
.s-ai-float:hover {
  transform: translateY(-2px);
  box-shadow: 0 12px 28px rgba(249, 115, 22, 0.42);
}

@media (max-width: 960px) {
  .s-nav {
    display: none;
  }
  .s-header-inner {
    justify-content: space-between;
    gap: 12px;
    padding: 0 16px;
  }
  .s-cart-text {
    display: none;
  }
  .s-footer {
    display: none;
  }
  .s-tabbar {
    position: fixed;
    left: 0;
    right: 0;
    bottom: 0;
    z-index: 100;
    display: flex;
    justify-content: space-around;
    align-items: center;
    padding: 8px 0 calc(8px + env(safe-area-inset-bottom));
    background: rgba(255, 255, 255, 0.96);
    backdrop-filter: blur(12px);
    border-top: 1px solid var(--s-border);
  }
  .s-ai-float {
    display: none;
  }
}
</style>