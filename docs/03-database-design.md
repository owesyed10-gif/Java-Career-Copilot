# 03. 数据库设计

## 设计原则

- 主键统一使用 `bigserial`。
- 时间字段统一使用 `timestamp`。
- AI 结构化结果使用 `jsonb`。
- pgvector 维度根据 embedding 模型设置，示例使用 `vector(1536)`。
- V1 单用户或简单用户模型，不设计复杂权限。

## 1. 用户表：user_profile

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

## 2. 简历表：resume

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

字段说明：

| 字段 | 说明 |
|---|---|
| parse_status | UPLOADED / PARSING / PARSED / FAILED |
| raw_text | 简历解析后的原始文本 |
| profile_json | 技术栈、年限、目标岗位等结构化画像 |
| risk_json | 简历风险点和优化建议 |

## 3. 简历项目表：resume_project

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

## 4. 知识库文档表：knowledge_document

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

状态：

```text
UPLOADED
PROCESSING
READY
FAILED
```

## 5. 知识库 Chunk 表：knowledge_chunk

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
```

索引：

```sql
create index idx_knowledge_chunk_document on knowledge_chunk(document_id);
create index idx_knowledge_chunk_category on knowledge_chunk(category);
create index idx_knowledge_chunk_embedding on knowledge_chunk
using ivfflat (embedding vector_cosine_ops) with (lists = 100);
```

## 6. 面试会话表：interview_session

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

`interview_type` 示例：

```text
JAVA_BASIC
JUC
JVM
MYSQL
REDIS
MQ
PROJECT_DEEP_DIVE
SYSTEM_DESIGN
```

## 7. 面试消息表：interview_message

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

`role`：

```text
assistant
user
system
```

`message_type`：

```text
QUESTION
ANSWER
FOLLOW_UP
SUMMARY
```

## 8. 回答评估表：answer_evaluation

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

create index idx_answer_evaluation_session on answer_evaluation(session_id, question_no);
```

## 9. 面试报告表：interview_report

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

## 10. 学习计划表：learning_plan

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

V1 可将每日任务直接存入 `plan_json`，不必单独设计 learning_task 表。后续如需任务统计，再拆表。

## 11. Agent 调用日志表：agent_tool_call_log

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

用途：

- 追踪 Agent 调用链路。
- 排查 prompt 和模型输出问题。
- 支撑后续演示“Tool Calling 工程化”。
