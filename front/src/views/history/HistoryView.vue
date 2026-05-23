<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { Refresh, Search } from '@element-plus/icons-vue';
import HistoryTimeline from '@/components/business/HistoryTimeline.vue';
import BaseCard from '@/components/common/BaseCard.vue';
import EmptyState from '@/components/common/EmptyState.vue';
import LoadingState from '@/components/common/LoadingState.vue';
import PageHeader from '@/components/common/PageHeader.vue';
import TopicTag from '@/components/common/TopicTag.vue';
import { listUnifiedHistory } from '@/api/history';
import { getRequestErrorMessage } from '@/api/request';
import type { HistoryType, UnifiedHistoryItem } from '@/types/api';

const route = useRoute();
const router = useRouter();
const loading = ref(true);
const items = ref<UnifiedHistoryItem[]>([]);
const selectedItem = ref<UnifiedHistoryItem | null>(null);
const selectedId = ref('');
const errorMessage = ref('');
const filter = reactive<{
  type: HistoryType | '';
  keyword: string;
  dateRange: string[];
}>({
  type: '',
  keyword: '',
  dateRange: []
});

const selectedMetadata = computed<Record<string, unknown>>(() => selectedItem.value?.metadata || {});
const selectedTypeLabel = computed(() => selectedItem.value ? labelOf(selectedItem.value.type) : '');

async function loadHistory() {
  loading.value = true;
  errorMessage.value = '';
  try {
    const response = await listUnifiedHistory({
      pageNo: 1,
      pageSize: 20,
      type: filter.type,
      keyword: filter.keyword,
      startDate: filter.dateRange[0],
      endDate: filter.dateRange[1]
    });
    items.value = response.items;
    selectedItem.value = findSelectedItem();
  } catch (error) {
    items.value = [];
    selectedItem.value = null;
    errorMessage.value = getRequestErrorMessage(error, '历史记录加载失败');
  } finally {
    loading.value = false;
  }
}

function applyRouteQuery() {
  const routeType = readQueryString('type').toUpperCase();
  filter.type = isHistoryType(routeType) ? routeType : '';
  filter.keyword = readQueryString('keyword');
  const startDate = readQueryString('startDate');
  const endDate = readQueryString('endDate');
  filter.dateRange = startDate && endDate ? [startDate, endDate] : [];
  selectedId.value = readQueryString('historyId') || readQueryString('relatedId');
}

function queryHistory() {
  router.push({
    path: '/history',
    query: buildHistoryQuery()
  });
}

function resetFilter() {
  router.push({ path: '/history' });
}

function refreshHistory() {
  loadHistory();
}

function selectItem(item: UnifiedHistoryItem) {
  selectedItem.value = item;
  selectedId.value = item.historyId;
  router.replace({
    path: '/history',
    query: {
      ...buildHistoryQuery(),
      type: item.type,
      historyId: item.historyId,
      relatedId: item.relatedId
    }
  });
}

function findSelectedItem() {
  if (!selectedId.value) {
    return null;
  }
  return items.value.find((item) => item.historyId === selectedId.value || item.relatedId === selectedId.value) || null;
}

function buildHistoryQuery() {
  const query: Record<string, string> = {};
  if (filter.type) {
    query.type = filter.type;
  }
  if (filter.keyword.trim()) {
    query.keyword = filter.keyword.trim();
  }
  if (filter.dateRange[0] && filter.dateRange[1]) {
    query.startDate = filter.dateRange[0];
    query.endDate = filter.dateRange[1];
  }
  return query;
}

function readQueryString(key: string) {
  const value = route.query[key];
  return typeof value === 'string' ? value : '';
}

function isHistoryType(value: string): value is HistoryType {
  return value === 'CHAT' || value === 'PRACTICE' || value === 'PLAN';
}

function labelOf(type: HistoryType) {
  return type === 'CHAT' ? '问答记录' : type === 'PRACTICE' ? '练习记录' : '计划记录';
}

function textOf(value: unknown, fallback = '暂无') {
  if (typeof value === 'string' && value.trim()) {
    return value;
  }
  if (typeof value === 'number' || typeof value === 'boolean') {
    return String(value);
  }
  return fallback;
}

