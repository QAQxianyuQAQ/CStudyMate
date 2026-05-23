import { defineStore } from 'pinia';
import { computed, ref } from 'vue';
import { getCurrentUserApi, loginApi, logoutApi } from '@/api/auth';
import type { LoginRequest, UserProfile } from '@/types/api';

export const useAuthStore = defineStore('auth', () => {
  const accessToken = ref(localStorage.getItem('accessToken') || '');
  const refreshToken = ref(localStorage.getItem('refreshToken') || '');
  const user = ref<UserProfile | null>(readUser());
  const loading = ref(false);
  const authChecked = ref(false);

  const isAuthenticated = computed(() => Boolean(accessToken.value));
  const displayName = computed(() => user.value?.nickname || user.value?.username || '未登录');

  async function login(payload: LoginRequest) {
    loading.value = true;
    try {
      const response = await loginApi(payload);
      accessToken.value = response.accessToken;
      refreshToken.value = response.refreshToken || '';
      user.value = response.user;
      localStorage.setItem('accessToken', response.accessToken);
      if (response.refreshToken) {
        localStorage.setItem('refreshToken', response.refreshToken);
      }
      localStorage.setItem('currentUser', JSON.stringify(response.user));
    } finally {
      loading.value = false;
    }
  }

  async function loadCurrentUser() {
    if (!accessToken.value) {
      clearAuthState();
      authChecked.value = true;
      return;
    }
    try {
      user.value = await getCurrentUserApi();
      localStorage.setItem('currentUser', JSON.stringify(user.value));
      authChecked.value = true;
    } catch (error) {
      clearAuthState();
      authChecked.value = true;
      throw error;
    }
  }

  async function ensureCurrentUser() {
    if (!accessToken.value) {
      clearAuthState();
      authChecked.value = true;
      return;
    }
    if (authChecked.value && user.value) {
      return;
    }
    await loadCurrentUser();
  }

  async function logout() {
    try {
      if (accessToken.value) {
        await logoutApi();
      }
    } finally {
      clearAuthState();
      authChecked.value = false;
    }
  }

  function clearAuthState() {
    accessToken.value = '';
    refreshToken.value = '';
    user.value = null;
    localStorage.removeItem('accessToken');
    localStorage.removeItem('refreshToken');
    localStorage.removeItem('currentUser');
  }

  return {
    accessToken,
    refreshToken,
    user,
    loading,
    authChecked,
    isAuthenticated,
    displayName,
    login,
    loadCurrentUser,
    ensureCurrentUser,
    logout
  };
});

function readUser(): UserProfile | null {
  const raw = localStorage.getItem('currentUser');
  if (!raw) {
    return null;
  }
  try {
    return JSON.parse(raw) as UserProfile;
  } catch {
    return null;
  }
}
