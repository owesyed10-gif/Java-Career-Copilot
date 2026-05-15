# Java Career Copilot Backend

Spring Boot backend for the Java Career Copilot MVP.

## Requirements

- JDK 21
- Maven 3.6+

If the machine has multiple JDKs, point Maven to JDK 21 before running commands:

```powershell
$env:JAVA_HOME='C:\Program Files\Java\jdk-21.0.11'
$env:Path="$env:JAVA_HOME\bin;$env:Path"
```

## Run

```bash
mvn spring-boot:run
```

The API starts on:

```text
http://localhost:8080
```

## Test

```bash
mvn test
```

The current first slice is an in-memory mock implementation that matches `docs/04-api-design.md`.
It is intended for frontend integration before PostgreSQL, pgvector, Spring AI, and Redis are wired in.

## Implemented API Slice

- `POST /api/auth/email-code` - Request email verification code
- `POST /api/auth/login` - Login with email verification code
- `GET /api/auth/me` - Get current user session
- `POST /api/auth/logout` - Logout and invalidate session
- `POST /api/resumes/upload`
- `POST /api/resumes/{id}/analyze`
- `GET /api/resumes/{id}`
- `GET /api/resumes/{id}/deep-dive-questions`
- `POST /api/knowledge/documents/upload`
- `GET /api/knowledge/documents`
- `GET /api/knowledge/documents/{id}/chunks`
- `POST /api/knowledge/documents/{id}/reindex`
- `POST /api/knowledge/retrieval-test`
- `POST /api/interviews`
- `GET /api/interviews/{id}`
- `POST /api/interviews/{id}/answer`
- `GET /api/interviews/{id}/latest-evaluation`
- `POST /api/interviews/{id}/finish`
- `GET /api/interviews/{id}/report`
- `POST /api/learning-plans/generate`
- `GET /api/learning-plans`
- `PATCH /api/learning-plans/{planId}/tasks/{taskId}/complete`

## Email Service (Brevo Integration)

The project supports sending verification codes via **Brevo** (free tier: 300 emails/month).

### Quick Setup

1. Register at [https://www.brevo.com/](https://www.brevo.com/)
2. Get your API Key from Brevo dashboard
3. Copy `.env.example` to `.env` and configure:
   ```bash
   BREVO_ENABLED=true
   BREVO_API_KEY=xkeysib-your-api-key-here
   BREVO_SENDER_EMAIL=noreply@yourdomain.com
   BREVO_SENDER_NAME=Java Career Copilot
   ```
4. Restart the application

For detailed instructions, see [BREVO_SETUP.md](BREVO_SETUP.md).

### Development Mode

By default (`BREVO_ENABLED=false`), verification codes are logged to console:
```
INFO  EmailCodeOutbox - Email verification code generated for test@example.com. Code: 123456
```

## Next Backend Step

Replace the in-memory mock services with:

1. Flyway migrations and PostgreSQL repositories.
2. File storage and document parsing.
3. Chunking and embedding persistence.
4. Real RAG retrieval through pgvector.
5. InterviewAgent orchestration and SSE streaming.
