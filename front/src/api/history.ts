import { request } from './request';
import type { HistoryType, PageResult, UnifiedHistoryItem } from '@/types/api';

export function listUnifiedHistory(params: {
  pageNo?: number;
  pageSize?: number;
  type?: HistoryType | '';
  keyword?: string;
  startDate?: string;
  endDate?: string;
}): Promise<PageResult<UnifiedHistoryItem>> {
  return request<PageResult<UnifiedHistoryItem>>({
    url: '/history',
    method: 'GET',
    params
  });
}
