# Java Career Copilot MVP Completion Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将当前可启动的前后端骨架补齐为可演示的真实 MVP，完成简历解析、RAG、动态面试、报告和学习计划闭环。

**Architecture:** 继续使用 React 前端和单体 Spring Boot 后端。AI 模型通过 OpenAI-compatible client 统一接入，Embedding 与 Chat 分离；InterviewAgent 显式编排 Tool，所有结果落 PostgreSQL，SSE 只负责增量推送。

**Tech Stack:** Java 21、Spring Boot 3.3、Spring Data JPA、JdbcTemplate、PostgreSQL/pgvector、React、TypeScript、TanStack Query、SSE、OpenAI-compatible API、163 SMTP。

---

## 执行顺序和时间

| 阶段 | 目标 | 预计时间 |
|---|---|---:|
| 1 | 稳定配置、测试和密钥管理 | 0.5 天 |
| 2 | 真实 Embedding 与 RAG | 1.5 天 |
| 3 | 通用 LLM Client 与结构化 Tool | 2 天 |
| 4 | 简历 AI 解析 | 1 天 |
| 5 | 动态面试与 SSE 闭环 | 2 天 |
| 6 | 报告和学习计划 | 1.5 天 |
| 7 | 前端完整业务流 | 2 天 |
| 8 | 集成测试、部署和演示数据 | 1.5 天 |

总计约 10~12 个有效开发日。

> 当前工作区尚未初始化为 Git 仓库。执行各 Task 的 commit 步骤前先运行 `git init`，或在不需要版本提交时跳过 commit 步骤。

---

### Task 1: 建立可靠开发基线

**Files:**
- Modify: `backend/src/main/resources/application.yml`
- Modify: `backend/src/main/resources/application-dev.yml`
- Modify: `backend/src/main/resources/application-prod.yml`
- Create: `backend/.env.example`
- Create: `.gitignore`
- Test: `backend/src/test/java/com/example/careercopilot/AuthContractTest.java`

- [ ] **Step 1: 清除配置中的真实密钥和密码默认值**

生产和开发配置只引用环境变量：

```yaml
spring:
  datasource:
    url: ${SPRING_DATASOURCE_URL}
    username: ${SPRING_DATASOURCE_USERNAME}
    password: ${SPRING_DATASOURCE_PASSWORD}
```

- [ ] **Step 2: 完成环境变量模板**

```text
SPRING_PROFILES_ACTIVE=dev
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/postgres
SPRING_DATASOURCE_USERNAME=postgres
SPRING_DATASOURCE_PASSWORD=
MAIL_USERNAME=
MAIL_AUTH_CODE=
SMTP_EMAIL_ENABLED=true
OPENAI_EMBEDDING_ENABLED=false
OPENAI_API_KEY=
LLM_API_KEY=
LLM_API_BASE_URL=
LLM_MODEL=
```

- [ ] **Step 3: 固化 Maven 和网络验证命令**

Run:

```powershell
mvn test
Test-NetConnection smtp.example.com -Port 465
Test-NetConnection localhost -Port 5432
```

Expected: Maven 测试通过；SMTP 和 PostgreSQL 均为 `TcpTestSucceeded=True`。

- [ ] **Step 4: 提交基线**

```bash
git add .gitignore backend/.env.example backend/src/main/resources backend/src/test
git commit -m "chore: establish secure development configuration"
```

---

### Task 2: 完成真实 Embedding 和可过滤 RAG

**Files:**
- Modify: `backend/src/main/java/com/example/careercopilot/knowledge/embedding/OpenAiEmbeddingService.java`
- Modify: `backend/src/main/java/com/example/careercopilot/knowledge/KnowledgeVectorRepository.java`
- Modify: `backend/src/main/java/com/example/careercopilot/knowledge/KnowledgePersistenceService.java`
- Modify: `backend/src/main/java/com/example/careercopilot/agent/tool/RagSearchTool.java`
- Modify: `backend/src/main/java/com/example/careercopilot/knowledge/KnowledgeService.java`
- Test: `backend/src/test/java/com/example/careercopilot/RagSearchToolTest.java`

- [ ] **Step 1: 写 category 过滤失败测试**

测试要求：请求 `category=Redis` 时，Repository 方法必须接收 category，不能返回 JVM Chunk。

