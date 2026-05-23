import { request } from './request';
import type {
  PageResult,
  PracticeGenerateRequest,
  PracticeGenerateResponse,
  PracticeHistoryItem,
  PracticeQuestion,
  PracticeSubmitRequest,
  PracticeSubmitResponse
} from '@/types/api';

const PRACTICE_REQUEST_TIMEOUT = 60000;

export function generatePractice(payload: PracticeGenerateRequest): Promise<PracticeGenerateResponse> {
  return request<PracticeGenerateResponse>({
    url: '/practice/generate',
    method: 'POST',
    data: payload,
    timeout: PRACTICE_REQUEST_TIMEOUT
  });
}

export function submitPractice(payload: PracticeSubmitRequest): Promise<PracticeSubmitResponse> {
  return request<PracticeSubmitResponse>({
    url: '/practice/submit',
    method: 'POST',
    data: payload,
    timeout: PRACTICE_REQUEST_TIMEOUT
  });
}

export function listPracticeHistory(pageNo = 1, pageSize = 10): Promise<PageResult<PracticeHistoryItem>> {
  return request<PageResult<PracticeHistoryItem>>({
    url: '/practice/history',
    method: 'GET',
    params: { pageNo, pageSize }
  });
}

export function getPracticeQuestion(practiceId: string): Promise<PracticeQuestion> {
  return request<PracticeQuestion>({
    url: `/practice/questions/${practiceId}`,
    method: 'GET'
  });
}
