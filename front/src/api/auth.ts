import { request } from './request';
import type { LoginRequest, LoginResponse, UserProfile } from '@/types/api';

export function loginApi(payload: LoginRequest): Promise<LoginResponse> {
  return request<LoginResponse>({
    url: '/auth/login',
    method: 'POST',
    data: payload
  });
}

export function logoutApi(): Promise<void> {
  return request<void>({
    url: '/auth/logout',
    method: 'POST'
  });
}

export async function getCurrentUserApi(): Promise<UserProfile> {
  const response = await request<{ user: UserProfile }>({
    url: '/auth/me',
    method: 'GET'
  });
  return response.user;
}
