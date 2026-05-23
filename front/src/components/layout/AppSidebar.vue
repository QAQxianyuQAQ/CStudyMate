<script setup lang="ts">
import { computed } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { Calendar, ChatLineRound, Clock, DataBoard, EditPen, PieChart } from '@element-plus/icons-vue';

defineProps<{
  collapsed?: boolean;
}>();

const emit = defineEmits<{
  navigate: [];
}>();

const route = useRoute();
const router = useRouter();

const navItems = [
  { path: '/dashboard', label: 'Dashboard', icon: DataBoard },
  { path: '/chat', label: 'AI 问答', icon: ChatLineRound },
  { path: '/practice', label: '练习中心', icon: EditPen },
  { path: '/diagnosis', label: '学情诊断', icon: PieChart },
  { path: '/plan', label: '学习计划', icon: Calendar },
  { path: '/history', label: '历史记录', icon: Clock }
];

const activePath = computed(() => route.path);

function go(path: string) {
  router.push(path);
  emit('navigate');
}
</script>

<template>
  <aside class="app-sidebar" :class="{ 'is-collapsed': collapsed }">
    <div class="sidebar-logo">
      <div class="logo-mark">C</div>
      <div v-if="!collapsed" class="logo-copy">
        <strong>C Study Mate</strong>
        <span>AI 学伴系统</span>
      </div>
    </div>

    <nav class="sidebar-nav">
      <el-tooltip
        v-for="item in navItems"
        :key="item.path"
        :disabled="!collapsed"
        :content="item.label"
        placement="right"
      >
        <button
          class="nav-item"
          :class="{ active: activePath.startsWith(item.path) }"
          type="button"
          @click="go(item.path)"
        >
          <el-icon>
            <component :is="item.icon" />
          </el-icon>
          <span v-if="!collapsed">{{ item.label }}</span>
        </button>
      </el-tooltip>
    </nav>

    <div v-if="!collapsed" class="sidebar-footer">
      <span class="footer-label">学习闭环</span>
      <strong>问答 -> 练习 -> 诊断 -> 计划</strong>
    </div>
  </aside>
</template>

<style scoped>
.app-sidebar {
  display: flex;
  width: var(--sidebar-width);
  height: 100vh;
  flex-direction: column;
  border-right: 1px solid var(--color-border);
  background: var(--color-bg-surface);
  transition: width 160ms ease;
}

.app-sidebar.is-collapsed {
  width: var(--sidebar-collapsed-width);
}

.sidebar-logo {
  display: flex;
  height: var(--topbar-height);
  align-items: center;
  gap: 12px;
  padding: 0 18px;
  border-bottom: 1px solid var(--color-border);
}

.logo-mark {
  display: grid;
  width: 36px;
  height: 36px;
  flex: 0 0 36px;
  place-items: center;
  border-radius: 8px;
  background: var(--gradient-primary);
  color: #fff;
  font-weight: 800;
}

.logo-copy {
  display: flex;
  min-width: 0;
  flex-direction: column;
  line-height: 1.2;
}

.logo-copy strong {
  color: var(--color-text-primary);
  font-size: 15px;
}

.logo-copy span {
  color: var(--color-text-muted);
  font-size: 12px;
}

.sidebar-nav {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 6px;
  padding: 16px 12px;
}

.nav-item {
  position: relative;
  display: flex;
  width: 100%;
  height: 44px;
  align-items: center;
  gap: 10px;
  border: 0;
  border-radius: 8px;
  background: transparent;
  color: var(--color-text-secondary);
  cursor: pointer;
  padding: 0 12px;
  text-align: left;
  transition: background 120ms ease, color 120ms ease;
}

.is-collapsed .nav-item {
  justify-content: center;
  padding: 0;
}

.nav-item::before {
  position: absolute;
  left: 0;
  width: 3px;
  height: 20px;
  border-radius: 0 4px 4px 0;
  background: transparent;
  content: "";
}

.nav-item:hover,
.nav-item.active {
  background: #eaf1ff;
  color: var(--color-primary-hover);
}

.nav-item.active::before {
  background: var(--color-primary);
}

.nav-item .el-icon {
  font-size: 18px;
}

.nav-item span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.sidebar-footer {
  margin: 12px;
  padding: 14px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: #f8fbff;
  color: var(--color-text-secondary);
}

.footer-label {
  display: block;
  margin-bottom: 4px;
  color: var(--color-text-muted);
  font-size: 12px;
}

.sidebar-footer strong {
  color: var(--color-text-primary);
  font-size: 13px;
}
</style>
