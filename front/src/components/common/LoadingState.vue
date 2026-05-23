<script setup lang="ts">
withDefaults(
  defineProps<{
    title?: string;
    steps?: string[];
  }>(),
  {
    title: '正在加载数据',
    steps: () => []
  }
);
</script>

<template>
  <div class="loading-state">
    <el-icon class="loading-icon"><Loading /></el-icon>
    <strong>{{ title }}</strong>
    <div v-if="steps.length" class="loading-steps">
      <span v-for="step in steps" :key="step">{{ step }}</span>
    </div>
  </div>
</template>

<style scoped>
.loading-state {
  display: flex;
  min-height: 180px;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  color: var(--color-text-secondary);
}

.loading-icon {
  color: var(--color-primary);
  font-size: 26px;
  animation: rotate 1s linear infinite;
}

.loading-state strong {
  color: var(--color-text-primary);
}

.loading-steps {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: center;
}

.loading-steps span {
  border-radius: 999px;
  background: #eaf1ff;
  color: var(--color-primary);
  padding: 3px 10px;
  font-size: 12px;
}

@keyframes rotate {
  to {
    transform: rotate(360deg);
  }
}
</style>
