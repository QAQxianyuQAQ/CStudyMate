<script setup lang="ts">
import { ChatDotRound, Document, Files, Warning } from '@element-plus/icons-vue';
import CodeBlock from '@/components/common/CodeBlock.vue';
import TopicTag from '@/components/common/TopicTag.vue';
import type { AnswerStructure } from '@/types/api';

defineProps<{
  answer: AnswerStructure;
  sources?: string[];
  fallback?: boolean;
}>();
</script>

<template>
  <div class="answer-sections">
    <div v-if="fallback" class="fallback-alert">
      AI 服务暂时不可用，已展示基础讲解。
    </div>

    <section class="answer-block definition">
      <div class="answer-title">
        <el-icon><Document /></el-icon>
        <strong>定义</strong>
      </div>
      <p>{{ answer.definition }}</p>
    </section>

    <section class="answer-block principle">
      <div class="answer-title">
        <el-icon><ChatDotRound /></el-icon>
        <strong>原理</strong>
      </div>
      <p>{{ answer.principle }}</p>
    </section>

    <section class="answer-block example">
      <div class="answer-title">
        <el-icon><Files /></el-icon>
        <strong>示例代码</strong>
      </div>
      <CodeBlock :code="answer.example" />
    </section>

    <section class="answer-block pitfalls">
      <div class="answer-title">
        <el-icon><Warning /></el-icon>
        <strong>易错点</strong>
      </div>
      <ul>
        <li v-for="item in answer.pitfalls" :key="item">{{ item }}</li>
      </ul>
    </section>

    <div v-if="sources?.length" class="source-list">
      <span>来源</span>
      <TopicTag v-for="source in sources" :key="source" type="source" :text="source" />
    </div>
  </div>
</template>

<style scoped>
.answer-sections {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.fallback-alert {
  border-radius: 8px;
  background: #fff7ed;
  color: var(--color-warning);
  padding: 10px 12px;
  font-size: 13px;
}

.answer-block {
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: #fbfdff;
  padding: 14px;
}

.answer-title {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
  font-size: 15px;
}

.definition .answer-title {
  color: var(--color-primary);
}

.principle .answer-title {
  color: var(--color-cyan);
}

.example .answer-title {
  color: var(--color-violet);
}

.pitfalls .answer-title {
  color: var(--color-warning);
}

.answer-block p {
  margin: 0;
  color: var(--color-text-secondary);
}

.answer-block ul {
  margin: 0;
  padding-left: 20px;
  color: var(--color-text-secondary);
}

.answer-block li + li {
  margin-top: 6px;
}

.source-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
}

.source-list > span {
  color: var(--color-text-muted);
  font-size: 12px;
}
</style>
