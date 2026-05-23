<script setup lang="ts">
defineProps<{
  title: string;
  description?: string;
}>();
</script>

<template>
  <section class="page-header">
    <div>
      <h2>{{ title }}</h2>
      <p v-if="description">{{ description }}</p>
    </div>
    <div v-if="$slots.actions" class="page-header-actions">
      <slot name="actions" />
    </div>
  </section>
</template>

<style scoped>
.page-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-4);
}

.page-header h2 {
  margin: 0;
  color: var(--color-text-primary);
  font-size: 24px;
  line-height: 32px;
  font-weight: 700;
}

.page-header p {
  margin: 4px 0 0;
  color: var(--color-text-secondary);
}

.page-header-actions {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
  justify-content: flex-end;
}

@media (max-width: 767px) {
  .page-header {
    flex-direction: column;
  }

  .page-header-actions {
    width: 100%;
    justify-content: flex-start;
  }
}
</style>
