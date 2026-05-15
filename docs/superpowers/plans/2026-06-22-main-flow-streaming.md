# Main Flow Streaming Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Deliver real token streaming for interviews and restore the report, plan, knowledge, and learning flows.

**Architecture:** Parse OpenAI-compatible provider SSE in the LLM adapter, forward deltas through the existing `SseSessionManager`, and persist only completed messages. Keep structured evaluation as one final event.

**Tech Stack:** Java 21, Spring Boot 3, RestClient, SSE, React, EventSource, PostgreSQL/pgvector.

---

### Task 1: LLM streaming transport

**Files:** `ChatLlmService.java`, `ChatLlmServiceTest.java`

- [ ] Add a failing test with an OpenAI-compatible `data:` stream.
- [ ] Implement `chatStream(systemPrompt, userPrompt, onDelta)` with `stream=true`.
- [ ] Verify concatenated output and callback ordering.

### Task 2: Interview streaming

**Files:** `QuestionTool.java`, `InterviewAgent.java`, focused tests

- [ ] Add failing tests for incremental `message.delta` events.
- [ ] Stream follow-up/next-question plain text.
- [ ] Persist only the completed assistant message.
- [ ] Verify `evaluation.update`, `message.done`, and `done` ordering.

### Task 3: Browser integration and CSRF

**Files:** `SecurityConfig.java`, `ApiContractTest.java`, frontend SSE/API checks

- [ ] Complete the approved V1 `/api/**` CSRF bypass test and implementation.
- [ ] Build frontend and verify EventSource receives multiple deltas.

### Task 4: Remaining main flows

**Files:** report, learning, knowledge modules and their tests

- [ ] Reproduce each failing API against IDEA services.
- [ ] Fix report-to-plan identifiers and generation state.
- [ ] Fix knowledge upload/reindex/retrieval state consistency.
- [ ] Fix learning-center list/progress/completion contracts.
- [ ] Run backend tests and frontend checks.
