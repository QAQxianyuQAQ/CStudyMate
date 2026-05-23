<script setup lang="ts">
import { Document } from '@element-plus/icons-vue';

defineProps<{
  title: string;
  description: string;
}>();
</script>

<template>
  <div class="empty-state">
    <div class="empty-icon">
      <el-icon><Document /></el-icon>
    </div>
    <strong>{{ title }}</strong>
    <p>{{ description }}</p>
    <slot />
  </div>
</template>

<style scoped>
.empty-state {
  display: flex;
  min-height: 220px;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  border: 1px dashed var(--color-border-strong);
  border-radius: 8px;
  background: #fbfdff;
  padding: 24px;
  text-align: center;
}

.empty-icon {
  display: grid;
  width: 48px;
  height: 48px;
  place-items: center;
  border-radius: 8px;
  background: #eaf1ff;
  color: var(--color-primary);
  font-size: 24px;
}

.empty-state strong {
  margin-top: 12px;
  font-size: 16px;
}

.empty-state p {
  max-width: 420px;
  margin: 6px 0 16px;
  color: var(--color-text-secondary);
}
</style>
