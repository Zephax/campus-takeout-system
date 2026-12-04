<template>
  <div class="page-container">
    <h2>AI 点餐助手</h2>
    <el-card>
      <el-input
        v-model="input"
        type="textarea"
        :rows="3"
        placeholder="例如：20 元以内、不要辣、想吃米饭"
        disabled
      />
      <el-alert
        class="notice"
        title="AI 推荐 / 对话点餐待接入 /api/ai/recommend、/api/ai/chat"
        type="info"
        :closable="false"
        show-icon
      />
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'

const input = ref('')
</script>

<style scoped>
.notice {
  margin-top: 16px;
}
</style>
