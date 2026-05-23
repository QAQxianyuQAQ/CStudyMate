<script setup lang="ts">
import { Calendar, ChatLineRound, Clock, EditPen } from '@element-plus/icons-vue';
import type { Component } from 'vue';
import type { HistoryType, UnifiedHistoryItem } from '@/types/api';

const props = defineProps<{
  items: UnifiedHistoryItem[];
  selectedId?: string;
}>();

const emit = defineEmits<{
  select: [item: UnifiedHistoryItem];
}>();

function iconOf(type: HistoryType): Component {
  if (type === 'CHAT') {
    return ChatLineRound;
  }
  if (type === 'PRACTICE') {
    return EditPen;
  }
  return Calendar;
}

function labelOf(type: HistoryType) {
  return type === 'CHAT' ? '问答' : type === 'PRACTICE' ? '练习' : '计划';
}

function isSelected(item: UnifiedHistoryItem) {
  return Boolean(props.selectedId && (item.historyId === props.selectedId || item.relatedId === props.selectedId));
}
</script>

<template>
  <div class="history-timeline">
    <article
      v-for="item in items"
      :key="item.historyId"
      class="history-item"
      :class="[item.type.toLowerCase(), { selected: isSelected(item) }]"
      role="button"
      tabindex="0"
      @click="emit('select', item)"
      @keydown.enter="emit('select', item)"
      @keydown.space.prevent="emit('select', item)"
    >
      <div class="history-icon">
        <el-icon><component :is="iconOf(item.type)" /></el-icon>
      </div>
      <div class="history-body">
        <div class="history-head">
          <div>
            <span>{{ labelOf(item.type) }}</span>
            <strong>{{ item.title }}</strong>
          </div>
          <time>
            <el-icon><Clock /></el-icon>
            {{ item.createdAt.replace('T', ' ').slice(0, 16) }}
          </time>
        </div>
        <p>{{ item.summary }}</p>
        <button class="history-link" type="button">查看详情</button>
      </div>
    </article>
  </div>
</template>

<style scoped>
.history-timeline {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.history-item {
  display: grid;
  grid-template-columns: 40px minmax(0, 1fr);
  gap: 12px;
  cursor: pointer;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: #fbfdff;
  padding: 14px;
  transition:
    border-color 120ms ease,
    box-shadow 120ms ease,
    transform 120ms ease;
}

.history-item:hover,
.history-item:focus-visible {
  border-color: var(--color-primary);
  box-shadow: 0 10px 24px rgb(37 99 235 / 10%);
  outline: none;
}

.history-item.selected {
  border-color: var(--color-primary);
  background: #f8fbff;
  box-shadow: inset 3px 0 0 var(--color-primary);
}

.history-icon {
  display: grid;
  width: 40px;
  height: 40px;
  place-items: center;
  border-radius: 8px;
  font-size: 20px;
}

.chat .history-icon {
  background: #eaf1ff;
  color: var(--color-primary);
}

.practice .history-icon {
  background: #f3e8ff;
  color: var(--color-violet);
}

.plan .history-icon {
  background: #eaf8f0;
  color: var(--color-success);
}

.history-head {
  display: flex;
  justify-content: space-between;
  gap: 12px;
}

.history-head span {
  display: block;
  color: var(--color-text-muted);
  font-size: 12px;
}

.history-head strong {
  display: block;
  color: var(--color-text-primary);
  font-size: 15px;
}

.history-head time {
  display: inline-flex;
  flex: 0 0 auto;
  align-items: center;
  gap: 4px;
  color: var(--color-text-muted);
  font-size: 12px;
}

.history-body p {
  margin: 8px 0 0;
  color: var(--color-text-secondary);
}

.history-link {
  cursor: pointer;
  border: 0;
  background: transparent;
  padding: 8px 0 0;
  color: var(--color-primary);
  font-size: 12px;
  font-weight: 700;
}

@media (max-width: 640px) {
  .history-head {
    flex-direction: column;
  }
}
</style>
