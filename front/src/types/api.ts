export type Difficulty = 'BASIC' | 'MEDIUM' | 'HARD';
export type QuestionType = 'CONCEPT' | 'SHORT_ANSWER' | 'CODE_READING' | 'DEBUGGING';
export type HistoryType = 'CHAT' | 'PRACTICE' | 'PLAN';
export type PlanMode = 'AI' | 'RULE';
export type PlanTaskType = 'CHAT_REVIEW' | 'PRACTICE' | 'SUMMARY';

export interface ApiResponse<T> {
  code: number;
  message: string;
  data: T;
  traceId?: string;
}

export interface PageResult<T> {
  pageNo: number;
  pageSize: number;
  total: number;
  items: T[];
}

export interface UserProfile {
  userId: number;
  username: string;
  nickname: string;
  avatarUrl?: string;
  roles: string[];
}

export interface LoginRequest {
  username: string;
  password: string;
  rememberMe?: boolean;
}

export interface LoginResponse {
  accessToken: string;
  refreshToken?: string;
  tokenType: string;
  expiresIn: number;
  user: UserProfile;
}

export interface DashboardStats {
  totalQuestions: number;
  totalPractices: number;
  correctRate: number;
  studyDays: number;
  comprehensiveScore: number;
}

export interface WeakPoint {
  topic: string;
  correctRate: number;
  wrongCount: number;
  priority: 'LOW' | 'MEDIUM' | 'HIGH';
}

export interface TodayTask {
  taskId: string;
  title: string;
  topic: string;
  taskType: PlanTaskType;
  difficulty: Difficulty;
  targetCount: number;
  completedCount: number;
  status: 'TODO' | 'IN_PROGRESS' | 'DONE';
  completable: boolean;
}

export interface RecentActivity {
  type: HistoryType;
  title: string;
  summary: string;
  relatedId: string;
  createdAt: string;
}

export interface DailyTrend {
  date: string;
  questionCount: number;
  correctRate: number;
  studyMinutes: number;
}

export interface DashboardOverview {
  stats: DashboardStats;
  weakPoints: WeakPoint[];
  todayTasks: TodayTask[];
  recentActivities: RecentActivity[];
  trend: DailyTrend[];
}

export interface AnswerStructure {
  definition: string;
  principle: string;
  example: string;
  pitfalls: string[];
  rawText?: string | null;
  localFallback?: boolean | null;
}

export interface ChatRequest {
  question: string;
  useRag: boolean;
  relatedTopic?: string;
}

export interface ChatResponse {
  chatId: number;
  question?: string;
  answer: AnswerStructure;
  sources: string[];
  fallback: boolean;
  timestamp: string;
}

export interface ChatHistoryItem {
  chatId: number;
  question: string;
  answer: AnswerStructure;
  sources: string[];
  useRag: boolean;
  fallback: boolean;
  relatedTopic?: string;
  createdAt: string;
}

export interface PracticeGenerateRequest {
  topic: string;
  difficulty: Difficulty;
  count: number;
  questionTypes: QuestionType[];
  useAi: boolean;
}

export interface PracticeQuestion {
  practiceId: string;
  topic: string;
  difficulty: Difficulty;
  questionType: QuestionType;
  stem: string;
  options: string[];
  codeSnippet?: string | null;
  createdAt: string;
}

export interface PracticeGenerateResponse {
  sessionId: string;
  topic: string;
  difficulty: Difficulty;
  questions: PracticeQuestion[];
}

export interface PracticeSubmitRequest {
  practiceId: string;
  answer: string;
}

export interface PracticeSubmitResponse {
  submissionId: number;
  practiceId: string;
  isCorrect: boolean;
  score: number;
  reason: string;
  improvement: string;
  standardAnswer: string;
  weakPoints: string[];
  submittedAt: string;
}

export interface PracticeHistoryItem {
  submissionId: number;
  practiceId: string;
  topic: string;
  difficulty: Difficulty;
  questionType: QuestionType;
  stem: string;
  answer: string;
  isCorrect: boolean;
  score: number;
  reason: string;
  improvement: string;
  submittedAt: string;
}

export interface ProficiencyOverview {
  correctRate: number;
  questionCount: number;
  correctCount: number;
  comprehensiveScore: number;
}

export interface ProficiencyRecord {
  topic: string;
  correctRate: number;
  questionCount: number;
  correctCount: number;
  wrongCount: number;
  score: number;
  level: 'WEAK' | 'NORMAL' | 'GOOD' | 'EXCELLENT';
  updatedAt: string;
}

export interface ProficiencyResponse {
  overview: ProficiencyOverview;
  records: ProficiencyRecord[];
}

export interface ProgressResponse {
  totalQuestions: number;
  completedPracticeCount: number;
  weakTopics: WeakPoint[];
  trend: DailyTrend[];
  suggestions: string[];
}

export interface PlanTask {
  taskId: string;
  type: PlanTaskType;
  title: string;
  topic: string;
  difficulty: Difficulty;
  targetCount: number;
  estimatedMinutes: number;
  completed: boolean;
}

export interface DailyPlan {
  dayIndex: number;
  date: string;
  title: string;
  tasks: PlanTask[];
}

export interface PlanGenerateRequest {
  days: number;
  focusTopics: string[];
  mode: PlanMode;
}

export interface PlanResponse {
  planId: number;
  version: number;
  days: number;
  generatedBy: PlanMode;
  summary: string;
  weakTopics: string[];
  dailyPlans: DailyPlan[];
  createdAt: string;
}

export interface PlanHistoryItem {
  planId: number;
  version: number;
  days: number;
  generatedBy: PlanMode;
  summary: string;
  weakTopics: string[];
  createdAt: string;
}

export interface UnifiedHistoryItem {
  historyId: string;
  type: HistoryType;
  title: string;
  summary: string;
  relatedId: string;
  metadata: Record<string, unknown>;
  createdAt: string;
}
