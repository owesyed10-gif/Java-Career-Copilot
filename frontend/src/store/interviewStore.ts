import { create } from 'zustand';
import type {
  SseEvaluationUpdateEvent,
  SseCitationEvent,
  SseAgentStateEvent,
  SseReportSectionEvent,
  AgentState,
} from '../api/sse';

export type StreamStatus = 'idle' | 'connecting' | 'streaming' | 'done' | 'error';

interface InterviewState {
  // --- existing ---
  answer: string;
  setAnswer: (answer: string) => void;

  // --- streaming state ---
  streamStatus: StreamStatus;
  setStreamStatus: (status: StreamStatus) => void;

  streamingMessageContent: string;
  appendDelta: (content: string) => void;

  liveEvaluation: SseEvaluationUpdateEvent | null;
  setLiveEvaluation: (evalData: SseEvaluationUpdateEvent) => void;

  agentState: AgentState | null;
  setAgentState: (state: SseAgentStateEvent) => void;

  citations: SseCitationEvent[];
  addCitation: (citation: SseCitationEvent) => void;

  reportSections: Record<string, string>;
  addReportSection: (section: SseReportSectionEvent) => void;

  streamingMessageId: number | null;
  setStreamingMessageId: (id: number) => void;

  streamError: string | null;
  setStreamError: (error: string | null) => void;

  resetStream: () => void;
  resetReportStream: () => void;
}

const STREAM_INITIAL = {
  streamStatus: 'idle' as StreamStatus,
  streamingMessageContent: '',
  liveEvaluation: null as SseEvaluationUpdateEvent | null,
  agentState: null as AgentState | null,
  citations: [] as SseCitationEvent[],
  streamingMessageId: null as number | null,
  streamError: null as string | null,
};

export const useInterviewStore = create<InterviewState>((set) => ({
  answer: '',
  setAnswer: (answer) => set({ answer }),

  ...STREAM_INITIAL,

  setStreamStatus: (streamStatus) => set({ streamStatus }),

  appendDelta: (content) =>
    set((s) => ({ streamingMessageContent: s.streamingMessageContent + content })),

  setLiveEvaluation: (liveEvaluation) => set({ liveEvaluation }),

  setAgentState: (state) => set({ agentState: state.state }),

  citations: [],
  addCitation: (citation) =>
    set((s) => ({ citations: [...s.citations, citation] })),

  reportSections: {},
  addReportSection: (section) =>
    set((s) => ({
      reportSections: { ...s.reportSections, [section.section]: section.content },
    })),

  setStreamingMessageId: (streamingMessageId) => set({ streamingMessageId }),

  setStreamError: (streamError) => set({ streamError }),

  resetStream: () => set(STREAM_INITIAL),

  resetReportStream: () =>
    set({
      reportSections: {},
      agentState: null,
      streamError: null,
    }),
}));

export function getAgentStateLabel(state: AgentState | null): string {
  const labels: Record<string, string> = {
    GENERATING_QUESTION: 'AI 正在生成问题...',
    WAITING_FOR_ANSWER: '等待你的回答',
    EVALUATING: 'AI 正在评估你的回答...',
    SUMMARY: '正在总结面试结果...',
    GENERATING_REPORT: 'AI 正在生成报告...',
  };
  return labels[state ?? ''] ?? 'AI 处理中...';
}