function metadataOf(key: string) {
  return selectedMetadata.value[key];
}

function boolLabel(value: unknown) {
  return value === true || value === 1 ? '是' : '否';
}

function correctLabel(value: unknown) {
  return value === true || value === 1 ? '正确' : '待巩固';
}

function parseJsonArray(value: unknown): string[] {
  if (Array.isArray(value)) {
    return value.map((item) => String(item)).filter(Boolean);
  }
  if (typeof value !== 'string' || !value.trim()) {
    return [];
  }
  try {
    const parsed = JSON.parse(value);
    return Array.isArray(parsed) ? parsed.map((item) => String(item)).filter(Boolean) : [];
  } catch {
    return [];
  }
}

const weakTopics = computed(() => parseJsonArray(metadataOf('weakTopicsJson')));
const sources = computed(() => parseJsonArray(metadataOf('sourcesJson')));

watch(
  () => route.query,
  async () => {
    applyRouteQuery();
    await loadHistory();
  },
  { immediate: true }
);
</script>

<template>
  <div class="app-page">
    <PageHeader title="历史记录" description="统一复盘问答、练习和计划版本。">
      <template #actions>
        <el-button :icon="Refresh" @click="refreshHistory">刷新</el-button>
      </template>
    </PageHeader>

    <BaseCard title="筛选条件" subtitle="按类型、日期和关键词缩小复盘范围" accent="primary">
      <div class="app-toolbar">
        <el-segmented v-model="filter.type" :options="[
          { label: '全部', value: '' },
          { label: '问答', value: 'CHAT' },
          { label: '练习', value: 'PRACTICE' },
          { label: '计划', value: 'PLAN' }
        ]" />
        <el-date-picker v-model="filter.dateRange" type="daterange" start-placeholder="开始日期" end-placeholder="结束日期" value-format="YYYY-MM-DD" />
        <el-input v-model="filter.keyword" :prefix-icon="Search" placeholder="搜索历史标题或摘要" clearable style="max-width: 260px" />
        <el-button type="primary" @click="queryHistory">查询</el-button>
        <el-button @click="resetFilter">重置</el-button>
      </div>
    </BaseCard>

    <div class="history-layout">
      <BaseCard title="复盘时间线" subtitle="问答、练习和计划按时间统一归档" accent="cyan">
        <LoadingState v-if="loading" title="正在读取历史记录" />
        <el-alert v-else-if="errorMessage" type="error" show-icon :closable="false" :title="errorMessage" />
        <HistoryTimeline
          v-else-if="items.length"
          :items="items"
          :selected-id="selectedId"
          @select="selectItem"
        />
        <EmptyState v-else title="暂无历史记录" description="完成问答、练习或计划后，这里会汇总学习过程。" />
      </BaseCard>

      <BaseCard title="记录详情" subtitle="查看当前历史项的完整上下文" accent="primary">
        <EmptyState v-if="!selectedItem" title="选择一条记录" description="点击左侧时间线中的历史项查看详情。" />
        <div v-else class="detail-panel">
          <div class="detail-head">
            <TopicTag :text="selectedTypeLabel" type="status" />
            <span>{{ selectedItem.createdAt.replace('T', ' ').slice(0, 16) }}</span>
          </div>
          <h3>{{ selectedItem.title }}</h3>
          <p>{{ selectedItem.summary }}</p>

          <div class="detail-grid">
            <div>
              <span>历史编号</span>
              <strong>{{ selectedItem.historyId }}</strong>
            </div>
            <div>
              <span>关联编号</span>
              <strong>{{ selectedItem.relatedId }}</strong>
            </div>
          </div>

          <template v-if="selectedItem.type === 'CHAT'">
            <section class="detail-section">
              <h4>提问内容</h4>
              <p>{{ textOf(metadataOf('question'), selectedItem.title) }}</p>
            </section>
            <section class="detail-section">
              <h4>问答信息</h4>
              <div class="detail-grid">
                <div>
                  <span>关联知识点</span>
                  <strong>{{ textOf(metadataOf('relatedTopic')) }}</strong>
                </div>
                <div>
                  <span>启用 RAG</span>
                  <strong>{{ boolLabel(metadataOf('useRag')) }}</strong>
                </div>
                <div>
                  <span>兜底回答</span>
                  <strong>{{ boolLabel(metadataOf('fallback')) }}</strong>
                </div>
              </div>
              <div v-if="sources.length" class="tag-row">
                <TopicTag v-for="source in sources" :key="source" :text="source" />
              </div>
            </section>
          </template>

          <template v-else-if="selectedItem.type === 'PRACTICE'">
            <section class="detail-section">
              <h4>练习题干</h4>
              <p>{{ textOf(metadataOf('stem'), selectedItem.title) }}</p>
            </section>
            <section class="detail-section">
              <h4>作答与反馈</h4>
              <div class="detail-grid">
                <div>
                  <span>知识点</span>
                  <strong>{{ textOf(metadataOf('topic')) }}</strong>
                </div>
                <div>
                  <span>难度</span>
                  <strong>{{ textOf(metadataOf('difficulty')) }}</strong>
                </div>
                <div>
                  <span>题型</span>
                  <strong>{{ textOf(metadataOf('questionType')) }}</strong>
                </div>
                <div>
                  <span>得分</span>
                  <strong>{{ textOf(metadataOf('score'), '0') }} 分</strong>
                </div>
                <div>
                  <span>结果</span>
                  <strong>{{ correctLabel(metadataOf('correct')) }}</strong>
                </div>
              </div>
              <p><b>我的答案：</b>{{ textOf(metadataOf('answer')) }}</p>
              <p><b>参考答案：</b>{{ textOf(metadataOf('standardAnswer')) }}</p>
              <p><b>改进建议：</b>{{ textOf(metadataOf('improvement')) }}</p>
            </section>
          </template>

          <template v-else>
            <section class="detail-section">
              <h4>计划信息</h4>
              <div class="detail-grid">
                <div>
                  <span>版本</span>
                  <strong>v{{ textOf(metadataOf('version')) }}</strong>
                </div>
                <div>
                  <span>天数</span>
                  <strong>{{ textOf(metadataOf('days')) }} 天</strong>
                </div>
                <div>
                  <span>生成方式</span>
                  <strong>{{ textOf(metadataOf('generatedBy')) }}</strong>
                </div>
              </div>
              <div v-if="weakTopics.length" class="tag-row">
                <TopicTag v-for="topic in weakTopics" :key="topic" :text="topic" />
              </div>
            </section>
          </template>
        </div>
      </BaseCard>
    </div>
  </div>
