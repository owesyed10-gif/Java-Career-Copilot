import { useCallback, useRef } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import { createSseConnection, buildSseUrl } from '../api/sse';
import type { SseConnection } from '../api/sse';
import { cancelInterviewStream, submitInterviewAnswer } from '../api/client';
import { useInterviewStore } from '../store/interviewStore';

export function useInterviewSSE(sessionId: number) {
  const store = useInterviewStore();
  const queryClient = useQueryClient();
  const connRef = useRef<SseConnection | null>(null);

  const closeConnection = useCallback(() => {
    if (connRef.current) {
      connRef.current.close();
      connRef.current = null;
    }
  }, []);

  const cancelStreaming = useCallback(() => {
    void cancelInterviewStream(sessionId).catch(() => undefined);
    closeConnection();
    store.resetStream();
  }, [sessionId, closeConnection, store]);

  const startStreaming = useCallback(
    async (answerText: string, messageId: number) => {
      store.resetStream();
      store.setStreamStatus('connecting');

      const conn = createSseConnection(buildSseUrl(`/interviews/${sessionId}/stream`));
      connRef.current = conn;

      try {
        // Wait for connected event (with 5s timeout)
        await Promise.race([
          conn.once('connected'),
          new Promise<never>((_, reject) =>
            setTimeout(() => reject(new Error('SSE 连接超时，请重试')), 5000),
          ),
        ]);

        // Register ALL listeners BEFORE posting the answer.
        // The backend emits events during answer processing, so listeners must be in place first.
        const unsubMessage = conn.on('message.delta', (data) => {
          store.appendDelta(data.content);
        });

        const unsubEval = conn.on('evaluation.update', (data) => {
          store.setLiveEvaluation(data);
        });

        const unsubState = conn.on('agent.state', (data) => {
          store.setAgentState(data);
        });

        const unsubCitation = conn.on('citation', (data) => {
          store.addCitation(data);
        });

        const unsubMessageDone = conn.on('message.done', (data) => {
          store.setStreamingMessageId(data.messageId);
        });

        // Set up the completion race before posting
        const completionPromise = Promise.race([
          conn.once('done'),
          conn.once('error'),
        ]);

        store.setStreamStatus('streaming');

        // Now POST the answer — backend pushes events through the open SSE channel
        await submitInterviewAnswer(sessionId, messageId, answerText);

        // Wait for done or error
        const result = await completionPromise;

        // Cleanup all listeners
        unsubMessage();
        unsubEval();
        unsubState();
        unsubCitation();
        unsubMessageDone();

        if ('message' in result) {
          store.setStreamStatus('error');
          store.setStreamError(result.message);
        } else {
          store.setStreamStatus('done');
          // Refetch interview to get the persisted messages
          void queryClient.invalidateQueries({ queryKey: ['interview', sessionId] });
        }
      } catch (e) {
        store.setStreamStatus('error');
        store.setStreamError(e instanceof Error ? e.message : '连接失败，请重试');
        await Promise.all([
          queryClient.invalidateQueries({ queryKey: ['interview', sessionId] }),
          queryClient.invalidateQueries({ queryKey: ['interview-evaluation', sessionId] }),
        ]);
      } finally {
        closeConnection();
      }
    },
    [sessionId, store, queryClient, closeConnection],
  );

  return { startStreaming, cancelStreaming };
}
