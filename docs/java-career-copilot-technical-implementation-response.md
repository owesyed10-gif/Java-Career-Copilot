# Java Career Copilot 技术实现方案响应文档

> 文档用途：基于 PRD、UI Spec 和 UI 参考图，为 Java Career Copilot V1 MVP 提供可落地的技术实现方案。  
> 项目定位：面向 Java 开发者的 AI 成长与面试训练平台。  
> 架构约束：V1 使用单体 Spring Boot 架构、单 InterviewAgent + 多 Tool，不做微服务、不做多 Agent、不做复杂权限系统。  
> 交付目标：2~4 周内完成可演示 MVP。

---

## 1. 整体技术架构设计

### 1.1 架构总览

Java Career Copilot V1 采用前后端分离架构：

```text
React Frontend
  -> Spring Boot API
  -> PostgreSQL + pgvector
  -> Redis
  -> Local File Storage / MinIO
  -> LLM Provider
  -> Embedding Model
```

V1 所有业务逻辑集中在一个 Spring Boot 单体应用中，通过模块化包结构隔离边界。

### 1.2 前端技术栈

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

前端风格以 UI Spec 和参考图为准：深色/浅色均可支持，但 MVP 优先实现类似参考图的专业 AI 工作台界面。

### 1.3 后端技术栈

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

### 1.4 AI 技术栈

| 类型 | 技术 |
|---|---|
| AI 框架 | Spring AI |
| LLM 调用 | ChatClient |
| Embedding | Spring AI EmbeddingModel |
| 结构化输出 | JSON Schema / BeanOutputConverter |
| Agent 编排 | 手写 InterviewAgent 状态机 |
| Tool 调用 | Spring Service 级 Tool，不依赖复杂多 Agent 框架 |

V1 重点是稳定可控，所以 InterviewAgent 显式调用 Tool，而不是依赖模型自动规划全部流程。

### 1.5 数据库与缓存

| 类型 | 技术 | 用途 |
|---|---|---|
| 主数据库 | PostgreSQL 16 | 用户、简历、知识库、面试、报告、学习计划 |
| 向量数据库 | pgvector | 知识库 Chunk 向量检索 |
| 缓存 | Redis | 面试运行态、SSE 状态、临时锁、热数据 |

### 1.6 文件存储

V1 推荐本地文件存储：

```text
/data/uploads/resumes
/data/uploads/knowledge
```

文件元数据入库，文件本体存磁盘。Docker Compose 中通过 volume 挂载持久化。

如需演示更完整，可增加 MinIO，但不作为 V1 必需项。

### 1.7 部署方式

使用 Docker Compose 本地一键启动：

```text
frontend    React build + nginx
backend     Spring Boot jar
postgres    PostgreSQL + pgvector
redis       Redis
```

环境变量：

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

---

## 2. 模块拆分

### 2.1 前端模块

| 模块 | 页面/组件 | 优先级 |
|---|---|---|
| Layout | AppShell、TopBar、Sidebar、PageHeader | P0 |
| Dashboard | 能力评分、雷达图、今日任务、最近面试 | P0 |
| Interview | InterviewCreate、InterviewRoom、InterviewHistory、InterviewReport | P0 |
| Resume | ResumeUpload、ResumeAnalysis、ResumeRisk | P0 |
| ProjectDeepDive | ProjectList、ProjectProfile、ProjectTraining | P1 |
| Knowledge | DocumentList、ChunkViewer、RetrievalTest | P0 |
| Learning | LearningPlan、TodayTasks | P1 |
| Growth | AbilityRadar、TrendChart、SkillMap | P1 |
| Settings | 模型配置、RAG 参数、主题设置 | P2 |

MVP 前端必须优先完成：

```text
Dashboard
InterviewRoom
ResumeAnalysis
Knowledge Retrieval Test
InterviewReport
LearningPlan
```

### 2.2 后端业务模块

| 模块 | 职责 |
|---|---|
| UserModule | V1 简单用户模型，默认 demo 用户 |
| ResumeModule | 简历上传、文本提取、简历画像、项目提取、风险点生成 |
| KnowledgeModule | 文档上传、解析、切片、向量化、检索测试 |
| InterviewModule | 面试会话、消息、回答、评估、结束面试 |
| ReportModule | 面试报告生成与查询 |
| LearningModule | 学习计划生成、任务完成 |
| FileModule | 文件保存、文件下载、文件类型校验 |
| SseModule | 面试问题、回答分析、报告生成流式输出 |
| ConfigModule | 模型参数、RAG 参数配置 |

