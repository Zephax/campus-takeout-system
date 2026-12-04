<template>
  <div class="page-container">
    <el-page-header :content="`店铺详情 #${route.params.id}`" @back="goBack" />
    <el-card class="block">
      <el-empty description="店铺信息与菜品列表待接入 /api/shops/{id}、/api/shops/{id}/products" />
    </el-card>
  </div>
</template>

<script setup>
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()

function goBack() {
  router.back()
}
</script>

<style scoped>
.block {
  margin-top: 16px;
}
</style>
