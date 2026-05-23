<script setup lang="ts">
import { CopyDocument } from '@element-plus/icons-vue';
import { ElMessage } from 'element-plus';

const props = withDefaults(
  defineProps<{
    code: string;
    language?: string;
  }>(),
  {
    language: 'C'
  }
);

async function copyCode() {
  await navigator.clipboard.writeText(props.code);
  ElMessage.success('代码已复制');
}
</script>

<template>
  <div class="code-block app-code-block">
    <div class="code-header">
      <span>{{ language }}</span>
      <el-button link :icon="CopyDocument" @click="copyCode">复制</el-button>
    </div>
    <pre><code>{{ code }}</code></pre>
  </div>
</template>

<style scoped>
.code-block {
  min-height: 96px;
}

.code-header {
  display: flex;
  height: 34px;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
  padding: 0 12px;
}

.code-header span {
  color: #93c5fd;
  font-size: 12px;
  font-weight: 700;
}

.code-header :deep(.el-button) {
  color: #cbd5e1;
}

pre {
  overflow-x: auto;
  margin: 0;
  padding: 14px;
}

code {
  color: #e5e7eb;
  font-family: inherit;
  font-size: 13px;
  line-height: 22px;
}
</style>
