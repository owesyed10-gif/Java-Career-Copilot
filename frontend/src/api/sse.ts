// SSE event type definitions matching backend SseSessionManager event payloads

export interface SseConnectedEvent {
  sessionId: number;
  status: 'CONNECTED';
}

export interface SseMessageDeltaEvent {
  sessionId: number;
  content: string;
}

export interface SseMessageDoneEvent {
  sessionId: number;
  messageId: number;
  role: 'assistant';
}

export interface SseEvaluationUpdateEvent {
  sessionId: number;
  score: number;
  hitPoints: string[];
  missingPoints: string[];
  suggestion: string;
  followUpQuestion?: string;
}

export type AgentState =
  | 'GENERATING_QUESTION'
  | 'WAITING_FOR_ANSWER'
  | 'EVALUATING'
  | 'SUMMARY'
  | 'GENERATING_REPORT';

export interface SseAgentStateEvent {
  sessionId: number;
  state: AgentState;
}

export interface SseRetrievalStartEvent {
  sessionId: number;
  query: string;
}

export interface SseCitationEvent {
  sessionId: number;
  chunkId: number;
  titlePath: string;
}

export interface SseReportSectionEvent {
  sessionId: number;
  section: string;
  content: string;
}

export interface SseDoneEvent {
  sessionId: number;
}

export interface SseErrorEvent {
  sessionId: number;
  message: string;
}

export type SseEventMap = {
  connected: SseConnectedEvent;
  'message.delta': SseMessageDeltaEvent;
  'message.done': SseMessageDoneEvent;
  'evaluation.update': SseEvaluationUpdateEvent;
  'agent.state': SseAgentStateEvent;
  'retrieval.start': SseRetrievalStartEvent;
  citation: SseCitationEvent;
  'report.section': SseReportSectionEvent;
  done: SseDoneEvent;
  error: SseErrorEvent;
};

export type SseEventName = keyof SseEventMap;

type EventHandler<E extends SseEventName> = (data: SseEventMap[E]) => void;

export interface SseConnection {
  once<E extends SseEventName>(event: E): Promise<SseEventMap[E]>;
  on<E extends SseEventName>(event: E, handler: EventHandler<E>): () => void;
  close(): void;
  readonly isClosed: boolean;
}

const API_BASE = import.meta.env.VITE_API_BASE_URL ?? '/api';

export function buildSseUrl(path: string): string {
  return `${API_BASE}${path}`;
}

interface SseConnectionOptions {
  signal?: AbortSignal;
  onReconnecting?: (attempt: number) => void;
  maxRetries?: number;
  retryBaseMs?: number;
}

export function createSseConnection(
  url: string,
  options?: SseConnectionOptions,
): SseConnection {
  const maxRetries = options?.maxRetries ?? 5;
  const retryBaseMs = options?.retryBaseMs ?? 1000;
  let es: EventSource | null = null;
  let closed = false;
  let retryCount = 0;

  const listeners = new Map<string, Set<EventHandler<any>>>();
  const onceResolvers = new Map<string, Array<(data: any) => void>>();

  function ensureListeners(event: string): Set<EventHandler<any>> {
    let set = listeners.get(event);
    if (!set) {
      set = new Set();
      listeners.set(event, set);
    }
    return set;
  }

  function ensureOnceResolvers(event: string): Array<(data: any) => void> {
    let arr = onceResolvers.get(event);
    if (!arr) {
      arr = [];
      onceResolvers.set(event, arr);
    }
    return arr;
  }

  function dispatchEvent(event: string, data: any): void {
    // Notify persistent listeners
    const set = listeners.get(event);
    if (set) {
      for (const handler of set) {
        try { handler(data); } catch { /* swallow */ }
      }
    }
    // Notify one-shot listeners
    const resolvers = onceResolvers.get(event);
    if (resolvers) {
      for (const resolve of resolvers) {
        try { resolve(data); } catch { /* swallow */ }
      }
      onceResolvers.delete(event);
    }
  }

  function createEventSource(): EventSource {
    const source = new EventSource(url);

    source.onopen = () => {
      retryCount = 0;
    };

    // Register event listeners for all known event names
    const eventNames: SseEventName[] = [
      'connected', 'message.delta', 'message.done', 'evaluation.update',
      'agent.state', 'retrieval.start', 'citation', 'report.section', 'done', 'error',
    ];
    for (const name of eventNames) {
      source.addEventListener(name, (e: MessageEvent) => {
        try {
          const data = JSON.parse(e.data);
          dispatchEvent(name, data);
        } catch {
          dispatchEvent(name, e.data);
        }
      });
    }

    // Built-in error handling
    source.onerror = () => {
      if (closed) return;

      retryCount++;
      if (retryCount > maxRetries) {
        dispatchEvent('error', {
          sessionId: 0,
          message: `连接失败，已重试 ${maxRetries} 次`,
        });
        cleanup();
        return;
      }

      options?.onReconnecting?.(retryCount);

      // Close the errored source
      source.close();
      const delay = Math.min(retryBaseMs * Math.pow(2, retryCount - 1), 30000);
      setTimeout(() => {
        if (!closed) {
          es = createEventSource();
        }
      }, delay);
    };

    return source;
  }

  function cleanup(): void {
    closed = true;
    if (es) {
      es.close();
      es = null;
    }
    listeners.clear();
    onceResolvers.clear();
  }

  // Handle abort signal
  if (options?.signal) {
    options.signal.addEventListener('abort', () => {
      cleanup();
    }, { once: true });
  }

  // Establish initial connection
  es = createEventSource();

  return {
    once<E extends SseEventName>(event: E): Promise<SseEventMap[E]> {
      return new Promise<SseEventMap[E]>((resolve) => {
        ensureOnceResolvers(event).push(resolve);
      });
    },

    on<E extends SseEventName>(event: E, handler: EventHandler<E>): () => void {
      const set = ensureListeners(event);
      set.add(handler);
      return () => {
        set.delete(handler);
        if (set.size === 0) listeners.delete(event);
      };
    },

    close(): void {
      cleanup();
    },

    get isClosed(): boolean {
      return closed;
    },
  };
}
