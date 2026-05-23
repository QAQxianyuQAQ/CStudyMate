<script setup lang="ts">
import type { Component } from 'vue';

withDefaults(
  defineProps<{
    label: string;
    value: string | number;
    unit?: string;
    note?: string;
    icon?: Component;
    accent?: 'primary' | 'cyan' | 'violet' | 'success' | 'warning' | 'danger';
  }>(),
  {
    accent: 'primary',
    unit: '',
    note: ''
  }
);
</script>

<template>
  <section class="stat-card app-card" :class="`accent-${accent}`">
    <div class="stat-main">
      <span class="stat-label">{{ label }}</span>
      <div class="stat-value">
        {{ value }}<small v-if="unit">{{ unit }}</small>
      </div>
      <span v-if="note" class="stat-note">{{ note }}</span>
    </div>
    <div v-if="icon" class="stat-icon">
      <el-icon><component :is="icon" /></el-icon>
    </div>
  </section>
</template>

<style scoped>
.stat-card {
  position: relative;
  display: flex;
  min-height: 118px;
  justify-content: space-between;
  overflow: hidden;
  padding: 18px;
}

.stat-card::before {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 3px;
  content: "";
}

.accent-primary::before,
.accent-primary .stat-icon {
  background: #eaf1ff;
  color: var(--color-primary);
}

.accent-cyan::before,
.accent-cyan .stat-icon {
  background: #ecfeff;
  color: var(--color-cyan);
}

.accent-violet::before,
.accent-violet .stat-icon {
  background: #f3e8ff;
  color: var(--color-violet);
}

.accent-success::before,
.accent-success .stat-icon {
  background: #eaf8f0;
  color: var(--color-success);
}

.accent-warning::before,
.accent-warning .stat-icon {
  background: #fff7ed;
  color: var(--color-warning);
}

.accent-danger::before,
.accent-danger .stat-icon {
  background: #fef2f2;
  color: var(--color-danger);
}

.accent-primary::before {
  background: var(--color-primary);
}

.accent-cyan::before {
  background: var(--color-cyan);
}

.accent-violet::before {
  background: var(--color-violet);
}

.accent-success::before {
  background: var(--color-success);
}

.accent-warning::before {
  background: var(--color-warning);
}

.accent-danger::before {
  background: var(--color-danger);
}

.stat-main {
  min-width: 0;
}

.stat-label {
  color: var(--color-text-secondary);
  font-size: 13px;
}

.stat-value {
  margin-top: 8px;
  color: var(--color-text-primary);
  font-size: 28px;
  line-height: 36px;
  font-weight: 700;
}

.stat-value small {
  margin-left: 4px;
  color: var(--color-text-muted);
  font-size: 13px;
}

.stat-note {
  display: block;
  margin-top: 8px;
  color: var(--color-text-muted);
  font-size: 12px;
}

.stat-icon {
  display: grid;
  width: 42px;
  height: 42px;
  flex: 0 0 42px;
  place-items: center;
  border-radius: 8px;
  font-size: 20px;
}
</style>
