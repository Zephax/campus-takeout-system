<template>
  <router-view />
</template>

<script setup>
// 根组件：承载路由出口。跨布局切换（登录 ↔ 学生端/商家端/管理端）不做顶层过渡，
// 各布局内部的 router-view 负责页面之间的过渡，避免 out-in 过渡残留旧组件 DOM。
</script>
