<script setup lang="ts">
import { computed } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { Fold, Menu, Search, SwitchButton, User } from '@element-plus/icons-vue';
import { useAuthStore } from '@/stores/auth';

defineProps<{
  collapsed: boolean;
}>();

const emit = defineEmits<{
  toggleSidebar: [];
  openMobileMenu: [];
}>();

const route = useRoute();
const router = useRouter();
const authStore = useAuthStore();

const title = computed(() => String(route.meta.title || 'C Study Mate'));
const description = computed(() => String(route.meta.description || '面向 C 语言学习的 AI 学伴系统'));

async function handleLogout() {
  await authStore.logout();
  router.push('/login');
}
</script>

<template>
  <header class="app-topbar">
    <div class="topbar-left">
      <el-button class="mobile-menu-btn" :icon="Menu" circle @click="emit('openMobileMenu')" />
      <el-button class="desktop-collapse-btn" :icon="Fold" circle @click="emit('toggleSidebar')" />
      <div class="topbar-title">
        <h1>{{ title }}</h1>
        <p>{{ description }}</p>
      </div>
    </div>

    <div class="topbar-actions">
      <el-input class="topbar-search" placeholder="搜索知识点或历史问题" :prefix-icon="Search" clearable />
      <div class="user-chip">
        <el-avatar :size="32" class="user-avatar">
          <el-icon><User /></el-icon>
        </el-avatar>
        <span>{{ authStore.displayName }}</span>
      </div>
      <el-tooltip content="退出登录">
        <el-button :icon="SwitchButton" circle @click="handleLogout" />
      </el-tooltip>
    </div>
  </header>
</template>

<style scoped>
.app-topbar {
  display: flex;
  height: var(--topbar-height);
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  border-bottom: 1px solid var(--color-border);
  background: rgba(255, 255, 255, 0.92);
  padding: 0 24px;
  backdrop-filter: blur(12px);
}

.topbar-left,
.topbar-actions,
.user-chip {
  display: flex;
  align-items: center;
}

.topbar-left {
  min-width: 0;
  gap: 12px;
}

.topbar-title {
  min-width: 0;
}

.topbar-title h1 {
  margin: 0;
  color: var(--color-text-primary);
  font-size: 18px;
  line-height: 24px;
  font-weight: 700;
}

.topbar-title p {
  overflow: hidden;
  margin: 1px 0 0;
  color: var(--color-text-muted);
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.topbar-actions {
  flex: 0 0 auto;
  gap: 12px;
}

.topbar-search {
  width: 260px;
}

.user-chip {
  gap: 8px;
  color: var(--color-text-secondary);
  font-weight: 600;
}

.user-avatar {
  background: #eaf1ff;
  color: var(--color-primary);
}

.mobile-menu-btn {
  display: none;
}

@media (max-width: 960px) {
  .desktop-collapse-btn,
  .topbar-search {
    display: none;
  }

  .mobile-menu-btn {
    display: inline-flex;
  }

  .app-topbar {
    padding: 0 16px;
  }
}

@media (max-width: 640px) {
  .user-chip span {
    display: none;
  }

  .topbar-title p {
    display: none;
  }
}
</style>
