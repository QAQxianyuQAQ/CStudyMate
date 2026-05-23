<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { Calendar, MagicStick, Refresh } from '@element-plus/icons-vue';
import { ElMessage } from 'element-plus';
import PlanTimeline from '@/components/business/PlanTimeline.vue';
import BaseCard from '@/components/common/BaseCard.vue';
import EmptyState from '@/components/common/EmptyState.vue';
import LoadingState from '@/components/common/LoadingState.vue';
import PageHeader from '@/components/common/PageHeader.vue';
import TopicTag from '@/components/common/TopicTag.vue';
import { generatePlan, getCurrentPlan, listPlanHistory } from '@/api/plan';
import { getRequestErrorMessage } from '@/api/request';
import type { PlanHistoryItem, PlanMode, PlanResponse } from '@/types/api';

const router = useRouter();
const loading = ref(true);
const generating = ref(false);
const drawerOpen = ref(false);
const plan = ref<PlanResponse | null>(null);
const histories = ref<PlanHistoryItem[]>([]);
const errorMessage = ref('');

const form = reactive({
  days: 5,
  focusTopics: [],
  mode: 'AI' as PlanMode
});

const dayOptions = [3, 4, 5, 6, 7].map((value) => ({ label: `${value} 天`, value }));

async function loadPlan() {
  loading.value = true;
  errorMessage.value = '';
  try {
    const [current, history] = await Promise.all([getCurrentPlan(), listPlanHistory()]);
    plan.value = current;
    histories.value = history.items;
  } catch (error) {
    plan.value = null;
    histories.value = [];
    errorMessage.value = getRequestErrorMessage(error, '学习计划加载失败');
  } finally {
    loading.value = false;
  }
}

async function createPlan() {
  generating.value = true;
  try {
    plan.value = await generatePlan(form);
    ElMessage.success('学习计划已生成并保存版本');
    const history = await listPlanHistory();
    histories.value = history.items;
  } catch (error) {
    ElMessage.error(getRequestErrorMessage(error, '学习计划生成失败'));
  } finally {
    generating.value = false;
  }
}

function openPlanHistory(item: PlanHistoryItem) {
  drawerOpen.value = false;
  router.push({ path: '/history', query: { type: 'PLAN', relatedId: String(item.planId) } });
}

onMounted(loadPlan);
</script>

