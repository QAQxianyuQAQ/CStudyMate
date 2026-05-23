import axios, { type AxiosError, type AxiosRequestConfig } from 'axios';
import { ElMessage } from 'element-plus';
import type { ApiResponse } from '@/types/api';

const baseURL = import.meta.env.VITE_API_BASE_URL || '/api';

export const http = axios.create({
  baseURL,
  timeout: 15000
});

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('accessToken');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

http.interceptors.response.use(
  (response) => {
    const body = response.data as ApiResponse<unknown>;
    if (body && typeof body.code === 'number') {
      if (body.code !== 0) {
        const message = body.message || '请求失败';
        if (body.code === 40100) {
          clearStoredAuth();
          window.location.replace('/login');
        }
        return Promise.reject(new Error(message));
      }
      return body.data;
    }
    return response.data;
  },
  (error: AxiosError) => {
    const responseBody = error.response?.data as Partial<ApiResponse<unknown>> | undefined;
    const message = responseBody?.message || error.message || '请求失败';
    if (error.response?.status === 401) {
      clearStoredAuth();
      window.location.replace('/login');
      ElMessage.warning('登录状态已过期，请重新登录');
    }
    return Promise.reject(new Error(message));
  }
);

export function request<T>(config: AxiosRequestConfig): Promise<T> {
  return http.request<T, T>(config);
}

export function getRequestErrorMessage(error: unknown, fallback = '请求失败'): string {
  if (error instanceof Error && error.message) {
    return error.message;
  }
  return fallback;
}

function clearStoredAuth() {
  localStorage.removeItem('accessToken');
  localStorage.removeItem('refreshToken');
  localStorage.removeItem('currentUser');
}