### 2.3 AI/RAG 模块

| 模块 | 职责 |
|---|---|
| DocumentParser | PDF/DOCX/MD/TXT 文本提取 |
| TextCleaner | 去除多余空白、页眉页脚、乱码片段 |
| ChunkService | 标题路径切片、overlap、metadata 生成 |
| EmbeddingService | 调用 EmbeddingModel 生成向量 |
| VectorStoreRepository | pgvector 写入与相似度查询 |
| RagService | query rewrite、metadata filter、TopK 召回、上下文组装 |
| PromptService | 管理简历解析、提问、评估、报告、计划 prompt |

### 2.4 Agent 模块

| 模块 | 职责 |
|---|---|
| InterviewAgent | 控制面试状态机，统一调度 Tool |
| ResumeTool | 读取或生成 Resume Profile |
| RAGSearchTool | 按问题、方向、难度检索知识库 |
| QuestionTool | 生成主问题和追问 |
| EvaluationTool | 评估用户回答并决定是否追问 |
| ReportTool | 汇总消息和评估，生成结构化报告 |
| LearningPlanTool | 根据报告薄弱点生成学习计划 |

---

## 3. 数据库设计

### 3.1 通用约定

- 主键统一使用 `bigserial`。
- 时间字段统一使用 `timestamp`。
- AI 结构化结果使用 `jsonb`。
- pgvector 维度根据 embedding 模型设置，示例使用 `vector(1536)`。

### 3.2 用户表：user_profile

```sql
create table user_profile (
  id bigserial primary key,
  nickname varchar(64) not null,
  target_role varchar(128),
  experience_years int,
  avatar_url varchar(512),
  created_at timestamp not null default now(),
  updated_at timestamp not null default now()
);
```

### 3.3 简历表：resume

```sql
create table resume (
  id bigserial primary key,
  user_id bigint not null references user_profile(id),
  file_name varchar(255) not null,
  file_url varchar(512) not null,
  file_type varchar(32) not null,
  parse_status varchar(32) not null,
  raw_text text,
  profile_json jsonb,
  risk_json jsonb,
  created_at timestamp not null default now(),
  updated_at timestamp not null default now()
);
```

### 3.4 简历项目表：resume_project

```sql
create table resume_project (
  id bigserial primary key,
  resume_id bigint not null references resume(id),
  name varchar(255) not null,
  role_desc text,
  business_desc text,
  tech_stack jsonb,
  keywords jsonb,
  risk_points jsonb,
  deep_dive_questions jsonb,
  created_at timestamp not null default now()
);
```

### 3.5 知识库文档表：knowledge_document

```sql
create table knowledge_document (
  id bigserial primary key,
  user_id bigint references user_profile(id),
  title varchar(255) not null,
  category varchar(64) not null,
  source_type varchar(32) not null,
  file_url varchar(512),
  file_type varchar(32),
  status varchar(32) not null,
  chunk_count int not null default 0,
  error_message text,
  created_at timestamp not null default now(),
  updated_at timestamp not null default now()
);
```

### 3.6 知识库 Chunk 表：knowledge_chunk

```sql
create extension if not exists vector;

create table knowledge_chunk (
  id bigserial primary key,
  document_id bigint not null references knowledge_document(id),
  chunk_index int not null,
  title_path varchar(512),
  chunk_text text not null,
  embedding vector(1536),
  category varchar(64),
  topic varchar(128),
  difficulty varchar(32),
  tags jsonb,
  metadata jsonb,
  token_count int,
  created_at timestamp not null default now()
);

create index idx_knowledge_chunk_document on knowledge_chunk(document_id);
create index idx_knowledge_chunk_category on knowledge_chunk(category);
create index idx_knowledge_chunk_embedding on knowledge_chunk
using ivfflat (embedding vector_cosine_ops) with (lists = 100);
```

### 3.7 面试会话表：interview_session

```sql
create table interview_session (
  id bigserial primary key,
  user_id bigint not null references user_profile(id),
  resume_id bigint references resume(id),
  title varchar(255) not null,
  interview_type varchar(64) not null,
  difficulty varchar(32) not null,
  status varchar(32) not null,
  current_state varchar(32) not null,
  current_question_no int not null default 0,
  max_question_count int not null default 10,
  total_score int,
  config_json jsonb,
  started_at timestamp,
  finished_at timestamp,
  created_at timestamp not null default now(),
  updated_at timestamp not null default now()
);
```

