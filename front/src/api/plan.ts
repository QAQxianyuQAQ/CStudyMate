import { request } from './request';
import type { PageResult, PlanGenerateRequest, PlanHistoryItem, PlanResponse } from '@/types/api';

export function generatePlan(payload: PlanGenerateRequest): Promise<PlanResponse> {
  return request<PlanResponse>({
    url: '/plan/generate',
    method: 'POST',
    data: payload,
    timeout: 60000
  });
}

export function getCurrentPlan(): Promise<PlanResponse> {
  return request<PlanResponse>({
    url: '/plan/current',
    method: 'GET'
  });
}

export function listPlanHistory(pageNo = 1, pageSize = 10): Promise<PageResult<PlanHistoryItem>> {
  return request<PageResult<PlanHistoryItem>>({
    url: '/plan/history',
    method: 'GET',
    params: { pageNo, pageSize }
  });
}
