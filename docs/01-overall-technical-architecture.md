# 01. 整体技术架构设计

## 架构目标

Java Career Copilot V1 采用前后端分离 + 单体 Spring Boot 架构，重点保证 2~4 周内可落地、可演示、可扩展。

V1 不做微服务，不做多 Agent，不做复杂权限系统。

```text
React Frontend
  -> Spring Boot API
  -> PostgreSQL + pgvector
  -> Redis
  -> Local File Storage / MinIO
  -> LLM Provider
  -> Embedding Model
```

## 前端技术栈

| 类型 | 技术 |
|---|---|
| 框架 | React + TypeScript + Vite |
| 样式 | Tailwind CSS |
| 组件风格 | shadcn/ui 风格组件 |
| 路由 | React Router |
| 状态管理 | Zustand |
| 数据请求 | TanStack Query |
| 图表 | Recharts |
| Markdown 渲染 | react-markdown |
| SSE | EventSource 或 fetch-event-source |

前端重点页面：

- Dashboard
- InterviewRoom
- ResumeAnalysis
- Knowledge Retrieval Test
- InterviewReport
- LearningPlan

## 后端技术栈

| 类型 | 技术 |
|---|---|
| Java 版本 | Java 21 |
| 主框架 | Spring Boot 3 |
| Web | Spring Web MVC |
| 参数校验 | Spring Validation |
| ORM | Spring Data JPA |
| SQL 查询 | JdbcTemplate，用于 pgvector 查询 |
| 数据库迁移 | Flyway |
| 文档解析 | Apache Tika / PDFBox / Apache POI |
| 流式输出 | SseEmitter |
| 构建 | Maven |

后端采用模块化单体：

```text
backend/
  user/
  resume/
  knowledge/
  rag/
  interview/
  agent/
  report/
  learning/
  file/
  config/
```

## AI 技术栈

| 类型 | 技术 |
|---|---|
| AI 框架 | Spring AI |
| LLM 调用 | ChatClient |
| Embedding | Spring AI EmbeddingModel |
| 结构化输出 | JSON Schema / BeanOutputConverter |
| Agent 编排 | 手写 InterviewAgent 状态机 |
| Tool 调用 | Spring Service 级 Tool |

V1 推荐显式编排 Tool 调用，不依赖模型自动规划完整流程，便于调试和稳定演示。

## 数据库与缓存

| 类型 | 技术 | 用途 |
|---|---|---|
| 主数据库 | PostgreSQL 16 | 用户、简历、知识库、面试、报告、学习计划 |
| 向量数据库 | pgvector | 知识库 Chunk 向量检索 |
| 缓存 | Redis | 面试运行态、SSE 状态、临时锁、热数据 |

## 文件存储

V1 推荐本地文件存储：

```text
/data/uploads/resumes
/data/uploads/knowledge
```

文件元数据入库，文件本体存磁盘。Docker Compose 中通过 volume 挂载持久化。

如需演示更完整，可增加 MinIO，但不作为 V1 必需项。

## 部署方式

使用 Docker Compose 本地一键启动：

```text
frontend    React build + nginx
backend     Spring Boot jar
postgres    PostgreSQL + pgvector
redis       Redis
```

核心环境变量：

```text
SPRING_DATASOURCE_URL
SPRING_DATASOURCE_USERNAME
SPRING_DATASOURCE_PASSWORD
SPRING_AI_OPENAI_API_KEY
SPRING_AI_OPENAI_BASE_URL
APP_UPLOAD_DIR
APP_RAG_TOP_K
APP_RAG_CHUNK_SIZE
APP_RAG_CHUNK_OVERLAP
```

## MVP 架构原则

- 先完成业务闭环，再考虑平台化。
- 先保证 RAG、追问、评估、报告稳定，再扩展高级能力。
- 所有 AI 输出都尽量结构化落库。
- 所有 RAG 结果都返回引用来源。
- 面试运行态可存在 Redis，但最终结果必须落 PostgreSQL。