### 3.8 面试消息表：interview_message

```sql
create table interview_message (
  id bigserial primary key,
  session_id bigint not null references interview_session(id),
  role varchar(32) not null,
  message_type varchar(32) not null,
  content text not null,
  question_no int,
  parent_message_id bigint,
  metadata jsonb,
  created_at timestamp not null default now()
);

create index idx_interview_message_session on interview_message(session_id, created_at);
```

### 3.9 回答评估表：answer_evaluation

```sql
create table answer_evaluation (
  id bigserial primary key,
  session_id bigint not null references interview_session(id),
  message_id bigint not null references interview_message(id),
  question_no int not null,
  score int not null,
  level varchar(32),
  hit_points jsonb,
  missing_points jsonb,
  wrong_points jsonb,
  suggestion text,
  follow_up_needed boolean not null default false,
  follow_up_question text,
  evidence_chunks jsonb,
  created_at timestamp not null default now()
);
```

### 3.10 面试报告表：interview_report

```sql
create table interview_report (
  id bigserial primary key,
  session_id bigint not null references interview_session(id),
  total_score int not null,
  summary text,
  module_scores jsonb,
  weakness_points jsonb,
  question_reviews jsonb,
  recommended_topics jsonb,
  report_json jsonb,
  created_at timestamp not null default now()
);
```

### 3.11 学习计划表：learning_plan

```sql
create table learning_plan (
  id bigserial primary key,
  user_id bigint not null references user_profile(id),
  source_report_id bigint references interview_report(id),
  title varchar(255) not null,
  plan_type varchar(32) not null,
  days int not null,
  status varchar(32) not null,
  plan_json jsonb not null,
  created_at timestamp not null default now(),
  updated_at timestamp not null default now()
);
```

### 3.12 Agent 调用日志表：agent_tool_call_log

```sql
create table agent_tool_call_log (
  id bigserial primary key,
  session_id bigint references interview_session(id),
  agent_name varchar(64) not null,
  tool_name varchar(64) not null,
  input_json jsonb,
  output_json jsonb,
  status varchar(32) not null,
  error_message text,
  latency_ms bigint,
  model_name varchar(128),
  token_usage jsonb,
  created_at timestamp not null default now()
);
```

---

## 4. API 接口设计

### 4.1 通用响应结构

```json
{
  "code": 0,
  "message": "ok",
  "data": {}
}
```

### 4.2 简历上传与解析

```http
POST /api/resumes/upload
Content-Type: multipart/form-data
```

请求字段：

| 字段 | 类型 | 说明 |
|---|---|---|
| file | file | PDF/DOCX/MD/TXT 简历文件 |

响应：

```json
{
  "resumeId": 1,
  "fileName": "resume.pdf",
  "status": "UPLOADED"
}
```

```http
POST /api/resumes/{id}/analyze
```

响应：

```json
{
  "resumeId": 1,
  "status": "PARSED",
  "profile": {
    "experienceYears": 4,
    "targetRole": "Java后端研发工程师",
    "skills": ["Java", "Spring Boot", "Redis", "Kafka"]
  },
  "projects": []
}
```

其他接口：

```http
GET /api/resumes/{id}
GET /api/resumes/{id}/deep-dive-questions
```

### 4.3 知识库文档上传

```http
POST /api/knowledge/documents/upload
Content-Type: multipart/form-data
```

请求字段：

| 字段 | 类型 | 说明 |
|---|---|---|
| file | file | 知识库文档 |
| category | string | Java/JUC/JVM/MySQL/Redis/MQ |
| sourceType | string | UPLOAD/BUILT_IN |

响应：

```json
{
  "documentId": 10,
  "status": "PROCESSING"
}
```

其他接口：

```http
GET /api/knowledge/documents
GET /api/knowledge/documents/{id}/chunks
POST /api/knowledge/documents/{id}/reindex
```

### 4.4 知识库检索测试

```http
POST /api/knowledge/retrieval-test
```

请求：

```json
{
  "query": "Redis缓存击穿怎么解决？",
  "category": "Redis",
  "topK": 5
}
```

响应：

