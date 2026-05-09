import { apiGet, apiPatch, apiPost, apiPostForm, apiPut } from './http';

export interface KnowledgeDocumentDto {
  id: number;
  title: string;
  category: string;
  chunkCount: number;
  status: string;
  createdAt: string;
  errorMessage?: string | null;
}

export interface KnowledgeChunkDto {
  id: number;
  documentId: number;
  chunkIndex: number;
  titlePath: string;
  contentPreview: string;
  category: string;
  topic: string;
  difficulty: string;
  tags: string[];
}

export interface RetrievalResultDto {
  chunkId: number;
  documentId: number;
  documentTitle: string;
  score: number;
  titlePath: string;
  contentPreview: string;
  metadata: {
    difficulty: string;
    tags: string[];
  };
}

export interface RetrievalTestDto {
  query: string;
  results: RetrievalResultDto[];
  lowConfidence: boolean;
  message?: string | null;
}

export interface InterviewSessionDto {
  sessionId: number;
  title: string;
  status: string;
  streamUrl?: string;
  currentQuestionNo?: number;
  messages?: Array<{
    id: number;
    role: 'assistant' | 'user' | 'system';
    content: string;
    createdAt: string;
  }>;
}

export interface AnswerResultDto {
  accepted: boolean;
  streamUrl: string;
  messageId: number;
}

export interface EvaluationDto {
  score: number;
  hitPoints: string[];
  missingPoints: string[];
  wrongPoints: string[];
  suggestion: string;
  followUpNeeded: boolean;
  followUpQuestion?: string;
}

export interface InterviewReportDto {
  reportId: number;
  sessionId: number;
  totalScore: number;
  summary: string;
  moduleScores: Record<string, number>;
  weaknessPoints: string[];
  questionReviews: Array<{
    question: string;
    score: number;
    suggestion: string;
  }>;
}

export interface ResumeAnalysisDto {
  resumeId: number;
  status: string;
  profile: {
    experienceYears: number;
    targetRole: string;
    skills: string[];
  };
  projects: Array<{
    id: number;
    name: string;
    keywords: string[];
    riskPoints: string[];
    deepDiveQuestions: string[];
  }>;
}

export interface ResumeUploadDto {
  resumeId: number;
  fileName: string;
  status: string;
}

export interface LearningPlanDto {
  planId: number;
  title: string;
  days: Array<{
    day: number;
    topic: string;
    tasks: string[];
    status: string;
  }>;
}

export interface DashboardSummaryDto {
  greetingName: string;
  streakDays: number;
  stats: Array<{
    title: string;
    value: string;
    note: string;
    accent: string;
  }>;
  latestTraining: {
    title: string;
    score: number;
    durationMinutes: number;
    trainedAt: string;
  };
  abilityData: Array<{
    subject: string;
    score: number;
    last: number;
  }>;
  todayTasks: Array<{
    id: string;
    title: string;
    time: string;
    done: boolean;
  }>;
  recommendedTrainings: Array<{
    title: string;
    difficulty: string;
    targetPath: string;
  }>;
}

export interface ProjectTrainingDto {
  projectId: string;
  projectName: string;
  activeDimension: string;
  completedDimensionCount: number;
  totalDimensionCount: number;
  dimensions: string[];
  questions: string[];
  knowledgeCards: string[];
}

export interface SettingsDto {
  answerMode: string;
  interviewStyle: string;
  followUpDepth: string;
  visiblePanels: {
    hitPoints: boolean;
    missingPoints: boolean;
    referenceAnswer: boolean;
  };
  themes: Array<{
    label: string;
    color: string;
    active: boolean;
  }>;
  endpoints: string[];
}

export interface LoginSessionDto {
  userId: number;
  nickname: string;
  targetRole?: string;
}

export interface EmailCodeDto {
  email: string;
  cooldownSeconds: number;
  expiresInSeconds: number;
  debugCode?: string | null;
}

export interface CsrfTokenDto {
  token: string;
  headerName: string;
}

export function requestEmailCode(params: { email: string }) {
  return apiPost<EmailCodeDto>('/auth/email-code', params);
}

export function initializeCsrf() {
  return apiGet<CsrfTokenDto>('/auth/csrf');
}

export function login(params: { email: string; code: string }) {
  return apiPost<LoginSessionDto>('/auth/login', params);
}

