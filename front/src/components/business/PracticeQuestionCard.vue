<script setup lang="ts">
import CodeBlock from '@/components/common/CodeBlock.vue';
import TopicTag from '@/components/common/TopicTag.vue';
import type { PracticeQuestion } from '@/types/api';

defineProps<{
  question: PracticeQuestion;
  index: number;
  total: number;
}>();
</script>

<template>
  <section class="question-card">
    <div class="question-meta">
      <strong>第 {{ index + 1 }} / {{ total }} 题</strong>
      <div class="tag-row">
        <TopicTag :text="question.topic" />
        <TopicTag :text="question.difficulty" :difficulty="question.difficulty" />
        <TopicTag :text="question.questionType" type="status" />
      </div>
    </div>

    <p class="question-stem">{{ question.stem }}</p>
    <CodeBlock v-if="question.codeSnippet" :code="question.codeSnippet" />
  </section>
</template>

<style scoped>
.question-card {
  min-height: 220px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: #fbfdff;
  padding: 16px;
}

.question-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.question-meta strong {
  font-size: 16px;
}

.tag-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: flex-end;
}

.question-stem {
  margin: 18px 0;
  color: var(--color-text-primary);
  font-size: 16px;
  line-height: 26px;
}

@media (max-width: 767px) {
  .question-meta {
    align-items: flex-start;
    flex-direction: column;
  }

  .tag-row {
    justify-content: flex-start;
  }
}
</style>
