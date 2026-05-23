import { request } from './request';
import type { DashboardOverview } from '@/types/api';

export function getDashboardOverview(days = 7): Promise<DashboardOverview> {
  return request<DashboardOverview>({
    url: '/dashboard/overview',
    method: 'GET',
    params: { days }
  });
}

export function completeDashboardTask(taskId: string): Promise<void> {
  return request<void>({
    url: `/dashboard/tasks/${encodeURIComponent(taskId)}/complete`,
    method: 'POST'
  });
}
