import { request } from './request';
import type { ProficiencyResponse, ProgressResponse } from '@/types/api';

export function getProficiency(topic?: string): Promise<ProficiencyResponse> {
  return request<ProficiencyResponse>({
    url: '/plan/proficiency',
    method: 'GET',
    params: { topic }
  });
}

export function getProgress(days = 7): Promise<ProgressResponse> {
  return request<ProgressResponse>({
    url: '/plan/progress',
    method: 'GET',
    params: { days }
  });
}
