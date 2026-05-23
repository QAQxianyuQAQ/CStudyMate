<script setup lang="ts">
withDefaults(
  defineProps<{
    title?: string;
    subtitle?: string;
    accent?: 'primary' | 'cyan' | 'violet' | 'success' | 'warning' | 'danger';
    minHeight?: string;
  }>(),
  {
    accent: 'primary',
    minHeight: 'auto'
  }
);
</script>

<template>
  <section class="base-card app-card" :class="`accent-${accent}`" :style="{ minHeight }">
    <div v-if="title || subtitle || $slots.actions" class="card-header">
      <div>
        <h3 v-if="title">{{ title }}</h3>
        <p v-if="subtitle">{{ subtitle }}</p>
      </div>
      <div v-if="$slots.actions" class="card-actions">
        <slot name="actions" />
      </div>
    </div>
    <slot />
  </section>
</template>

<style scoped>
.base-card {
  position: relative;
  overflow: hidden;
  padding: 20px;
}

.base-card::before {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 3px;
  content: "";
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

.card-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;
}

.card-header h3 {
  margin: 0;
  color: var(--color-text-primary);
  font-size: 16px;
  line-height: 24px;
  font-weight: 600;
}

.card-header p {
  margin: 2px 0 0;
  color: var(--color-text-muted);
  font-size: 12px;
}

.card-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: flex-end;
}

@media (max-width: 767px) {
  .base-card {
    padding: 16px;
  }
}
</style>