```json
{
  "query": "Redis缓存击穿怎么解决？",
  "results": [
    {
      "chunkId": 1,
      "score": 0.89,
      "titlePath": "Redis > 缓存问题 > 缓存击穿",
      "contentPreview": "缓存击穿是指热点 key 失效后...",
      "metadata": {
        "difficulty": "middle",
        "tags": ["缓存", "互斥锁", "逻辑过期"]
      }
    }
  ]
}
```

### 4.5 创建面试会话

```http
POST /api/interviews
```

请求：

```json
{
  "resumeId": 1,
  "interviewType": "REDIS",
  "difficulty": "MIDDLE",
  "maxQuestionCount": 10,
  "useResume": true
}
```

响应：

```json
{
  "sessionId": 100,
  "status": "RUNNING",
  "streamUrl": "/api/interviews/100/stream"
}
```

### 4.6 发送回答

```http
POST /api/interviews/{id}/answer
```

请求：

```json
{
  "messageId": 2001,
  "content": "HashMap 是数组加链表，JDK8 后还有红黑树..."
}
```

响应：

```json
{
  "accepted": true,
  "streamUrl": "/api/interviews/100/stream"
}
```

### 4.7 获取实时评估

```http
GET /api/interviews/{id}/latest-evaluation
```

响应：

```json
{
  "score": 72,
  "hitPoints": ["数组", "链表", "红黑树"],
  "missingPoints": ["扩容机制", "线程安全"],
  "wrongPoints": [],
  "suggestion": "回答覆盖了基本结构，但缺少扩容和并发安全说明。",
  "followUpNeeded": true,
  "followUpQuestion": "HashMap 为什么线程不安全？"
}
```

### 4.8 结束面试

```http
POST /api/interviews/{id}/finish
```

响应：

```json
{
  "sessionId": 100,
  "status": "SUMMARY",
  "streamUrl": "/api/interviews/100/report/stream"
}
```

### 4.9 获取面试报告

```http
GET /api/interviews/{id}/report
```

响应：

```json
{
  "totalScore": 78,
  "summary": "整体达到中级水平，但 JVM 和并发深度不足。",
  "moduleScores": {},
  "weaknessPoints": [],
  "questionReviews": []
}
```

### 4.10 生成学习计划

```http
POST /api/learning-plans/generate
```

请求：

```json
{
  "reportId": 300,
  "planType": "SEVEN_DAYS"
}
```

响应：

```json
{
  "planId": 400,
  "title": "7天JVM冲刺计划",
  "days": []
}
```

---

## 5. Agent 设计

### 5.1 V1 架构

V1 使用：

```text
InterviewAgent + ResumeTool + RAGSearchTool + QuestionTool + EvaluationTool + ReportTool + LearningPlanTool
```

不做多 Agent。原因：

- 面试流程是单一连续上下文。
- 决策权集中更容易调试。
- 状态同步复杂度低。
- 更适合 2~4 周 MVP。

### 5.2 InterviewAgent 状态机

状态：

```text
INIT
RESUME_ANALYSIS
QUESTIONING
ANSWERING
EVALUATING
FOLLOW_UP
SUMMARY
FINISHED
```

状态转移：

| 当前状态 | 触发 | 下一状态 |
|---|---|---|
| INIT | 创建会话 | RESUME_ANALYSIS 或 QUESTIONING |
| RESUME_ANALYSIS | ResumeTool 完成 | QUESTIONING |
| QUESTIONING | QuestionTool 生成问题 | ANSWERING |
| ANSWERING | 用户提交回答 | EVALUATING |
| EVALUATING | 需要追问 | FOLLOW_UP |
| FOLLOW_UP | 追问生成完成 | ANSWERING |
| EVALUATING | 不需追问且未结束 | QUESTIONING |
| EVALUATING | 达到题数 | SUMMARY |
| SUMMARY | ReportTool 完成 | FINISHED |

### 5.3 ResumeTool

输入：

```json
{
  "resumeId": 1
}
```

输出：

```json
{
  "skills": ["Java", "Spring Boot", "Redis"],
  "projects": [],
  "riskPoints": [],
  "deepDiveQuestions": []
}
```

职责：

- 提取技术栈。
- 提取项目经历。
- 生成项目风险点。
- 生成可追问点。

### 5.4 RAGSearchTool

输入：

```json
{
  "query": "HashMap底层结构",
  "category": "Java",
  "difficulty": "MIDDLE",
  "topK": 5
}
```

