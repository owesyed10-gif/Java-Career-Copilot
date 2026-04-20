# Java Career Copilot

Java Career Copilot 是面向 Java 开发者的 AI 成长平台，包含邮箱登录、简历结构化分析、pgvector 知识库、动态面试、回答评估、报告和学习计划。

## 本地开发

后端要求 Java 21、Maven 3.9+、PostgreSQL 16 和 pgvector。Flyway 默认关闭，数据库需要预先执行：

```text
backend/src/main/resources/db/migration/V1__init_schema.sql
```

在 IDEA 后端运行配置中设置 `SPRING_PROFILES_ACTIVE=dev`，并按 `backend/.env.example` 配置数据库、163 SMTP 和模型参数。前端启动：

```powershell
npm install
npm run dev
```

默认前端地址为 `http://localhost:5173`，Vite 将 `/api` 代理到 `http://localhost:8080`。

## 模型配置

聊天模型使用 OpenAI-compatible Chat Completions API：

```text
LLM_API_KEY
LLM_API_BASE_URL
LLM_MODEL
LLM_CHAT_COMPLETIONS_PATH
```

Embedding 使用 OpenAI-compatible `/v1/embeddings`：

```text
OPENAI_EMBEDDING_ENABLED=true
OPENAI_API_KEY
OPENAI_API_BASE_URL
OPENAI_EMBEDDING_MODEL=text-embedding-3-small
OPENAI_EMBEDDING_DIMENSION=1536
```

未启用真实 Embedding 时会使用确定性占位向量，只适合接口演示，不具备语义检索质量。

## Docker Compose

复制 `.env.example` 为 `.env` 并填写 `POSTGRES_PASSWORD`，然后执行：

```powershell
docker compose up --build
```

访问 `http://localhost:8088`。Compose 只在 PostgreSQL 数据卷首次创建时执行 V1 SQL，Flyway 仍然关闭。

## 验证

```powershell
cd backend
mvn test

cd ../frontend
npm run test:api-wiring
npm run test:ui-behavior
npm run build
```