</template>

<style scoped>
.history-layout {
  display: grid;
  grid-template-columns: minmax(0, 1.1fr) minmax(360px, 0.9fr);
  gap: var(--space-5);
  align-items: start;
}

.detail-panel {
  display: grid;
  gap: 16px;
}

.detail-head {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  gap: 10px;
  color: var(--color-text-muted);
  font-size: 12px;
}

.detail-panel h3,
.detail-panel h4,
.detail-panel p {
  margin: 0;
}

.detail-panel h3 {
  color: var(--color-text-primary);
  font-size: 18px;
  line-height: 1.4;
}

.detail-panel p {
  color: var(--color-text-secondary);
  line-height: 1.7;
}

.detail-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.detail-grid div {
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: #fbfdff;
  padding: 10px;
}

.detail-grid span,
.detail-grid strong {
  display: block;
}

.detail-grid span {
  color: var(--color-text-muted);
  font-size: 12px;
}

.detail-grid strong {
  overflow-wrap: anywhere;
  margin-top: 5px;
  color: var(--color-text-primary);
}

.detail-section {
  display: grid;
  gap: 10px;
}

.detail-section h4 {
  color: var(--color-text-primary);
  font-size: 15px;
}

.tag-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

@media (max-width: 1100px) {
  .history-layout {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 640px) {
  .detail-grid {
    grid-template-columns: 1fr;
  }
}
</style>