输出：

```json
{
  "chunks": [],
  "citations": []
}
```

职责：

- 生成 query embedding。
- 使用 pgvector TopK 检索。
- 执行 category/topic/difficulty 过滤。
- 返回引用来源。

### 5.5 QuestionTool

输入：

```json
{
  "interviewType": "JAVA_BASIC",
  "difficulty": "MIDDLE",
  "resumeProfile": {},
  "ragContext": []
}
```

输出：

```json
{
  "question": "请介绍一下 HashMap 的底层结构。",
  "expectedPoints": ["数组", "链表", "红黑树", "扩容机制"],
  "citations": []
}
```

职责：

- 生成主问题。
- 生成追问。
- 保留参考知识来源。

### 5.6 EvaluationTool

输入：

```json
{
  "question": "HashMap底层结构是什么？",
  "answer": "数组加链表。",
  "expectedPoints": [],
  "ragContext": []
}
```

输出：

```json
{
  "score": 45,
  "level": "weak",
  "hitPoints": ["数组", "链表"],
  "missingPoints": ["红黑树", "扩容机制"],
  "wrongPoints": [],
  "suggestion": "回答过短，缺少 JDK8 后结构变化。",
  "followUpNeeded": true,
  "followUpQuestion": "JDK8 中 HashMap 什么时候会树化？",
  "evidenceChunks": []
}
```

评分权重：

| 维度 | 权重 |
|---|---:|
| 准确性 | 35% |
| 完整性 | 25% |
| 深度 | 20% |
| 项目结合 | 15% |
| 表达结构 | 5% |

### 5.7 ReportTool

输入：

```json
{
  "sessionId": 100,
  "messages": [],
  "evaluations": []
}
```

输出：

```json
{
  "totalScore": 78,
  "moduleScores": {},
  "weaknessPoints": [],
  "questionReviews": [],
  "nextSuggestions": []
}
```

职责：

- 汇总逐题评估。
- 计算总分和模块分。
- 输出薄弱点 TopN。
- 推荐下一次训练方向。

### 5.8 LearningPlanTool

输入：

```json
{
  "reportId": 300,
  "planType": "SEVEN_DAYS",
  "weaknessPoints": []
}
```

输出：

```json
{
  "title": "7天Redis冲刺计划",
  "days": [
    {
      "day": 1,
      "topic": "缓存击穿",
      "tasks": [],
      "recommendedChunks": []
    }
  ]
}
```

---

## 6. RAG 设计

### 6.1 文档解析

| 文件类型 | 解析方案 |
|---|---|
| PDF | PDFBox |
| DOCX | Apache POI 或 Apache Tika |
| Markdown | 直接读取并按标题解析 |
| TXT | 直接读取 UTF-8 |

解析后统一生成：

```json
{
  "title": "Redis核心知识.md",
  "text": "...",
  "metadata": {
    "fileType": "md",
    "category": "Redis"
  }
}
```

### 6.2 Chunk 切片策略

V1 策略：

```text
优先按 Markdown 标题切分
chunkSize: 500~800 中文字
overlap: 100~150 中文字
保留 titlePath
metadata: category/topic/difficulty/tags/source/pageNo
```

示例 metadata：

```json
{
  "category": "Redis",
  "topic": "缓存击穿",
  "difficulty": "middle",
  "source": "用户上传文档",
  "tags": ["缓存", "互斥锁", "逻辑过期"],
  "questionType": "scenario"
}
```

### 6.3 Embedding 生成

流程：

```text
DocumentUpload
  -> parse text
  -> clean text
  -> split chunks
  -> embeddingModel.embed(chunkText)
  -> insert knowledge_chunk
```

异常处理：

- 单个 chunk embedding 失败，记录失败原因。
- 文档状态置为 `FAILED` 或 `PARTIAL_READY`。
- 前端展示失败原因。

### 6.4 pgvector 存储

核心字段：

```sql
embedding vector(1536)
```

向量查询：

```sql
select id,
       document_id,
       title_path,
       chunk_text,
       metadata,
       1 - (embedding <=> :queryEmbedding) as score
from knowledge_chunk
where (:category is null or category = :category)
order by embedding <=> :queryEmbedding
limit :topK;
```

### 6.5 TopK 召回

