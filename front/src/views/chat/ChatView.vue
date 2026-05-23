<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { ChatLineRound, EditPen, Files } from '@element-plus/icons-vue';
import { ElMessage } from 'element-plus';
import AnswerSections from '@/components/business/AnswerSections.vue';
import BaseCard from '@/components/common/BaseCard.vue';
import EmptyState from '@/components/common/EmptyState.vue';
import LoadingState from '@/components/common/LoadingState.vue';
import PageHeader from '@/components/common/PageHeader.vue';
import TopicTag from '@/components/common/TopicTag.vue';
import { createChat, listChatHistory } from '@/api/chat';
import { getRequestErrorMessage } from '@/api/request';
import type { ChatHistoryItem, ChatResponse } from '@/types/api';

const router = useRouter();
const form = reactive({
  question: '',
  useRag: true,
  relatedTopic: ''
});

const loading = ref(false);
const answer = ref<ChatResponse | null>(null);
const histories = ref<ChatHistoryItem[]>([]);
const historyError = ref('');

async function submit() {
  if (!form.question.trim()) {
    ElMessage.warning('请输入 C 语言学习问题');
    return;
  }
  loading.value = true;
  try {
    answer.value = await createChat({
      question: form.question,
      useRag: form.useRag,
      relatedTopic: form.relatedTopic || undefined
    });
    await loadHistory();
  } catch (error) {
    ElMessage.error(getRequestErrorMessage(error, '问答生成失败'));
  } finally {
    loading.value = false;
  }
}

async function loadHistory() {
  historyError.value = '';
  try {
    const response = await listChatHistory();
    histories.value = response.items;
  } catch (error) {
    histories.value = [];
    historyError.value = getRequestErrorMessage(error, '提问历史加载失败');
  }
}

function openHistoryList() {
  router.push({ path: '/history', query: { type: 'CHAT' } });
}

function openChatHistory(item: ChatHistoryItem) {
  router.push({ path: '/history', query: { type: 'CHAT', relatedId: String(item.chatId) } });
}

onMounted(loadHistory);
</script>

<template>
  <div class="app-page">
    <PageHeader title="AI 问答" description="结构化理解 C 语言问题，并生成可练习的知识点任务。">
      <template #actions>
        <el-button :icon="EditPen" @click="$router.push('/practice')">练习中心</el-button>
        <el-button :icon="Files" @click="openHistoryList">查看历史</el-button>
      </template>
    </PageHeader>

    <div class="app-grid app-grid--two chat-layout">
      <div class="chat-main">
        <BaseCard title="提交问题" subtitle="建议围绕概念、代码片段或易错点提问" accent="primary">
          <el-input
            v-model="form.question"
            type="textarea"
            :rows="6"
            maxlength="2000"
            show-word-limit
            placeholder="例如：C 语言中指针和数组有什么关系？"
          />
          <div class="question-actions">
            <div class="question-options">
              <el-switch v-model="form.useRag" active-text="启用 RAG 来源" />
              <el-select v-model="form.relatedTopic" placeholder="自动识别知识点" clearable style="width: 180px">
                <el-option label="指针" value="指针" />
                <el-option label="数组" value="数组" />
                <el-option label="函数" value="函数" />
                <el-option label="结构体" value="结构体" />
                <el-option label="内存管理" value="内存管理" />
              </el-select>
            </div>
            <el-button class="app-primary-gradient" type="primary" :icon="ChatLineRound" :loading="loading" @click="submit">
              生成讲解
            </el-button>
          </div>
        </BaseCard>

        <BaseCard title="结构化回答" subtitle="按定义、原理、示例和易错点组织" accent="cyan">
          <LoadingState
            v-if="loading"
            title="AI 正在组织讲解"
            :steps="['理解问题', '检索知识', '生成示例', '整理易错点']"
          />
          <AnswerSections v-else-if="answer" :answer="answer.answer" :sources="answer.sources" :fallback="answer.fallback" />
          <EmptyState v-else title="还没有回答" description="输入一个 C 语言问题开始结构化讲解。" />
        </BaseCard>
      </div>

      <aside class="chat-side">
        <BaseCard title="关联操作" subtitle="让问答进入练习闭环" accent="violet">
          <div class="action-stack">
            <el-button type="primary" :icon="EditPen" @click="$router.push({ path: '/practice', query: form.relatedTopic ? { topic: form.relatedTopic } : {} })">
              生成相关练习
            </el-button>
            <el-button @click="$router.push('/plan')">加入学习计划</el-button>
            <el-button @click="$router.push('/diagnosis')">查看薄弱点</el-button>
          </div>
        </BaseCard>

        <BaseCard title="最近提问" subtitle="快速回到历史问题">
          <el-alert v-if="historyError" type="warning" show-icon :closable="false" :title="historyError" />
          <div class="history-list">
            <article v-for="item in histories" :key="item.chatId" class="history-card" @click="openChatHistory(item)">
              <strong>{{ item.question }}</strong>
              <div>
                <TopicTag v-if="item.relatedTopic" :text="item.relatedTopic" />
                <span>{{ item.createdAt.replace('T', ' ').slice(0, 16) }}</span>
              </div>
            </article>
          </div>
        </BaseCard>
      </aside>
    </div>
  </div>
</template>

<style scoped>
.chat-layout {
  align-items: start;
}

.chat-main {
  display: grid;
  gap: var(--space-5);
}

.chat-side {
  display: grid;
  gap: var(--space-5);
}

.question-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 16px;
}

.question-options {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: center;
}

.action-stack {
  display: grid;
  gap: 10px;
}

.action-stack :deep(.el-button) {
  justify-content: center;
  width: 100%;
  margin-left: 0;
}

.history-list {
  display: grid;
  gap: 10px;
}

.history-card {
  cursor: pointer;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: #fbfdff;
  padding: 12px;
  transition: border-color 120ms ease;
}

.history-card:hover {
  border-color: var(--color-primary);
}

.history-card strong {
  display: -webkit-box;
  overflow: hidden;
  color: var(--color-text-primary);
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.history-card div {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
  margin-top: 8px;
  color: var(--color-text-muted);
  font-size: 12px;
}

@media (max-width: 767px) {
  .question-actions {
    align-items: stretch;
    flex-direction: column;
  }
}
</style>
