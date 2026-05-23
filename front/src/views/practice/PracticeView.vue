<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import { CircleCheck, EditPen, Refresh } from '@element-plus/icons-vue';
import PracticeFeedback from '@/components/business/PracticeFeedback.vue';
import PracticeQuestionCard from '@/components/business/PracticeQuestionCard.vue';
import BaseCard from '@/components/common/BaseCard.vue';
import EmptyState from '@/components/common/EmptyState.vue';
import LoadingState from '@/components/common/LoadingState.vue';
import PageHeader from '@/components/common/PageHeader.vue';
import TopicTag from '@/components/common/TopicTag.vue';
import { generatePractice, listPracticeHistory, submitPractice } from '@/api/practice';
import { getRequestErrorMessage } from '@/api/request';
import type {
  Difficulty,
  PracticeGenerateRequest,
  PracticeHistoryItem,
  PracticeQuestion,
  PracticeSubmitResponse
} from '@/types/api';

const route = useRoute();
const router = useRouter();
const loading = ref(false);
const submitting = ref(false);
const questions = ref<PracticeQuestion[]>([]);
const currentIndex = ref(0);
const answerText = ref('');
const feedback = ref<PracticeSubmitResponse | null>(null);
const historyLoading = ref(false);
const histories = ref<PracticeHistoryItem[]>([]);
const historyError = ref('');

const form = reactive<PracticeGenerateRequest>({
  topic: '指针',
  difficulty: 'MEDIUM',
  count: 3,
  questionTypes: ['CONCEPT', 'CODE_READING'],
  useAi: true
});

const difficultyOptions: Array<{ label: string; value: Difficulty }> = [
  { label: '基础', value: 'BASIC' },
  { label: '中等', value: 'MEDIUM' },
  { label: '困难', value: 'HARD' }
];

const currentQuestion = computed(() => questions.value[currentIndex.value]);

async function generate() {
  loading.value = true;
  feedback.value = null;
  answerText.value = '';
  try {
    const response = await generatePractice(form);
    questions.value = response.questions;
    currentIndex.value = 0;
  } catch (error) {
    questions.value = [];
    ElMessage.error(getRequestErrorMessage(error, '练习生成失败'));
  } finally {
    loading.value = false;
  }
}

async function submit() {
  if (!currentQuestion.value) {
    return;
  }
  if (!answerText.value.trim()) {
    ElMessage.warning('请输入答案后再提交');
    return;
  }
  submitting.value = true;
  try {
    feedback.value = await submitPractice({
      practiceId: currentQuestion.value.practiceId,
      answer: answerText.value
    });
    await loadHistory();
  } catch (error) {
    ElMessage.error(getRequestErrorMessage(error, '答案提交失败'));
  } finally {
    submitting.value = false;
  }
}

async function loadHistory() {
  historyLoading.value = true;
  historyError.value = '';
  try {
    const response = await listPracticeHistory(1, 6);
    histories.value = response.items;
  } catch (error) {
    histories.value = [];
    historyError.value = getRequestErrorMessage(error, '练习历史加载失败');
  } finally {
    historyLoading.value = false;
  }
}

function nextQuestion() {
  if (currentIndex.value < questions.value.length - 1) {
    currentIndex.value += 1;
    answerText.value = '';
    feedback.value = null;
  } else {
    ElMessage.success('本组练习已完成');
  }
}

function openPracticeHistory(item: PracticeHistoryItem) {
  router.push({ path: '/history', query: { type: 'PRACTICE', relatedId: String(item.submissionId) } });
}

onMounted(() => {
  if (typeof route.query.topic === 'string') {
    form.topic = route.query.topic;
  }
  loadHistory();
});
</script>

