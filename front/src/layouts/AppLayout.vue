<script setup lang="ts">
import { ref } from 'vue';
import AppSidebar from '@/components/layout/AppSidebar.vue';
import AppTopbar from '@/components/layout/AppTopbar.vue';

const collapsed = ref(false);
const mobileMenuOpen = ref(false);
</script>

<template>
  <div class="app-shell">
    <AppSidebar class="desktop-sidebar" :collapsed="collapsed" />

    <div class="app-main-shell">
      <AppTopbar
        :collapsed="collapsed"
        @toggle-sidebar="collapsed = !collapsed"
        @open-mobile-menu="mobileMenuOpen = true"
      />
      <main class="app-main">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </main>
    </div>

    <el-drawer v-model="mobileMenuOpen" direction="ltr" size="260px" :with-header="false">
      <AppSidebar @navigate="mobileMenuOpen = false" />
    </el-drawer>
  </div>
</template>

<style scoped>
.app-shell {
  display: flex;
  min-height: 100vh;
  background: var(--color-bg-page);
}

.desktop-sidebar {
  position: sticky;
  top: 0;
  flex: 0 0 auto;
}

.app-main-shell {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
}

.app-main {
  flex: 1;
  padding: 24px;
}

:deep(.el-drawer__body) {
  padding: 0;
}

@media (max-width: 960px) {
  .desktop-sidebar {
    display: none;
  }
}

@media (max-width: 767px) {
  .app-main {
    padding: 16px;
  }
}
</style>
