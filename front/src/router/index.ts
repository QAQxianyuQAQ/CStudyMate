import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router';
import { useAuthStore } from '@/stores/auth';
import AppLayout from '@/layouts/AppLayout.vue';

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/login/LoginView.vue'),
    meta: {
      public: true,
      title: '登录'
    }
  },
  {
    path: '/',
    component: AppLayout,
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'dashboard',
        component: () => import('@/views/dashboard/DashboardView.vue'),
        meta: {
          title: 'Dashboard',
          description: '学习统计、最近动态、薄弱点和今日任务'
        }
      },
      {
        path: 'chat',
        name: 'chat',
        component: () => import('@/views/chat/ChatView.vue'),
        meta: {
          title: 'AI 问答',
          description: '结构化理解 C 语言问题，并生成可练习的知识点任务'
        }
      },
      {
        path: 'practice',
        name: 'practice',
        component: () => import('@/views/practice/PracticeView.vue'),
        meta: {
          title: '练习中心',
          description: '按知识点、难度和题型生成练习，提交后获得批改反馈'
        }
      },
      {
        path: 'diagnosis',
        name: 'diagnosis',
        component: () => import('@/views/diagnosis/DiagnosisView.vue'),
        meta: {
          title: '学情诊断',
          description: '查看正确率、练习量、掌握度和薄弱知识点'
        }
      },
      {
        path: 'plan',
        name: 'plan',
        component: () => import('@/views/plan/PlanView.vue'),
        meta: {
          title: '学习计划',
          description: '基于历史数据生成 3 到 7 天学习计划'
        }
      },
      {
        path: 'history',
        name: 'history',
        component: () => import('@/views/history/HistoryView.vue'),
        meta: {
          title: '历史记录',
          description: '统一复盘问答、练习和计划版本'
        }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/dashboard'
  }
];

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
});

router.beforeEach(async (to) => {
  const authStore = useAuthStore();
  if (to.meta.public) {
    return true;
  }
  if (!authStore.isAuthenticated) {
    return {
      path: '/login',
      query: {
        redirect: to.fullPath
      }
    };
  }
  try {
    await authStore.ensureCurrentUser();
  } catch {
    return {
      path: '/login',
      query: {
        redirect: to.fullPath
      }
    };
  }
  if (!authStore.isAuthenticated) {
    return {
      path: '/login',
      query: {
        redirect: to.fullPath
      }
    };
  }
  return true;
});

export default router;
