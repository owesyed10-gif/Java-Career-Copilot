# Main Flow Streaming Design

## Scope

Implement real token streaming for interview questions first. Evaluation remains a final structured event. Then repair report, learning-plan, knowledge-base, and learning-center API flows.

## Data Flow

1. Frontend opens `GET /api/interviews/{id}/stream` before submitting an answer.
2. `/answer` persists the user message and runs evaluation.
3. Evaluation is emitted once as `evaluation.update`.
4. Follow-up or next-question generation calls the provider with `stream=true`.
5. Each provider delta is forwarded as `message.delta`; the complete text is persisted after `[DONE]`.
6. `message.done` and `done` close the logical operation.

## Boundaries

- LLM transport parses OpenAI-compatible SSE and exposes a delta callback.
- Question generation owns plain-text prompts suitable for streaming.
- InterviewAgent owns persistence and domain events.
- Partial model output is never persisted.
- Structured evaluation JSON is not rendered until parsing succeeds.

## Error Handling

Provider errors emit an SSE `error` event and fail the HTTP operation. Empty streams and malformed chunks are rejected. Template fallback remains available only before any delta has been emitted.

## Verification

Unit-test SSE parsing and Agent delta forwarding. Run backend contract tests, frontend API wiring/build, then exercise the live IDEA services.
