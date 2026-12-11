<template>
  <el-container class="layout">
    <el-aside width="220px" class="aside">
      <div class="logo">校园外卖</div>
      <el-menu :default-active="activeMenu" router class="menu">
        <el-sub-menu v-if="userStore.role === 'STUDENT'" index="student">
          <template #title>
            <el-icon><Shop /></el-icon><span>学生端</span>
          </template>
          <el-menu-item index="/student/home">店铺列表</el-menu-item>
          <el-menu-item index="/student/cart">购物车</el-menu-item>
          <el-menu-item index="/student/orders">我的订单</el-menu-item>
          <el-menu-item index="/student/ai">AI 点餐助手</el-menu-item>
        </el-sub-menu>
        <el-sub-menu v-if="userStore.role === 'MERCHANT'" index="merchant">
          <template #title>
            <el-icon><Food /></el-icon><span>商家端</span>
          </template>
          <el-menu-item index="/merchant/home">商家首页</el-menu-item>
          <el-menu-item index="/merchant/products">菜品管理</el-menu-item>
          <el-menu-item index="/merchant/orders">订单管理</el-menu-item>
        </el-sub-menu>
        <el-sub-menu v-if="userStore.role === 'ADMIN'" index="admin">
          <template #title>
            <el-icon><Setting /></el-icon><span>管理员端</span>
          </template>
          <el-menu-item index="/admin/users">用户管理</el-menu-item>
          <el-menu-item index="/admin/merchants">商家管理</el-menu-item>
        </el-sub-menu>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="header">
        <div class="title">{{ route.meta.title || '校园外卖点餐系统' }}</div>
        <div class="user">
          <span class="nickname">{{ userStore.userInfo?.nickname || '未登录' }}</span>
          <el-button size="small" @click="handleLogout">退出</el-button>
        </div>
      </el-header>
      <el-main>
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const activeMenu = computed(() => route.path)

function handleLogout() {
  userStore.logout()
  router.push('/login')
}
</script>

<style scoped>
.layout {
  height: 100%;
}
.aside {
  background: #001529;
}
.logo {
  height: 60px;
  line-height: 60px;
  text-align: center;
  color: #fff;
  font-size: 18px;
  font-weight: 600;
  letter-spacing: 2px;
}
.menu {
  border-right: none;
  background: #001529;
  --el-menu-bg-color: #001529;
  --el-menu-text-color: #c0c4cc;
  --el-menu-hover-bg-color: #1f2d3d;
}
.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #fff;
  border-bottom: 1px solid #ebeef5;
}
.title {
  font-size: 16px;
  font-weight: 600;
}
.user {
  display: flex;
  align-items: center;
  gap: 12px;
}
.nickname {
  color: #606266;
}
</style>