export function getCurrentSession() {
  return apiGet<LoginSessionDto>('/auth/me');
}

export function logout() {
  return apiPost<void>('/auth/logout');
}

export function getDashboardSummary() {
  return apiGet<DashboardSummaryDto>('/dashboard/summary');
}

export function listKnowledgeDocuments() {
  return apiGet<KnowledgeDocumentDto[]>('/knowledge/documents');
}

export function uploadKnowledgeDocument(file: File, category: string) {
  const form = new FormData();
  form.append('file', file);
  form.append('category', category);
  form.append('sourceType', 'UPLOAD');
  return apiPostForm<KnowledgeDocumentDto>('/knowledge/documents/upload', form);
}

export function listKnowledgeChunks(documentId: number) {
  return apiGet<KnowledgeChunkDto[]>(`/knowledge/documents/${documentId}/chunks`);
}

export function reindexKnowledgeDocument(documentId: number) {
  return apiPost<KnowledgeDocumentDto>(`/knowledge/documents/${documentId}/reindex`);
}

export function runRetrievalTest(params: { query: string; category: string; topK: number }) {
  return apiPost<RetrievalTestDto>('/knowledge/retrieval-test', params);
}

export function getInterview(sessionId: number) {
  return apiGet<InterviewSessionDto>(`/interviews/${sessionId}`);
}

export function createInterviewSession(params: {
  interviewType?: string;
  difficulty?: string;
  maxQuestionCount?: number;
  resumeId?: number;
  useResume?: boolean;
}) {
  return apiPost<InterviewSessionDto>('/interviews', {
    interviewType: params.interviewType ?? 'JAVA_BASIC',
    difficulty: params.difficulty ?? 'MIDDLE',
    maxQuestionCount: params.maxQuestionCount ?? 5,
    resumeId: params.resumeId ?? undefined,
    useResume: params.useResume ?? false,
  });
}

export function submitInterviewAnswer(sessionId: number, messageId: number, content: string) {
  return apiPost<AnswerResultDto>(`/interviews/${sessionId}/answer`, {
    messageId,
    content,
  });
}

export function getLatestEvaluation(sessionId: number) {
  return apiGet<EvaluationDto>(`/interviews/${sessionId}/latest-evaluation`);
}

export function finishInterview(sessionId: number) {
  return apiPost<{ sessionId: number; status: string; streamUrl: string }>(`/interviews/${sessionId}/finish`);
}

export function cancelInterviewStream(sessionId: number) {
  return apiPost<{ sessionId: number; cancelled: boolean }>(`/interviews/${sessionId}/stream/cancel`);
}

export function getInterviewReport(sessionId: number) {
  return apiGet<InterviewReportDto>(`/interviews/${sessionId}/report`);
}

export function generateInterviewReport(sessionId: number) {
  return apiPost<InterviewReportDto>(`/interviews/${sessionId}/report/generate`);
}

export function analyzeResume(resumeId: number) {
  return apiPost<ResumeAnalysisDto>(`/resumes/${resumeId}/analyze`);
}

export function uploadResume(file: File) {
  const form = new FormData();
  form.append('file', file);
  return apiPostForm<ResumeUploadDto>('/resumes/upload', form);
}

export function getLearningPlans() {
  return apiGet<LearningPlanDto[]>('/learning-plans');
}

export function generateLearningPlan(params: { reportId: number; planType: string }) {
  return apiPost<LearningPlanDto>('/learning-plans/generate', params);
}

export function completeLearningTask(planId: number, taskId: string) {
  return apiPatch<LearningPlanDto>(
    `/learning-plans/${planId}/tasks/${encodeURIComponent(taskId)}/complete`,
  );
}

export function getProjectTraining(projectId: string) {
  return apiGet<ProjectTrainingDto>(`/projects/${projectId}/training`);
}

export function getSettings() {
  return apiGet<SettingsDto>('/settings');
}

export function saveSettings(params: {
  answerMode?: string;
  interviewStyle?: string;
  followUpDepth?: string;
  visiblePanels?: {
    hitPoints: boolean;
    missingPoints: boolean;
    referenceAnswer: boolean;
  };
  activeTheme?: string;
}) {
  return apiPut<SettingsDto>('/settings', params);
}
