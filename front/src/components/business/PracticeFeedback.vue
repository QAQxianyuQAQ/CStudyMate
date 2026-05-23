<script setup lang="ts">
import { CircleCheck, CircleClose, WarningFilled } from '@element-plus/icons-vue';
import TopicTag from '@/components/common/TopicTag.vue';
import type { PracticeSubmitResponse } from '@/types/api';

const props = defineProps<{
  feedback: PracticeSubmitResponse;
}>();

function feedbackClass() {
  if (props.feedback.isCorrect) {
    return 'correct';
  }
  if (props.feedback.score >= 60) {
    return 'partial';
  }
  return 'wrong';
}
</script>

<template>
  <section class="practice-feedback" :class="feedbackClass()">
    <div class="feedback-header">
      <div class="feedback-status">
        <el-icon v-if="feedback.isCorrect"><CircleCheck /></el-icon>
        <el-icon v-else-if="feedback.score >= 60"><WarningFilled /></el-icon>
        <el-icon v-else><CircleClose /></el-icon>
        <strong>{{ feedback.isCorrect ? '判断正确' : feedback.score >= 60 ? '部分正确' : '需要重练' }}</strong>
      </div>
      <div class="feedback-score">{{ feedback.score }}<small>分</small></div>
    </div>

    <dl class="feedback-detail">
      <div>
        <dt>判题原因</dt>
        <dd>{{ feedback.reason }}</dd>
      </div>
      <div>
        <dt>改进建议</dt>
        <dd>{{ feedback.improvement }}</dd>
      </div>
      <div>
        <dt>参考答案</dt>
        <dd>{{ feedback.standardAnswer }}</dd>
      </div>
    </dl>

    <div v-if="feedback.weakPoints.length" class="weak-list">
      <span>薄弱点</span>
      <TopicTag v-for="item in feedback.weakPoints" :key="item" :text="item" />
    </div>
  </section>
</template>

<style scoped>
.practice-feedback {
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: #fbfdff;
  padding: 16px;
}

.practice-feedback.correct {
  border-color: rgba(22, 163, 74, 0.24);
  background: #f3fbf6;
}

.practice-feedback.partial {
  border-color: rgba(217, 119, 6, 0.26);
  background: #fffaf2;
}

.practice-feedback.wrong {
  border-color: rgba(220, 38, 38, 0.24);
  background: #fff7f7;
}

.feedback-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.feedback-status {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
}

.correct .feedback-status {
  color: var(--color-success);
}

.partial .feedback-status {
  color: var(--color-warning);
}

.wrong .feedback-status {
  color: var(--color-danger);
}

.feedback-score {
  color: var(--color-text-primary);
  font-size: 28px;
  line-height: 36px;
  font-weight: 700;
}

.feedback-score small {
  margin-left: 2px;
  color: var(--color-text-muted);
  font-size: 13px;
}

.feedback-detail {
  display: grid;
  gap: 12px;
  margin: 14px 0 0;
}

.feedback-detail div {
  border-top: 1px solid rgba(203, 213, 225, 0.6);
  padding-top: 12px;
}

.feedback-detail dt {
  color: var(--color-text-muted);
  font-size: 12px;
  font-weight: 700;
}

.feedback-detail dd {
  margin: 4px 0 0;
  color: var(--color-text-secondary);
}

.weak-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
  margin-top: 14px;
}

.weak-list span {
  color: var(--color-text-muted);
  font-size: 12px;
}
</style>
