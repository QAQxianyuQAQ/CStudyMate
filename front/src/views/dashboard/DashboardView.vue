<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { ChatLineRound, CircleCheck, DataAnalysis, EditPen, TrendCharts } from '@element-plus/icons-vue';
import { ElMessage } from 'element-plus';
import BaseCard from '@/components/common/BaseCard.vue';
import EChartPanel from '@/components/common/EChartPanel.vue';
import EmptyState from '@/components/common/EmptyState.vue';
import LoadingState from '@/components/common/LoadingState.vue';
import PageHeader from '@/components/common/PageHeader.vue';
import StatCard from '@/components/common/StatCard.vue';
import TopicTag from '@/components/common/TopicTag.vue';
import { completeDashboardTask, getDashboardOverview } from '@/api/dashboard';
import { getRequestErrorMessage } from '@/api/request';
import type { DashboardOverview, RecentActivity, TodayTask } from '@/types/api';

const router = useRouter();
const loading = ref(true);
const completingTaskId = ref('');
const overview = ref<DashboardOverview | null>(null);
const errorMessage = ref('');

const trendOption = computed(() => {
  const trend = overview.value?.trend || [];
  return {
    color: ['#2563EB', '#16A34A'],
    tooltip: { trigger: 'axis' },
    legend: { top: 0, right: 0, data: ['练习题量', '正确率'] },
    grid: { top: 46, left: 36, right: 24, bottom: 30 },
    xAxis: { type: 'category', data: trend.map((item) => item.date), axisTick: { show: false } },
    yAxis: [
      { type: 'value', name: '题量', splitLine: { lineStyle: { type: 'dashed', color: '#E5EAF3' } } },
      { type: 'value', name: '正确率', min: 0, max: 1, axisLabel: { formatter: '{value}' } }
    ],
    series: [
      { name: '练习题量', type: 'bar', barWidth: 18, data: trend.map((item) => item.questionCount), itemStyle: { borderRadius: [4, 4, 0, 0] } },
      { name: '正确率', type: 'line', yAxisIndex: 1, smooth: true, data: trend.map((item) => item.correctRate) }
    ]
  };
});

async function loadDashboard() {
  loading.value = true;
  errorMessage.value = '';
  try {
    overview.value = await getDashboardOverview();
  } catch (error) {
    overview.value = null;
    errorMessage.value = getRequestErrorMessage(error, '学习总览加载失败');
  } finally {
    loading.value = false;
  }
}

onMounted(loadDashboard);

function openRecentActivity(item: RecentActivity) {
  router.push({ path: '/history', query: { type: item.type, relatedId: item.relatedId } });
}

function openPracticeByTopic(topic: string) {
  router.push({ path: '/practice', query: { topic } });
}

function taskStatusLabel(status: TodayTask['status']) {
  if (status === 'DONE') {
    return '已完成';
  }
  if (status === 'IN_PROGRESS') {
    return '进行中';
  }
  return '待开始';
}

function progressPercent(task: TodayTask) {
  if (task.targetCount <= 0) {
    return 0;
  }
  return Math.min(Math.round((task.completedCount / task.targetCount) * 100), 100);
}

function canCompleteTask(task: TodayTask) {
  return task.completable && task.taskType === 'CHAT_REVIEW' && task.status !== 'DONE';
}

async function completeReviewTask(task: TodayTask) {
  completingTaskId.value = task.taskId;
  try {
    await completeDashboardTask(task.taskId);
    ElMessage.success('复盘任务已完成');
    await loadDashboard();
  } catch (error) {
    ElMessage.error(getRequestErrorMessage(error, '复盘任务完成失败'));
  } finally {
    completingTaskId.value = '';
  }
}
</script>

