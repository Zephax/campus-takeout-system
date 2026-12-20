<template>
  <div class="cat-nav" role="tablist" aria-label="美食分类">
    <button
      v-for="item in options"
      :key="item.id"
      type="button"
      class="cat-item"
      :class="{ active: String(activeId) === String(item.id) }"
      role="tab"
      :aria-selected="String(activeId) === String(item.id)"
      @click="$emit('select', item.id)"
    >
      <span class="cat-emoji">{{ item.icon }}</span>
      <span class="cat-name">{{ item.name }}</span>
    </button>
  </div>
</template>

<script setup>
defineProps({
  options: { type: Array, default: () => [] },
  activeId: { type: [String, Number], default: 'all' }
})
defineEmits(['select'])
</script>

<style scoped>
.cat-nav {
  display: flex;
  gap: 10px;
  overflow-x: auto;
  padding: 4px 2px 6px;
  scrollbar-width: none;
}
.cat-nav::-webkit-scrollbar {
  display: none;
}
.cat-item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  flex-shrink: 0;
  height: 40px;
  padding: 0 16px;
  border-radius: 999px;
  border: 1px solid var(--s-border);
  background: var(--s-bg-card);
  color: var(--s-text-primary);
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s ease;
}
.cat-item:hover {
  border-color: #ffd58a;
  color: var(--s-brown);
  background: var(--s-bg-cream);
}
.cat-item.active {
  border-color: transparent;
  background: linear-gradient(135deg, #ffb52e, #ff8a24);
  color: #5a2d12;
  font-weight: 700;
  box-shadow: 0 6px 16px rgba(255, 138, 36, 0.26);
}
.cat-emoji {
  font-size: 16px;
  line-height: 1;
}
</style>
