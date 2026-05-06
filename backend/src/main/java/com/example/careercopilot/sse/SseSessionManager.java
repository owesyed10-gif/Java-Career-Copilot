package com.example.careercopilot.sse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class SseSessionManager {

    private static final Logger log = LoggerFactory.getLogger(SseSessionManager.class);
    private static final long TIMEOUT = 10 * 60 * 1000L;
    private static final int MAX_BUFFERED_EVENTS = 30;

    private final Map<Long, SseEmitter> sessionEmitters = new ConcurrentHashMap<>();
    private final Map<Long, Deque<BufferedEvent>> eventBuffers = new ConcurrentHashMap<>();

    public SseEmitter connect(Long sessionId) {
        SseEmitter emitter = new SseEmitter(TIMEOUT);
        sessionEmitters.put(sessionId, emitter);

        emitter.onCompletion(() -> {
            sessionEmitters.remove(sessionId);
            log.debug("SSE completed for session {}", sessionId);
        });
        emitter.onTimeout(() -> {
            sessionEmitters.remove(sessionId);
            log.debug("SSE timeout for session {}", sessionId);
        });
        emitter.onError(e -> {
            sessionEmitters.remove(sessionId);
            log.debug("SSE error for session {}", sessionId, e);
        });

        sendEvent(emitter, "connected", Map.of("sessionId", sessionId, "status", "CONNECTED"));
        replayBufferedEvents(sessionId, emitter);
        return emitter;
    }

    public void sendMessageDelta(Long sessionId, String content) {
        sendEvent(sessionId, "message.delta", Map.of("sessionId", sessionId, "content", content));
    }

    public void sendMessageDone(Long sessionId, Long messageId, String role) {
        sendEvent(sessionId, "message.done", Map.of("sessionId", sessionId, "messageId", messageId, "role", role));
    }

    public void sendEvaluationUpdate(Long sessionId, int score, java.util.List<String> hitPoints,
                                      java.util.List<String> missingPoints, String suggestion) {
        sendEvent(sessionId, "evaluation.update", Map.of(
            "sessionId", sessionId, "score", score, "hitPoints", hitPoints,
            "missingPoints", missingPoints, "suggestion", suggestion
        ));
    }

    public void sendAgentState(Long sessionId, String state) {
        sendEvent(sessionId, "agent.state", Map.of("sessionId", sessionId, "state", state));
    }

    public void sendRetrievalStart(Long sessionId, String query) {
        sendEvent(sessionId, "retrieval.start", Map.of("sessionId", sessionId, "query", query));
    }

    public void sendCitation(Long sessionId, Long chunkId, String titlePath) {
        sendEvent(sessionId, "citation", Map.of("sessionId", sessionId, "chunkId", chunkId, "titlePath", titlePath));
    }

    public void sendReportSection(Long sessionId, String section, String content) {
        sendEvent(sessionId, "report.section", Map.of("sessionId", sessionId, "section", section, "content", content));
    }

    public void sendDone(Long sessionId) {
        sendEvent(sessionId, "done", Map.of("sessionId", sessionId));
    }

    public void sendError(Long sessionId, String message) {
        sendEvent(sessionId, "error", Map.of("sessionId", sessionId, "message", message));
        SseEmitter emitter = sessionEmitters.remove(sessionId);
        if (emitter != null) {
            emitter.complete();
        }
    }

    public boolean cancel(Long sessionId) {
        sendEvent(sessionId, "error", Map.of("sessionId", sessionId, "message", "stream cancelled"));
        SseEmitter emitter = sessionEmitters.remove(sessionId);
        if (emitter != null) {
            emitter.complete();
            return true;
        }
        return false;
    }

    private void sendEvent(Long sessionId, String event, Object data) {
        bufferEvent(sessionId, event, data);
        SseEmitter emitter = sessionEmitters.get(sessionId);
        if (emitter != null) {
            sendEvent(emitter, event, data);
        }
    }

    private void bufferEvent(Long sessionId, String event, Object data) {
        if ("connected".equals(event)) {
            return;
        }
        Deque<BufferedEvent> buffer = eventBuffers.computeIfAbsent(sessionId, ignored -> new ArrayDeque<>());
        synchronized (buffer) {
            buffer.addLast(new BufferedEvent(event, data));
            while (buffer.size() > MAX_BUFFERED_EVENTS) {
                buffer.removeFirst();
            }
        }
    }

    private void replayBufferedEvents(Long sessionId, SseEmitter emitter) {
        Deque<BufferedEvent> buffer = eventBuffers.get(sessionId);
        if (buffer == null) {
            return;
        }
        List<BufferedEvent> snapshot;
        synchronized (buffer) {
            snapshot = List.copyOf(buffer);
        }
        for (BufferedEvent bufferedEvent : snapshot) {
            sendEvent(emitter, bufferedEvent.event(), bufferedEvent.data());
        }
    }

    private void sendEvent(SseEmitter emitter, String event, Object data) {
        try {
            emitter.send(SseEmitter.event().name(event).data(data));
        } catch (IOException e) {
            log.debug("Failed to send SSE event {}: {}", event, e.getMessage());
        }
    }

    int bufferedEventCount(Long sessionId) {
        Deque<BufferedEvent> buffer = eventBuffers.get(sessionId);
        return buffer == null ? 0 : buffer.size();
    }

    private record BufferedEvent(String event, Object data) {}
}