| 场景 | topK |
|---|---:|
| 检索测试 | 用户可配置，默认 5 |
| 生成问题 | 5 |
| 评估回答 | 6~8 |
| 生成报告 | 按薄弱点分别检索 3 条 |
| 学习计划 | 每个学习主题检索 3 条 |

### 6.6 Metadata 过滤

支持过滤项：

```text
category
topic
difficulty
tags
source_type
document_id
```

V1 必做：

- category 过滤。
- difficulty 过滤。
- document_id 过滤。

### 6.7 引用来源返回

所有 RAG 结果返回 citation：

```json
{
  "citations": [
    {
      "chunkId": 12,
      "documentTitle": "Redis核心知识.md",
      "titlePath": "Redis > 缓存问题 > 缓存击穿",
      "score": 0.89
    }
  ]
}
```

防幻觉规则：

- 题目生成时带 expectedPoints。
- 评估结果必须返回 evidenceChunks。
- 报告中区分知识库依据和模型建议。
- 无召回结果时标记 `lowConfidence=true`。

---

## 7. SSE 流式输出设计

### 7.1 通用事件格式

```text
event: message.delta
data: {"sessionId":100,"content":"HashMap"}

event: evaluation.update
data: {"score":72,"hitPoints":["数组"],"missingPoints":["红黑树"]}

event: citation
data: {"chunkId":12,"titlePath":"Java > HashMap"}

event: done
data: {"status":"WAITING_USER"}
```

### 7.2 面试问题流式输出

接口：

```http
GET /api/interviews/{id}/stream
```

事件顺序：

```text
agent.state
retrieval.start
citation
message.delta
message.delta
message.done
agent.state
done
```

前端表现：

- AI 问题逐字出现。
- 输入框禁用。
- 右上角显示“AI 正在思考”。
- 输出结束后进入 waiting_user。

### 7.3 回答分析流式输出

事件顺序：

```text
answer.accepted
evaluation.start
evaluation.update
followup.delta 或 next_question.delta
done
```

前端表现：

- 右侧 LiveEvaluationPanel 先显示分析中。
- 收到 evaluation.update 后更新分数、命中点、遗漏点。
- 如果需要追问，中间对话区流式显示追问。
- 如果不需要追问，流式显示下一题。

### 7.4 报告生成流式输出

接口：

```http
GET /api/interviews/{id}/report/stream
```

事件顺序：

```text
report.start
report.section.summary
report.section.module_scores
report.section.question_reviews
report.section.weakness
report.done
```

前端表现：

- 报告分区逐步出现。
- 生成结束后展示“生成学习计划”按钮。

### 7.5 取消流式输出

```http
POST /api/interviews/{id}/stream/cancel
```

后端通过 Redis 或内存 Map 记录 cancel flag。V1 单机部署时可先使用内存 Map。

---

## 8. 开发阶段规划

### Phase 1：前端静态页面 + Mock 数据

周期：3~5 天。

目标：

- 建立产品第一印象。
- 核心页面可点击演示。
- 在后端未完成前通过 mock 数据模拟完整体验。

任务：

```text
1. 搭建 Vite + React + TypeScript + Tailwind
2. 实现 AppShell、Sidebar、TopBar
3. 实现 Dashboard
4. 实现 InterviewCreate、InterviewRoom、InterviewReport
5. 实现 ResumeUpload、ResumeAnalysis
6. 实现 Knowledge DocumentList、RetrievalTest
7. 实现 LearningPlan
8. 实现 mock SSE 逐字输出
```

验收：

- 所有核心路由可访问。
- InterviewRoom 三栏布局完整。
- Mock 面试可完成回答、追问、评估展示。
- RetrievalTest 可展示 TopK 召回结果。

### Phase 2：Spring Boot 后端基础接口

周期：3~4 天。

任务：

```text
1. 初始化 Spring Boot 工程
2. 接入 PostgreSQL、Redis、Flyway
3. 创建数据库表
4. 实现统一响应和异常处理
5. 实现文件上传和本地存储
6. 实现简历、知识库、面试会话基础 CRUD
7. 前端从 mock API 切换到真实 API
```

验收：

- Docker Compose 可启动后端、PostgreSQL、Redis。
- 简历和知识库文件可上传。
- 面试会话可创建和查询。

### Phase 3：知识库上传与 RAG 检索

周期：4~5 天。

任务：