```java
verify(persistence).searchNearestChunks(anyString(), eq("Redis"), isNull(), isNull(), eq(5));
```

- [ ] **Step 2: 运行测试确认失败**

```powershell
mvn -Dtest=RagSearchToolTest test
```

Expected: FAIL，原因是当前方法不支持 metadata 参数。

- [ ] **Step 3: 扩展向量检索签名**

```java
List<Map<String, Object>> searchNearest(
    String embeddingLiteral,
    String category,
    String difficulty,
    Long documentId,
    int limit
);
```

SQL 使用可空过滤条件：

```sql
where embedding is not null
  and (? is null or category = ?)
  and (? is null or difficulty = ?)
  and (? is null or document_id = ?)
order by embedding <=> ?::vector
limit ?
```

- [ ] **Step 4: 增加向量维度校验**

`OpenAiEmbeddingService.embed()` 返回后验证：

```java
if (embedding.size() != dimension) {
    throw new IllegalStateException("Unexpected embedding dimension: " + embedding.size());
}
```

- [ ] **Step 5: 运行测试和真实检索测试**

```powershell
mvn -Dtest=RagSearchToolTest test
curl.exe -X POST http://localhost:8080/api/knowledge/retrieval-test `
  -H "Content-Type: application/json" `
  -d '{"query":"Redis缓存击穿怎么解决","category":"Redis","topK":5}'
```

Expected: 测试通过；结果全部属于 Redis 且带 score、documentTitle、titlePath。

- [ ] **Step 6: 提交**

```bash
git add backend/src/main/java backend/src/test
git commit -m "feat: add filtered semantic retrieval"
```

---

### Task 3: 建立 OpenAI-compatible LLM Client

**Files:**
- Create: `backend/src/main/java/com/example/careercopilot/ai/ChatModelClient.java`
- Create: `backend/src/main/java/com/example/careercopilot/ai/OpenAiCompatibleChatModelClient.java`
- Create: `backend/src/main/java/com/example/careercopilot/ai/ChatModelProperties.java`
- Create: `backend/src/main/java/com/example/careercopilot/ai/StructuredOutputService.java`
- Test: `backend/src/test/java/com/example/careercopilot/ai/StructuredOutputServiceTest.java`

- [ ] **Step 1: 写结构化输出测试**

