export type InterviewType =
  | 'JAVA_BASIC'
  | 'JUC'
  | 'JVM'
  | 'MYSQL'
  | 'REDIS'
  | 'MQ'
  | 'PROJECT_DEEP_DIVE'
  | 'SYSTEM_DESIGN';

export interface InterviewSession {
  id: string;
  title: string;
  type: InterviewType;
  status: 'CREATED' | 'RUNNING' | 'FINISHED';
  totalScore?: number;
  createdAt: string;
}

export interface InterviewMessage {
  id: string;
  role: 'assistant' | 'user' | 'system';
  content: string;
  createdAt: string;
}

export interface EvaluationResult {
  score: number;
  hitPoints: string[];
  missingPoints: string[];
  wrongPoints: string[];
  suggestion: string;
  followUpNeeded: boolean;
  followUpQuestion?: string;
}

export interface KnowledgeDocument {
  id: string;
  title: string;
  category: string;
  chunkCount: number;
  status: 'PENDING' | 'PROCESSING' | 'READY' | 'FAILED';
  createdAt: string;
}

export interface KnowledgeChunk {
  id: string;
  documentId: string;
  titlePath: string;
  content: string;
  category: string;
  tags: string[];
  score?: number;
}