```text
1. 实现 PDF/DOCX/MD/TXT 文本解析
2. 实现文本清洗
3. 实现 ChunkService
4. 接入 EmbeddingModel
5. 写入 pgvector
6. 实现 TopK 检索接口
7. 实现 metadata 过滤
8. 联调 Knowledge Retrieval Test 页面
```

验收：

- 上传 Java 知识文档后可自动切片。
- Chunk 可写入数据库。
- 检索测试能返回相关片段、score 和引用来源。

### Phase 4：InterviewAgent 接入

周期：5~7 天。

任务：

```text
1. 实现 InterviewAgent 状态机
2. 实现 ResumeTool
3. 实现 RAGSearchTool
4. 实现 QuestionTool
5. 实现 EvaluationTool
6. 实现面试 SSE 流式输出
7. 联调 InterviewRoom
8. 支持动态追问
```

验收：

- 创建面试后可生成第一题。
- 用户回答后可实时评估。
- 低质量回答能触发追问。
- 至少支持 10 轮文字模拟面试。

### Phase 5：报告与学习计划闭环

周期：3~4 天。

任务：

```text
1. 实现 ReportTool
2. 生成结构化面试报告
3. 实现 InterviewReport 页面真实数据联调
4. 实现 LearningPlanTool
5. 根据薄弱点生成 7 天学习计划
6. 支持学习任务完成状态
```

验收：

- 面试结束后生成报告。
- 报告包含总分、模块分、逐题复盘、薄弱点。
- 可基于报告生成 7 天学习计划。

### Phase 6：部署与演示优化

周期：2~3 天。

任务：

```text
1. 编写 docker-compose.yml
2. 准备内置 Java/Redis/JVM 示例知识库
3. 准备 demo 简历
4. 增加 README 和启动说明
5. 优化 UI 细节和 loading/error 状态
6. 准备 3~5 分钟演示脚本
```

验收：

- 一条命令启动完整系统。
- 能完成“上传简历 -> 上传知识库 -> 面试 -> 报告 -> 学习计划”闭环演示。

---

## 9. Codex 分阶段执行建议

推荐将开发任务拆成以下 Codex 执行批次：

```text
Task 1: 创建 frontend 静态骨架和 mock 数据
Task 2: 创建 backend Spring Boot 工程、Flyway 表结构和基础接口
Task 3: 实现 knowledge upload + parse + chunk + embedding + retrieval
Task 4: 实现 interview session + InterviewAgent 状态机 + SSE
Task 5: 实现 evaluation + report + learning plan
Task 6: 实现 docker-compose + demo data + README
```

每个 Task 的完成标准：

- 有明确页面或接口可验证。
- 有基础测试或手动验证步骤。
- 不引入超出 V1 范围的复杂能力。

---

## 10. V1 范围控制

V1 坚决不做：

- 多 Agent。
- 微服务。
- 复杂权限系统。
- 语音和视频面试。
- 知识图谱。
- 企业招聘功能。
- 大而全题库系统。
- 公司风格面试官。

V1 必须做深：

- RAG 检索可展示。
- 面试动态追问可闭环。
- 回答评估结构化。
- 面试报告可复盘。
- 学习计划能承接薄弱点。

---

## 11. MVP 成功标准

V1 达到以下标准即可认为成功：

```text
1. 可以上传简历并解析出技术栈、项目经历和可追问点。
2. 可以上传 Java 知识文档并完成切片和向量化。
3. 可以通过 Retrieval Test 展示 TopK 召回结果。
4. 可以创建一次面试会话。
5. 可以完成至少 10 轮文字模拟面试。
6. 可以根据用户回答动态追问。
7. 可以实时展示回答评分、命中点、遗漏点。
8. 可以生成结构化面试报告。
9. 可以基于报告生成 7 天学习计划。
10. 可以通过 Docker Compose 本地启动。
```

---

## 12. 结论

Java Career Copilot V1 的核心不是页面数量，而是完整闭环：

```text
简历解析
  -> 知识库 RAG
  -> Agent 提问
  -> 用户回答
  -> 动态追问
  -> 回答评估
  -> 面试报告
  -> 学习计划
```

技术实现上，应优先保证三件事：

```text
1. RAG 检索可信、可展示、可引用。
2. InterviewAgent 状态机稳定、可调试。
3. 报告和学习计划能把训练结果沉淀下来。
```

在 2~4 周 MVP 周期内，这套方案可以直接指导 Codex 按阶段开发，并能形成一个适合项目展示和简历描述的 Java + AI 应用工程化项目。
