# Authentication Security Hardening Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Remove sensitive authentication error/code leakage, make email delivery failures truthful, enforce CSRF-safe cookies, and reject inactive accounts.

**Architecture:** Introduce a narrow `EmailCodeSender` boundary with a Brevo production implementation and a test fake. Keep verification-code persistence in `AuthService`, invalidate failed deliveries, restore Spring Security cookie-based CSRF, and centralize frontend CSRF header propagation.

**Tech Stack:** Java 21, Spring Boot MVC/Security/JPA, MockMvc, React/TypeScript, Fetch API.

---

### Task 1: Sanitize API Errors

**Files:**
- Modify: `backend/src/test/java/com/example/careercopilot/AuthContractTest.java`
- Modify: `backend/src/main/java/com/example/careercopilot/common/GlobalExceptionHandler.java`

- [ ] Add MockMvc tests asserting invalid email and unexpected exceptions never expose internal messages.
- [ ] Run focused tests and confirm they fail because current exception messages are returned.
- [ ] Return stable public messages while logging full exceptions server-side.
- [ ] Re-run focused tests and confirm they pass.

### Task 2: Secure Email Delivery

**Files:**
- Create: `backend/src/main/java/com/example/careercopilot/auth/EmailCodeSender.java`
- Create: `backend/src/main/java/com/example/careercopilot/auth/EmailDeliveryException.java`
- Modify: `backend/src/main/java/com/example/careercopilot/auth/BrevoEmailService.java`
- Delete: `backend/src/main/java/com/example/careercopilot/auth/EmailCodeOutbox.java`
- Modify: `backend/src/main/java/com/example/careercopilot/auth/AuthService.java`
- Create: `backend/src/test/java/com/example/careercopilot/support/CapturingEmailCodeSender.java`
- Modify: `backend/src/test/java/com/example/careercopilot/AuthContractTest.java`

- [ ] Add tests for delivery failure response, failed-code invalidation, and absence of plaintext production lookup.
- [ ] Run focused tests and confirm the delivery behavior fails.
- [ ] Replace the outbox with the sender interface, propagate Brevo failures, and consume failed records.
- [ ] Register a primary capturing sender only in test scope.
- [ ] Re-run focused tests and confirm they pass.

### Task 3: Enforce Cookie And CSRF Security

**Files:**
- Modify: `backend/src/main/java/com/example/careercopilot/auth/AuthCookieService.java`
- Modify: `backend/src/main/java/com/example/careercopilot/auth/AuthController.java`
- Modify: `backend/src/main/java/com/example/careercopilot/config/SecurityConfig.java`
- Modify: `backend/src/test/java/com/example/careercopilot/AuthContractTest.java`
- Modify: `backend/src/test/java/com/example/careercopilot/ApiContractTest.java`

- [ ] Add tests for `SameSite=Lax`, CSRF bootstrap, rejection without CSRF, and acceptance with CSRF.
- [ ] Run focused tests and confirm CSRF tests fail while protection is disabled.
- [ ] Write session cookies with `ResponseCookie` and enable `CookieCsrfTokenRepository`.
- [ ] Add `/api/auth/csrf` and update authenticated mutation tests to supply valid CSRF tokens.
- [ ] Re-run backend tests and confirm they pass.

### Task 4: Reject Inactive Accounts

**Files:**
- Modify: `backend/src/test/java/com/example/careercopilot/AuthContractTest.java`
- Modify: `backend/src/main/java/com/example/careercopilot/auth/AuthService.java`

- [ ] Add a test that disables an existing account and attempts a fresh code login.
- [ ] Run the test and confirm it fails because a session is currently issued.
- [ ] Require exact `ACTIVE` status before updating login state or issuing a session.
- [ ] Re-run focused tests and confirm they pass.

### Task 5: Frontend CSRF Propagation

**Files:**
- Modify: `frontend/src/api/http.ts`
- Modify: `frontend/src/api/client.ts`
- Modify: `frontend/src/App.tsx`
- Modify: `frontend/scripts/check-api-wiring.mjs`

- [ ] Extend the wiring check to require CSRF bootstrap and `X-XSRF-TOKEN` propagation.
- [ ] Run the check and confirm it fails against the current client.
- [ ] Add CSRF bootstrap, cookie parsing, and mutation headers; bootstrap before session loading.
- [ ] Run frontend checks and production build.

### Task 6: Full Verification

**Files:**
- Verify all files above.

- [ ] Run `mvn test` and confirm zero failures.
- [ ] Run frontend API/UI checks and `npm run build`.
- [ ] Start or reuse local services and verify login-page validation errors are sanitized in a real browser.
- [ ] Review changed files for plaintext code logging, unsafe cookie attributes, and accidental scope expansion into finding 6.
