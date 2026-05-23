<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { DataAnalysis, EditPen, PieChart, TrendCharts } from '@element-plus/icons-vue';
import ProficiencyChart from '@/components/business/ProficiencyChart.vue';
import BaseCard from '@/components/common/BaseCard.vue';
import EChartPanel from '@/components/common/EChartPanel.vue';
import EmptyState from '@/components/common/EmptyState.vue';
import LoadingState from '@/components/common/LoadingState.vue';
import PageHeader from '@/components/common/PageHeader.vue';
import StatCard from '@/components/common/StatCard.vue';
import TopicTag from '@/components/common/TopicTag.vue';
import { getProficiency, getProgress } from '@/api/diagnosis';
import { getRequestErrorMessage } from '@/api/request';
import type { ProficiencyResponse, ProgressResponse } from '@/types/api';

const loading = ref(true);
const proficiency = ref<ProficiencyResponse | null>(null);
const progress = ref<ProgressResponse | null>(null);
const errorMessage = ref('');

const trendOption = computed(() => {
  const trend = progress.value?.trend || [];
  return {
    color: ['#0891B2', '#16A34A'],
    tooltip: { trigger: 'axis' },
    legend: { top: 0, right: 0, data: ['学习时长', '正确率'] },
    grid: { top: 46, left: 40, right: 24, bottom: 30 },
    xAxis: { type: 'category', data: trend.map((item) => item.date), axisTick: { show: false } },
    yAxis: [
      { type: 'value', name: '分钟', splitLine: { lineStyle: { type: 'dashed', color: '#E5EAF3' } } },
      { type: 'value', name: '正确率', min: 0, max: 1 }
    ],
    series: [
      { name: '学习时长', type: 'bar', barWidth: 18, data: trend.map((item) => item.studyMinutes), itemStyle: { borderRadius: [4, 4, 0, 0] } },
      { name: '正确率', type: 'line', yAxisIndex: 1, smooth: true, data: trend.map((item) => item.correctRate) }
    ]
  };
});

onMounted(async () => {
  loading.value = true;
  errorMessage.value = '';
  try {
    const [proficiencyResponse, progressResponse] = await Promise.all([getProficiency(), getProgress()]);
    proficiency.value = proficiencyResponse;
    progress.value = progressResponse;
  } catch (error) {
    proficiency.value = null;
    progress.value = null;
    errorMessage.value = getRequestErrorMessage(error, '学情诊断加载失败');
  } finally {
    loading.value = false;
  }
});
</script>

<template>
  <div class="app-page">
    <PageHeader title="学情诊断" description="查看正确率、练习量、掌握度和薄弱知识点。">
      <template #actions>
        <el-button :icon="EditPen" @click="$router.push('/practice')">专项练习</el-button>
        <el-button type="primary" @click="$router.push('/plan')">生成学习计划</el-button>
      </template>
    </PageHeader>

    <LoadingState v-if="loading" title="正在分析练习记录" :steps="['统计正确率', '识别薄弱点', '生成建议']" />
    <el-alert v-else-if="errorMessage" type="error" show-icon :closable="false" :title="errorMessage" />

    <template v-else-if="proficiency && progress">
      <div class="app-grid app-grid--stats">
        <StatCard label="总体正确率" :value="Math.round(proficiency.overview.correctRate * 100)" unit="%" accent="success" :icon="TrendCharts" />
        <StatCard label="累计练习" :value="proficiency.overview.questionCount" note="已进入诊断样本" accent="primary" :icon="EditPen" />
        <StatCard label="正确题数" :value="proficiency.overview.correctCount" accent="cyan" :icon="PieChart" />
        <StatCard label="综合评分" :value="proficiency.overview.comprehensiveScore" note="正确率与练习投入综合" accent="violet" :icon="DataAnalysis" />
      </div>

      <div class="app-grid app-grid--two">
        <BaseCard title="知识点掌握度" subtitle="横向条形图优先呈现薄弱项" accent="cyan" min-height="360px">
          <ProficiencyChart :records="proficiency.records" />
        </BaseCard>

        <BaseCard title="薄弱点排行" subtitle="优先处理低正确率和高错题知识点" accent="danger" min-height="360px">
          <EmptyState
            v-if="progress.weakTopics.length === 0"
            title="暂无薄弱点"
            description="提交更多练习答案后，系统会按正确率和错题数识别薄弱知识点。"
          />
          <div v-else class="weak-list">
            <article v-for="item in progress.weakTopics" :key="item.topic" class="weak-card">
              <div>
                <strong>{{ item.topic }}</strong>
                <span>错题 {{ item.wrongCount }} 道 · 正确率 {{ Math.round(item.correctRate * 100) }}%</span>
              </div>
              <TopicTag :text="item.priority" type="status" />
            </article>
          </div>
        </BaseCard>
      </div>

      <div class="app-grid app-grid--two">
        <BaseCard title="最近趋势" subtitle="学习时长与正确率变化" min-height="360px">
          <EChartPanel :option="trendOption" height="300px" />
        </BaseCard>

        <BaseCard title="改进建议" subtitle="下一步学习动作" accent="warning">
          <EmptyState
            v-if="progress.suggestions.length === 0"
            title="暂无建议"
            description="完成练习后，系统会根据真实记录给出下一步学习动作。"
          />
          <div v-else class="suggestion-list">
            <article v-for="suggestion in progress.suggestions" :key="suggestion">
              {{ suggestion }}
            </article>
          </div>
        </BaseCard>
      </div>
    </template>
  </div>
</template>

<style scoped>
.weak-list,
.suggestion-list {
  display: grid;
  gap: 12px;
}

.weak-card,
.suggestion-list article {
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: #fbfdff;
  padding: 14px;
}

.weak-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.weak-card strong {
  display: block;
}

.weak-card span {
  display: block;
  margin-top: 4px;
  color: var(--color-text-muted);
  font-size: 12px;
}

.suggestion-list article {
  color: var(--color-text-secondary);
}
</style>
