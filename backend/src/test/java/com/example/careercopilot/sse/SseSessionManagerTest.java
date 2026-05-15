package com.example.careercopilot.sse;

import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

class SseSessionManagerTest {

    @Test
    void buffersEventsSentBeforeClientConnects() {
        SseSessionManager manager = new SseSessionManager();

        manager.sendAgentState(100L, "EVALUATING");
        manager.sendMessageDelta(100L, "请解释");

        assertEquals(2, manager.bufferedEventCount(100L));
        assertDoesNotThrow(() -> {
            SseEmitter emitter = manager.connect(100L);
            emitter.complete();
        });
        assertEquals(2, manager.bufferedEventCount(100L));
    }

    @Test
    void keepsOnlyRecentBufferedEventsPerSession() {
        SseSessionManager manager = new SseSessionManager();

        for (int i = 0; i < 40; i++) {
            manager.sendMessageDelta(200L, "delta-" + i);
        }

        assertEquals(30, manager.bufferedEventCount(200L));
    }

    @Test
    void errorEventsAreBufferedForReconnect() {
        SseSessionManager manager = new SseSessionManager();

        manager.sendError(300L, "报告生成失败");

        assertEquals(1, manager.bufferedEventCount(300L));
    }
}