<template>
  <div class="app-page">
    <PageHeader title="练习中心" description="按知识点、难度和题量生成题目，提交后获得批改反馈。">
      <template #actions>
        <el-button :icon="Refresh" @click="generate">重新生成</el-button>
        <el-button type="primary" @click="$router.push('/diagnosis')">查看诊断</el-button>
      </template>
    </PageHeader>

    <div class="practice-layout">
      <BaseCard title="出题配置" subtitle="选择训练目标" accent="violet">
        <el-form label-position="top">
          <el-form-item label="知识点">
            <el-select v-model="form.topic" filterable>
              <el-option label="指针" value="指针" />
              <el-option label="数组" value="数组" />
              <el-option label="函数" value="函数" />
              <el-option label="结构体" value="结构体" />
              <el-option label="内存管理" value="内存管理" />
            </el-select>
          </el-form-item>

          <el-form-item label="难度">
            <el-segmented v-model="form.difficulty" :options="difficultyOptions" />
          </el-form-item>

          <el-form-item label="题量">
            <el-input-number v-model="form.count" :min="1" :max="10" />
          </el-form-item>

          <el-form-item label="题型">
            <el-checkbox-group v-model="form.questionTypes">
              <el-checkbox-button label="CONCEPT">概念题</el-checkbox-button>
              <el-checkbox-button label="SHORT_ANSWER">简答题</el-checkbox-button>
              <el-checkbox-button label="CODE_READING">代码阅读</el-checkbox-button>
              <el-checkbox-button label="DEBUGGING">纠错题</el-checkbox-button>
            </el-checkbox-group>
          </el-form-item>

          <el-form-item>
            <el-switch v-model="form.useAi" active-text="AI 出题" inactive-text="规则题库" />
          </el-form-item>

          <el-button class="app-primary-gradient generate-btn" type="primary" :icon="EditPen" :loading="loading" @click="generate">
            生成练习
          </el-button>
        </el-form>
      </BaseCard>

      <BaseCard title="当前练习" subtitle="完成作答后提交批改" accent="primary">
        <LoadingState v-if="loading" title="正在生成练习" :steps="['匹配知识点', '控制难度', '生成题干']" />
        <template v-else-if="currentQuestion">
          <PracticeQuestionCard :question="currentQuestion" :index="currentIndex" :total="questions.length" />
          <el-input
            v-model="answerText"
            class="answer-input"
            type="textarea"
            :rows="6"
            maxlength="4000"
            show-word-limit
            placeholder="在这里输入你的答案，尽量写出判断依据。"
          />
          <div class="submit-row">
            <el-button type="primary" :icon="CircleCheck" :loading="submitting" @click="submit">提交答案</el-button>
            <el-button :disabled="!feedback" @click="nextQuestion">下一题</el-button>
          </div>
        </template>
        <EmptyState v-else title="还没有题目" description="选择知识点、难度和题型后生成第一组练习。">
          <el-button type="primary" @click="generate">生成练习</el-button>
        </EmptyState>
      </BaseCard>
    </div>

    <BaseCard v-if="feedback" title="批改反馈" subtitle="规则匹配结合 AI 教学解释" accent="success">
      <PracticeFeedback :feedback="feedback" />
      <div class="feedback-actions">
        <el-button type="primary" @click="nextQuestion">继续下一题</el-button>
        <el-button @click="generate">生成同类练习</el-button>
        <el-button @click="$router.push('/diagnosis')">查看学情诊断</el-button>
      </div>
    </BaseCard>

    <BaseCard title="最近练习历史" subtitle="提交记录会实时进入复盘列表" accent="cyan">
      <LoadingState v-if="historyLoading" title="正在读取练习历史" />
      <el-alert v-else-if="historyError" type="warning" show-icon :closable="false" :title="historyError" />
      <div v-else-if="histories.length" class="practice-history-list">
        <article v-for="item in histories" :key="item.submissionId" class="practice-history-card" @click="openPracticeHistory(item)">
          <div class="history-card-head">
            <div>
              <strong>{{ item.stem }}</strong>
              <span>{{ item.submittedAt.replace('T', ' ').slice(0, 16) }}</span>
            </div>
            <div class="history-score" :class="{ correct: item.isCorrect }">{{ item.score }} 分</div>
          </div>
          <div class="history-tags">
            <TopicTag :text="item.topic" />
            <TopicTag :text="item.difficulty" :difficulty="item.difficulty" />
            <TopicTag :text="item.questionType" type="status" />
            <TopicTag :text="item.isCorrect ? '正确' : '待巩固'" type="status" />
          </div>
          <p>{{ item.reason }}</p>
        </article>
      </div>
      <EmptyState v-else title="暂无练习历史" description="提交答案后，这里会展示最近练习记录。" />
    </BaseCard>
  </div>
</template>

<style scoped>
.practice-layout {
  display: grid;
  grid-template-columns: 360px minmax(0, 1fr);
  gap: var(--space-5);
  align-items: start;
}

.generate-btn {
  width: 100%;
}

.answer-input {
  margin-top: 16px;
}

.submit-row,
.feedback-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 16px;
}

.practice-history-list {
  display: grid;
  gap: 12px;
}

.practice-history-card {
  cursor: pointer;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: #fbfdff;
  padding: 14px;
  transition:
    border-color 120ms ease,
    box-shadow 120ms ease;
}

.practice-history-card:hover {
  border-color: var(--color-primary);
  box-shadow: 0 10px 24px rgb(37 99 235 / 10%);
}

.history-card-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.history-card-head strong,
.history-card-head span {
  display: block;
}

.history-card-head strong {
  color: var(--color-text-primary);
}

.history-card-head span,
.practice-history-card p {
  color: var(--color-text-muted);
  font-size: 12px;
}

.history-score {
  flex: 0 0 auto;
  border-radius: 8px;
  background: #fff7ed;
  color: var(--color-warning);
  padding: 6px 10px;
  font-weight: 700;
}

.history-score.correct {
  background: #f0fdf4;
  color: var(--color-success);
}

.history-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 10px;
}

.practice-history-card p {
  margin: 10px 0 0;
  line-height: 20px;
}

@media (max-width: 1100px) {
  .practice-layout {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 640px) {
  .history-card-head {
    flex-direction: column;
  }
}
</style>
