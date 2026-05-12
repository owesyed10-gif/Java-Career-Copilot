import { useEffect, useState, useRef } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import { createSseConnection, buildSseUrl } from '../api/sse';
import type { SseConnection } from '../api/sse';
import { generateInterviewReport } from '../api/client';
import { useInterviewStore } from '../store/interviewStore';

export function useReportSSE(sessionId: number) {
  const store = useInterviewStore();
  const queryClient = useQueryClient();
  const [isStreaming, setIsStreaming] = useState(sessionId > 0);
  const connRef = useRef<SseConnection | null>(null);

  useEffect(() => {
    if (!sessionId) return;

    store.resetReportStream();

    const conn = createSseConnection(buildSseUrl(`/interviews/${sessionId}/report/stream`));
    connRef.current = conn;

    conn.once('connected').then(async () => {
      setIsStreaming(true);
      try {
        await generateInterviewReport(sessionId);
        setIsStreaming(false);
        conn.close();
        await queryClient.invalidateQueries({ queryKey: ['interview-report', sessionId] });
      } catch (error) {
        setIsStreaming(false);
        store.setStreamError(error instanceof Error ? error.message : '报告生成失败');
        conn.close();
      }
    });

    const unsubSection = conn.on('report.section', (data) => {
      store.addReportSection(data);
    });

    const unsubState = conn.on('agent.state', (data) => {
      store.setAgentState(data);
    });

    conn.once('done').then(() => {
      setIsStreaming(false);
      conn.close();
      void queryClient.invalidateQueries({ queryKey: ['interview-report', sessionId] });
    });

    conn.once('error').then((data) => {
      setIsStreaming(false);
      store.setStreamError(data.message);
      conn.close();
    });

    return () => {
      unsubSection();
      unsubState();
      conn.close();
    };
  }, [sessionId]); // eslint-disable-line react-hooks/exhaustive-deps

  return { isStreaming };
}
