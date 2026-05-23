<script setup lang="ts">
import { CircleCheck, Clock, EditPen } from '@element-plus/icons-vue';
import EmptyState from '@/components/common/EmptyState.vue';
import TopicTag from '@/components/common/TopicTag.vue';
import type { DailyPlan } from '@/types/api';

defineProps<{
  plans: DailyPlan[];
}>();

const taskTypeLabel: Record<string, string> = {
  CHAT_REVIEW: '问答复盘',
  PRACTICE: '专项练习',
  SUMMARY: '错因总结'
};
</script>

<template>
  <EmptyState
    v-if="plans.length === 0"
    title="暂无时间线"
    description="生成学习计划后，每天的复盘、练习和总结任务会显示在这里。"
  />
  <div v-else class="plan-timeline">
    <section v-for="day in plans" :key="day.dayIndex" class="plan-day">
      <div class="day-index">{{ day.dayIndex }}</div>
      <div class="day-content">
        <div class="day-head">
          <div>
            <strong>{{ day.title }}</strong>
            <span>{{ day.date }}</span>
          </div>
        </div>
        <div class="task-list">
          <article v-for="task in day.tasks" :key="task.taskId" class="task-item">
            <el-icon class="task-icon">
              <CircleCheck v-if="task.completed" />
              <EditPen v-else-if="task.type === 'PRACTICE'" />
              <Clock v-else />
            </el-icon>
            <div>
              <strong>{{ task.title }}</strong>
              <p>
                <TopicTag :text="taskTypeLabel[task.type] || task.type" type="status" />
                <TopicTag :text="task.topic" />
                <TopicTag :text="task.difficulty" :difficulty="task.difficulty" />
                <span v-if="task.targetCount">目标 {{ task.targetCount }}</span>
                <span>{{ task.estimatedMinutes }} 分钟</span>
              </p>
            </div>
          </article>
        </div>
      </div>
    </section>
  </div>
</template>

<style scoped>
.plan-timeline {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.plan-day {
  display: grid;
  grid-template-columns: 34px minmax(0, 1fr);
  gap: 14px;
}

.day-index {
  display: grid;
  width: 34px;
  height: 34px;
  place-items: center;
  border-radius: 50%;
  background: var(--gradient-plan);
  color: #fff;
  font-weight: 700;
}

.day-content {
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: #fbfdff;
  padding: 14px;
}

.day-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.day-head strong {
  display: block;
  font-size: 16px;
}

.day-head span {
  color: var(--color-text-muted);
  font-size: 12px;
}

.task-list {
  display: grid;
  gap: 10px;
  margin-top: 12px;
}

.task-item {
  display: flex;
  gap: 10px;
  border-top: 1px solid rgba(203, 213, 225, 0.6);
  padding-top: 10px;
}

.task-icon {
  margin-top: 2px;
  color: var(--color-success);
  font-size: 18px;
}

.task-item strong {
  color: var(--color-text-primary);
}

.task-item p {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
  margin: 6px 0 0;
  color: var(--color-text-muted);
  font-size: 12px;
}
</style>
