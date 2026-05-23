<script setup lang="ts">
import EmptyState from '@/components/common/EmptyState.vue';
import type { ProficiencyRecord } from '@/types/api';

defineProps<{
  records: ProficiencyRecord[];
}>();

function colorOf(score: number) {
  if (score < 50) {
    return 'var(--color-danger)';
  }
  if (score < 70) {
    return 'var(--color-warning)';
  }
  if (score < 85) {
    return 'var(--color-primary)';
  }
  return 'var(--color-success)';
}
</script>

<template>
  <EmptyState
    v-if="records.length === 0"
    title="暂无掌握度数据"
    description="完成练习并提交答案后，系统会生成知识点掌握度。"
  />
  <div v-else class="proficiency-list">
    <div v-for="item in records" :key="item.topic" class="proficiency-row">
      <div class="row-head">
        <strong>{{ item.topic }}</strong>
        <span>{{ item.score }} 分 · 正确率 {{ Math.round(item.correctRate * 100) }}%</span>
      </div>
      <div class="score-bar">
        <span :style="{ width: `${item.score}%`, background: colorOf(item.score) }" />
      </div>
    </div>
  </div>
</template>

<style scoped>
.proficiency-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.row-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 8px;
}

.row-head strong {
  color: var(--color-text-primary);
}

.row-head span {
  color: var(--color-text-muted);
  font-size: 12px;
}

.score-bar {
  overflow: hidden;
  height: 10px;
  border-radius: 999px;
  background: #edf2f7;
}

.score-bar span {
  display: block;
  height: 100%;
  border-radius: inherit;
}
</style>
