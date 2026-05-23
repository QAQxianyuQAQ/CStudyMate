import { request } from './request';
import type { ChatHistoryItem, ChatRequest, ChatResponse, PageResult } from '@/types/api';

const CHAT_REQUEST_TIMEOUT = 60000;

export function createChat(payload: ChatRequest): Promise<ChatResponse> {
  return request<ChatResponse>({
    url: '/chat',
    method: 'POST',
    data: payload,
    timeout: CHAT_REQUEST_TIMEOUT
  });
}

export function listChatHistory(pageNo = 1, pageSize = 10, keyword = ''): Promise<PageResult<ChatHistoryItem>> {
  return request<PageResult<ChatHistoryItem>>({
    url: '/chat/history',
    method: 'GET',
    params: { pageNo, pageSize, keyword }
  });
}
