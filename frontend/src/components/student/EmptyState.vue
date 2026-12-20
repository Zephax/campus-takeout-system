<template>
  <div class="empty-state">
    <div class="empty-emoji">{{ emoji }}</div>
    <div class="empty-title">{{ title }}</div>
    <p v-if="description" class="empty-desc">{{ description }}</p>
    <div v-if="$slots.default" class="empty-action">
      <slot />
    </div>
  </div>
</template>

<script setup>
defineProps({
  emoji: { type: String, default: '🍽️' },
  title: { type: String, default: '暂无数据' },
  description: { type: String, default: '' }
})
</script>

<style scoped>
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 48px 20px;
  text-align: center;
  background: var(--s-bg-card);
  border: 1px dashed var(--s-border);
  border-radius: var(--s-radius-lg);
}
.empty-emoji {
  width: 64px;
  height: 64px;
  border-radius: 50%;
  background: var(--s-bg-cream);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 30px;
}
.empty-title {
  margin-top: 14px;
  font-size: 15px;
  font-weight: 600;
  color: var(--s-text-primary);
}
.empty-desc {
  margin: 6px 0 0;
  font-size: 13px;
  color: var(--s-text-secondary);
}
.empty-action {
  margin-top: 16px;
}
</style>