```java
EvaluationPayload payload = service.parse(
    "```json\n{\"score\":78,\"hitPoints\":[\"B+树\"]}\n```",
    EvaluationPayload.class
);
assertEquals(78, payload.score());
```

- [ ] **Step 2: 运行测试确认失败**

```powershell
mvn -Dtest=StructuredOutputServiceTest test
```

- [ ] **Step 3: 实现统一 Chat Client 接口**

```java
public interface ChatModelClient {
    String chat(String systemPrompt, String userPrompt);
}
```

实现读取：

```text
app.llm.openai-compatible.api-key
app.llm.openai-compatible.api-base-url
app.llm.openai-compatible.model
app.llm.openai-compatible.chat-completions-path
```

- [ ] **Step 4: 实现 JSON 清洗与 Jackson 反序列化**

支持纯 JSON 和 Markdown fenced JSON；非法输出抛出明确异常并记录模型响应摘要。

- [ ] **Step 5: 运行测试**

```powershell
mvn -Dtest=StructuredOutputServiceTest test
```

Expected: PASS。

- [ ] **Step 6: 提交**

```bash
git add backend/src/main/java/com/example/careercopilot/ai backend/src/test
git commit -m "feat: add OpenAI-compatible chat model client"
```

---

### Task 4: 将 Question、Evaluation、Report Tool 接入 LLM

**Files:**
- Modify: `backend/src/main/java/com/example/careercopilot/agent/tool/QuestionTool.java`
- Modify: `backend/src/main/java/com/example/careercopilot/agent/tool/EvaluationTool.java`
- Modify: `backend/src/main/java/com/example/careercopilot/agent/tool/ReportTool.java`
- Create: `backend/src/main/resources/prompts/question-system.md`
- Create: `backend/src/main/resources/prompts/evaluation-system.md`
- Create: `backend/src/main/resources/prompts/report-system.md`
- Test: `backend/src/test/java/com/example/careercopilot/agent/AgentToolTest.java`

- [ ] **Step 1: 写 Tool 结构化结果测试**

验证 Evaluation 必须返回：

```json
{
  "score": 78,
  "level": "good",
  "hitPoints": [],
  "missingPoints": [],
  "wrongPoints": [],
  "suggestion": "",
  "followUpNeeded": true,
  "followUpQuestion": ""
}
```

- [ ] **Step 2: 确认测试因当前规则实现失败**

```powershell
mvn -Dtest=AgentToolTest test
```

- [ ] **Step 3: QuestionTool 调用 LLM，模板只作为异常降级**

输入包含 interviewType、difficulty、resume context、RAG chunks 和已问主题；输出 question、expectedPoints、citations。

- [ ] **Step 4: EvaluationTool 使用五维评分**

权重固定为：准确性 35、完整性 25、深度 20、项目结合 15、表达结构 5。

- [ ] **Step 5: ReportTool 聚合真实问答和评估**

输出 totalScore、moduleScores、weaknessPoints、questionReviews、recommendedTopics。

- [ ] **Step 6: 运行测试并提交**

```powershell
mvn -Dtest=AgentToolTest test
git add backend/src/main/java backend/src/main/resources/prompts backend/src/test
git commit -m "feat: generate interview content with LLM tools"
```

---

### Task 5: 完成简历 AI 结构化解析

**Files:**
- Create: `backend/src/main/java/com/example/careercopilot/resume/ResumeAnalysisTool.java`
- Create: `backend/src/main/java/com/example/careercopilot/resume/ResumeAnalysisPayload.java`
- Modify: `backend/src/main/java/com/example/careercopilot/resume/ResumeService.java`
- Modify: `backend/src/main/java/com/example/careercopilot/resume/ResumePersistenceService.java`
- Create: `backend/src/main/resources/prompts/resume-analysis-system.md`
- Test: `backend/src/test/java/com/example/careercopilot/ResumeAnalysisToolTest.java`

- [ ] **Step 1: 写简历解析持久化测试**

测试输入一段包含 Java、Redis、支付项目的文本，期望保存 skills、projects、riskPoints 和 deepDiveQuestions。

- [ ] **Step 2: 运行测试确认失败**

```powershell
mvn -Dtest=ResumeAnalysisToolTest test
```

- [ ] **Step 3: 定义结构化输出**

```java
record ResumeAnalysisPayload(
    Integer experienceYears,
    String targetRole,
    List<String> skills,
    List<ProjectPayload> projects,
    List<String> riskPoints
) {}
```

- [ ] **Step 4: 分析结果写入 resume.profile_json 和 resume_project**

在同一事务中先删除旧项目，再写新项目，失败时保持旧数据不变。

- [ ] **Step 5: 运行测试并提交**

```powershell
mvn -Dtest=ResumeAnalysisToolTest test
git add backend/src/main/java backend/src/main/resources/prompts backend/src/test
git commit -m "feat: add AI resume analysis"
```

---

### Task 6: 打通动态面试状态机和 SSE

**Files:**
- Modify: `backend/src/main/java/com/example/careercopilot/agent/InterviewAgent.java`
- Modify: `backend/src/main/java/com/example/careercopilot/interview/InterviewService.java`
- Modify: `backend/src/main/java/com/example/careercopilot/sse/SseSessionManager.java`
- Modify: `backend/src/main/java/com/example/careercopilot/sse/SseController.java`
- Modify: `frontend/src/pages/InterviewRoomPage.tsx`
- Modify: `frontend/src/api/http.ts`
- Test: `backend/src/test/java/com/example/careercopilot/InterviewFlowTest.java`

- [ ] **Step 1: 写三轮面试状态测试**

流程必须是：创建会话 -> 第一题 -> 回答 -> 追问 -> 回答 -> 下一主问题 -> finish -> report。

- [ ] **Step 2: 运行测试确认失败**

```powershell
mvn -Dtest=InterviewFlowTest test
```

- [ ] **Step 3: 修正状态机语义**

主问题数量和追问数量分开统计；追问不能消耗 `maxQuestionCount` 主问题配额。

- [ ] **Step 4: SSE 使用固定事件协议**

```text
agent.state
retrieval.start
citation
message.delta
message.done
evaluation.update
report.section
error
done
```

- [ ] **Step 5: 前端使用动态路由参数和 EventSource**

删除固定 sessionId；使用 `useParams()`，断线后回退到 `GET /api/interviews/{id}` 刷新持久化消息。

- [ ] **Step 6: 运行后端测试和前端构建**

```powershell
mvn -Dtest=InterviewFlowTest test
npm run build
```

- [ ] **Step 7: 提交**

```bash
git add backend/src frontend/src
git commit -m "feat: complete dynamic interview streaming flow"
```

---

### Task 7: 生成真实报告和学习计划

**Files:**
- Modify: `backend/src/main/java/com/example/careercopilot/learning/LearningPlanService.java`
- Create: `backend/src/main/java/com/example/careercopilot/agent/tool/LearningPlanTool.java`
- Modify: `frontend/src/pages/InterviewReportPage.tsx`
- Modify: `frontend/src/pages/LearningPlanPage.tsx`
- Test: `backend/src/test/java/com/example/careercopilot/LearningPlanToolTest.java`

- [ ] **Step 1: 写“薄弱点驱动计划”测试**

报告包含 `JVM GC` 和 `ThreadLocal` 薄弱点时，计划必须覆盖这两个主题，不能返回固定 JVM 示例。

- [ ] **Step 2: 运行测试确认失败**

```powershell
mvn -Dtest=LearningPlanToolTest test
```

- [ ] **Step 3: 实现 LearningPlanTool**

输入 report、planType、RAG 推荐资料；输出 7/30 天结构化任务。

- [ ] **Step 4: 前端报告页和计划页使用真实动态数据**

报告页支持逐题展开；计划页支持完成任务并刷新 Dashboard。

- [ ] **Step 5: 运行测试和构建并提交**

```powershell
mvn -Dtest=LearningPlanToolTest test
npm run build
git add backend/src frontend/src
git commit -m "feat: generate report-driven learning plans"
```

---

### Task 8: 补齐前端入口、集成测试和部署

**Files:**
- Create: `frontend/src/pages/InterviewCreatePage.tsx`
- Create: `frontend/src/pages/ResumeUploadPage.tsx`
- Modify: `frontend/src/pages/KnowledgePage.tsx`
- Modify: `frontend/src/App.tsx`
- Modify: `frontend/src/api/client.ts`
- Create: `backend/Dockerfile`
- Create: `frontend/Dockerfile`
- Create: `docker-compose.yml`
- Create: `README.md`
- Test: `backend/src/test/java/com/example/careercopilot/MvpJourneyTest.java`

- [ ] **Step 1: 写 MVP Journey 测试**

验证：上传知识文档 -> 检索 -> 创建面试 -> 回答 -> 结束 -> 报告 -> 学习计划。

- [ ] **Step 2: 增加缺失路由和 API**

```text
/interviews/create
/interviews/:id
/resumes/upload
/knowledge/documents
```

- [ ] **Step 3: 补齐上传、loading、empty、error 和重试状态**

所有 mutation 禁止重复提交，错误信息展示后端 `message`，上传显示处理状态。

- [ ] **Step 4: 增加 Docker 构建与 Compose**

Compose 包含 frontend、backend、postgres/pgvector、volume；Flyway 保持关闭，README 明确数据库初始化方式。

- [ ] **Step 5: 完整验证**

```powershell
mvn test
npm run build
docker compose config
docker compose up --build
```

Expected: 后端测试全部通过；前端构建通过；Compose 配置有效；浏览器完成一次完整 MVP 流程。

- [ ] **Step 6: 提交**

```bash
git add backend frontend docker-compose.yml README.md
git commit -m "feat: complete deployable MVP journey"
```

---

## 阶段验收门槛

在进入下一阶段前必须满足：

1. Task 2 完成后，RAG 检索必须使用真实 Embedding，并能按分类过滤。
2. Task 4 完成后，Question/Evaluation/Report 必须有结构化 LLM 输出和模板降级。
3. Task 6 完成后，前端不再使用固定 sessionId，至少完成 3 轮动态问答。
4. Task 7 完成后，学习计划内容必须来自真实报告薄弱点。
5. Task 8 完成后，演示流程必须可从空数据开始完整执行。

## 明确不做

- 多 Agent。
- 语音和视频面试。
- 知识图谱。
- 企业级 RBAC。
- 混合检索和 rerank。
- Kubernetes 和微服务拆分。