<template>
  <div class="app-page">
    <PageHeader title="学习计划" description="基于历史数据生成 3 到 7 天学习计划。">
      <template #actions>
        <el-button :icon="Refresh" @click="loadPlan">刷新</el-button>
        <el-button type="primary" :icon="MagicStick" :loading="generating" @click="createPlan">生成新计划</el-button>
      </template>
    </PageHeader>

    <LoadingState v-if="loading" title="正在读取学习计划" />
    <el-alert v-else-if="errorMessage" type="error" show-icon :closable="false" :title="errorMessage" />

    <template v-else>
      <el-alert
        v-if="generating"
        type="info"
        show-icon
        :closable="false"
        title="学习计划正在生成，请耐心等待。本次请求超时时间已放宽到 60 秒，系统会结合你的历史提问、答疑解析和练习诊断生成更贴合的安排。"
      />
      <EmptyState
        v-if="!plan"
        title="暂无学习计划"
        description="生成计划后，系统会根据你的提问历史、答疑解析和练习诊断安排后续任务。"
      >
        <el-button type="primary" :icon="MagicStick" :loading="generating" @click="createPlan">生成学习计划</el-button>
      </EmptyState>

      <div class="plan-layout" :class="{ 'plan-layout--empty': !plan }">
        <BaseCard title="计划概览" subtitle="当前版本与重点知识点" accent="success">
          <div v-if="plan" class="plan-summary">
            <div>
              <span>当前版本</span>
              <strong>v{{ plan.version }}</strong>
            </div>
            <div>
              <span>计划天数</span>
              <strong>{{ plan.days }} 天</strong>
            </div>
            <div>
              <span>生成方式</span>
              <strong>{{ plan.generatedBy }}</strong>
            </div>
          </div>
          <p v-if="plan" class="plan-copy">{{ plan.summary }}</p>
          <div v-if="plan" class="tag-row">
            <TopicTag v-for="topic in plan.weakTopics" :key="topic" :text="topic" />
          </div>
          <EmptyState
            v-else
            title="等待生成"
            description="当前没有已保存版本，生成后这里会展示计划摘要。"
          />
          <el-button class="history-button" :disabled="histories.length === 0" @click="drawerOpen = true">查看版本历史</el-button>
        </BaseCard>

        <BaseCard title="计划生成配置" subtitle="控制天数、重点知识点和生成模式" accent="violet">
          <el-form label-position="top">
            <el-form-item label="计划天数">
              <el-segmented v-model="form.days" :options="dayOptions" />
            </el-form-item>
            <el-form-item label="重点知识点">
              <el-select v-model="form.focusTopics" multiple filterable>
                <el-option label="指针" value="指针" />
                <el-option label="数组" value="数组" />
                <el-option label="函数" value="函数" />
                <el-option label="结构体" value="结构体" />
                <el-option label="内存管理" value="内存管理" />
              </el-select>
            </el-form-item>
            <el-form-item label="生成模式">
              <el-radio-group v-model="form.mode">
                <el-radio-button label="AI">AI 生成</el-radio-button>
                <el-radio-button label="RULE">规则生成</el-radio-button>
              </el-radio-group>
            </el-form-item>
            <el-button class="generate-plan-btn app-primary-gradient" type="primary" :icon="Calendar" :loading="generating" @click="createPlan">
              按配置生成
            </el-button>
          </el-form>
        </BaseCard>
      </div>

      <BaseCard v-if="plan" title="计划时间线" subtitle="每天都有明确任务、知识点和预计时长" accent="success">
        <PlanTimeline :plans="plan.dailyPlans" />
      </BaseCard>

      <el-drawer v-model="drawerOpen" title="计划版本历史" size="520px">
        <div class="history-list">
          <article v-for="item in histories" :key="item.planId" class="history-card" @click="openPlanHistory(item)">
            <div>
              <strong>版本 v{{ item.version }} · {{ item.days }} 天</strong>
              <span>{{ item.createdAt.replace('T', ' ').slice(0, 16) }}</span>
            </div>
            <p>{{ item.summary }}</p>
            <div class="tag-row">
              <TopicTag v-for="topic in item.weakTopics" :key="topic" :text="topic" />
            </div>
          </article>
        </div>
      </el-drawer>
    </template>
  </div>
</template>

<style scoped>
.plan-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 420px;
  gap: var(--space-5);
}

.plan-layout--empty {
  margin-top: var(--space-5);
}

.plan-summary {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
}

.plan-summary div {
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: #fbfdff;
  padding: 12px;
}

.plan-summary span {
  display: block;
  color: var(--color-text-muted);
  font-size: 12px;
}

.plan-summary strong {
  display: block;
  margin-top: 6px;
  font-size: 18px;
}

.plan-copy {
  margin: 16px 0;
  color: var(--color-text-secondary);
}

.tag-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.history-button,
.generate-plan-btn {
  width: 100%;
  margin-top: 16px;
}

.history-list {
  display: grid;
  gap: 12px;
}

.history-card {
  cursor: pointer;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: #fbfdff;
  padding: 14px;
  transition:
    border-color 120ms ease,
    box-shadow 120ms ease;
}

.history-card:hover {
  border-color: var(--color-primary);
  box-shadow: 0 10px 24px rgb(37 99 235 / 10%);
}

.history-card strong,
.history-card span {
  display: block;
}

.history-card span {
  color: var(--color-text-muted);
  font-size: 12px;
}

.history-card p {
  color: var(--color-text-secondary);
}

@media (max-width: 1100px) {
  .plan-layout {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 640px) {
  .plan-summary {
    grid-template-columns: 1fr;
  }
}
</style>
