<template>
  <router-view v-slot="{ Component }">
    <transition name="fade-slide" mode="out-in">
      <component :is="Component" />
    </transition>
  </router-view>
</template>

<script setup>
// 根组件：承载路由出口，并为顶层路由（登录/布局）切换提供过渡。
// 子路由（各页面）之间的过渡由 BasicLayout 内部的 router-view 过渡完成。
</script>
