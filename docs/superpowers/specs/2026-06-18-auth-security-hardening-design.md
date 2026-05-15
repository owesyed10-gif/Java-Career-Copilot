# Authentication Security Hardening Design

## Scope

This change addresses findings 3, 4, 5, 7, and 8 from the authentication verification report. Distributed and proxy-aware rate limiting (finding 6) is explicitly excluded.

## Error Handling

API validation failures return a stable `40001` code and a generic user-facing message. Unexpected failures return `50000` and a generic service error. Internal exception messages and validation object details are logged server-side and are never returned to the browser.

Email delivery failures use a dedicated exception and return a stable `502` response telling the user that delivery failed and they should retry later.

## Email Code Delivery And Secrecy

Email delivery is represented by an `EmailCodeSender` interface. The Brevo implementation sends the message and propagates failures. Production code does not retain plaintext codes in memory and never logs them.

The verification-code record is persisted before delivery. If delivery fails, the record is immediately marked consumed so it cannot be used. Tests replace the sender with a capturing fake bean instead of exposing a production lookup method.

When email delivery is disabled or unavailable, requests fail explicitly instead of falling back to console output.

## Cookie And CSRF Protection

The session cookie is written using `ResponseCookie` with `HttpOnly`, configurable `Secure`, `SameSite=Lax`, root path, and a bounded max age.

Spring Security CSRF protection is enabled with `CookieCsrfTokenRepository`. A public CSRF bootstrap endpoint returns the token and creates the readable `XSRF-TOKEN` cookie. The frontend loads this token before mutating requests and sends it as `X-XSRF-TOKEN`. Authentication bootstrap endpoints for requesting and verifying an email code remain CSRF-exempt because no authenticated state exists yet; logout and all authenticated mutations require CSRF.

## Account Status

Login permits session creation only when the account status is exactly `ACTIVE`. Disabled or locked accounts receive the same generic unauthorized response as invalid credentials, avoiding account-status disclosure.

## Verification

Backend contract tests cover sanitized validation and server errors, failed delivery with unusable codes, absence of production plaintext-code access, CSRF enforcement, cookie attributes, and inactive-account rejection. Existing authentication and API tests are updated to bootstrap CSRF where required. Frontend wiring tests and the production build verify CSRF token propagation.