<template>
  <div class="app-page">
    <PageHeader title="Dashboard 学习总览" description="查看学习统计、最近动态、薄弱点和今日任务。">
      <template #actions>
        <el-button type="primary" @click="$router.push('/chat')">开始提问</el-button>
        <el-button @click="$router.push('/practice')">生成练习</el-button>
      </template>
    </PageHeader>

    <LoadingState v-if="loading" title="正在加载学习总览" />
    <el-alert v-else-if="errorMessage" type="error" show-icon :closable="false" :title="errorMessage" />
    <template v-else-if="overview">
      <div class="app-grid app-grid--stats">
        <StatCard label="累计提问" :value="overview.stats.totalQuestions" note="结构化问答记录" :icon="ChatLineRound" />
        <StatCard label="累计练习" :value="overview.stats.totalPractices" note="含概念题与代码阅读题" accent="violet" :icon="EditPen" />
        <StatCard label="正确率" :value="Math.round(overview.stats.correctRate * 100)" unit="%" note="最近练习综合表现" accent="success" :icon="TrendCharts" />
        <StatCard label="综合评分" :value="overview.stats.comprehensiveScore" note="质量与投入综合计算" accent="cyan" :icon="DataAnalysis" />
      </div>

      <div class="app-grid app-grid--two">
        <BaseCard title="最近 7 天趋势" subtitle="练习题量与正确率变化" min-height="360px">
          <EChartPanel :option="trendOption" height="300px" />
        </BaseCard>

        <BaseCard title="今日任务" subtitle="来自当前学习计划" accent="success" min-height="360px">
          <div v-if="overview.todayTasks.length" class="task-list">
            <article v-for="task in overview.todayTasks" :key="task.taskId" class="task-card">
              <div class="task-head">
                <strong>{{ task.title }}</strong>
                <div class="task-actions">
                  <div class="task-tags">
                    <TopicTag :text="taskStatusLabel(task.status)" type="status" />
                    <TopicTag :text="task.difficulty" :difficulty="task.difficulty" />
                  </div>
                  <el-button
                    v-if="canCompleteTask(task)"
                    size="small"
                    type="success"
                    plain
                    :icon="CircleCheck"
                    :loading="completingTaskId === task.taskId"
                    @click="completeReviewTask(task)"
                  >
                    完成
                  </el-button>
                </div>
              </div>
              <p>{{ task.topic }} · {{ task.completedCount }} / {{ task.targetCount }} 已完成</p>
              <el-progress :percentage="progressPercent(task)" />
            </article>
          </div>
          <EmptyState v-else title="暂无今日任务" description="生成学习计划后，系统会把当天任务同步到这里。" />
        </BaseCard>
      </div>

      <div class="app-grid app-grid--two">
        <BaseCard title="薄弱知识点" subtitle="按低正确率和高错误频次排序" accent="danger">
          <div v-if="overview.weakPoints.length" class="weak-list">
            <article v-for="weak in overview.weakPoints" :key="weak.topic" class="weak-item">
              <div>
                <strong>{{ weak.topic }}</strong>
                <span>错题 {{ weak.wrongCount }} 道 · 正确率 {{ Math.round(weak.correctRate * 100) }}%</span>
              </div>
              <el-button size="small" @click="openPracticeByTopic(weak.topic)">专项练习</el-button>
            </article>
          </div>
          <EmptyState v-else title="暂无薄弱点" description="完成练习提交后，系统会根据正确率识别薄弱知识点。" />
        </BaseCard>

        <BaseCard title="最近动态" subtitle="问答、练习和计划统一记录" accent="cyan">
          <div v-if="overview.recentActivities.length" class="activity-list">
            <article v-for="item in overview.recentActivities" :key="`${item.type}-${item.relatedId}`" class="activity-item" @click="openRecentActivity(item)">
              <TopicTag :text="item.type" type="status" />
              <div>
                <strong>{{ item.title }}</strong>
                <span>{{ item.summary }}</span>
                <time>{{ item.createdAt.replace('T', ' ').slice(0, 16) }}</time>
              </div>
            </article>
          </div>
          <EmptyState v-else title="暂无最近动态" description="问答、练习和计划生成后会进入统一历史。" />
        </BaseCard>
      </div>
    </template>

    <EmptyState v-else title="暂无总览数据" description="完成一次问答或练习后，这里会生成学习总览。" />
  </div>
</template>

<style scoped>
.task-list,
.weak-list,
.activity-list {
  display: grid;
  gap: 12px;
}

.task-card,
.weak-item,
.activity-item {
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: #fbfdff;
  padding: 14px;
}

.activity-item {
  cursor: pointer;
  transition:
    border-color 120ms ease,
    box-shadow 120ms ease;
}

.activity-item:hover {
  border-color: var(--color-primary);
  box-shadow: 0 10px 24px rgb(37 99 235 / 10%);
}

.task-head,
.weak-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.task-actions,
.task-tags {
  display: inline-flex;
  flex: 0 0 auto;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: flex-end;
}

.task-actions {
  align-items: center;
}

.task-card p,
.weak-item span,
.activity-item span,
.activity-item time {
  display: block;
  margin: 6px 0 0;
  color: var(--color-text-muted);
  font-size: 12px;
}

.activity-item {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr);
  gap: 10px;
}

.activity-item strong {
  display: block;
}

@media (max-width: 640px) {
  .task-head,
  .weak-item {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
