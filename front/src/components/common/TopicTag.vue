<script setup lang="ts">
import type { Difficulty } from '@/types/api';

const props = defineProps<{
  text: string;
  type?: 'topic' | 'source' | 'status';
  difficulty?: Difficulty;
}>();

function className() {
  if (props.difficulty) {
    return `difficulty-${props.difficulty.toLowerCase()}`;
  }
  return `tag-${props.type || 'topic'}`;
}
</script>

<template>
  <span class="topic-tag" :class="className()">{{ text }}</span>
</template>

<style scoped>
.topic-tag {
  display: inline-flex;
  height: 24px;
  align-items: center;
  border-radius: 999px;
  padding: 0 10px;
  font-size: 12px;
  font-weight: 600;
  white-space: nowrap;
}

.tag-topic,
.tag-status {
  background: #eaf1ff;
  color: var(--color-primary-hover);
}

.tag-source {
  background: #ecfeff;
  color: var(--color-cyan);
}

.difficulty-basic {
  background: #eaf8f0;
  color: var(--color-success);
}

.difficulty-medium {
  background: #fff7ed;
  color: var(--color-warning);
}

.difficulty-hard {
  background: #fef2f2;
  color: var(--color-danger);
}
</style>
