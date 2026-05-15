# 02. 模块拆分

## 模块拆分目标

Java Career Copilot V1 采用模块化单体。模块边界要清晰，但不拆微服务，避免 2~4 周 MVP 周期内引入额外复杂度。

## 前端模块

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

MVP 前端最小闭环：

```text
Dashboard
  -> ResumeUpload / ResumeAnalysis
  -> Knowledge Retrieval Test
  -> InterviewCreate
  -> InterviewRoom
  -> InterviewReport
  -> LearningPlan
```

建议目录：

```text
frontend/src/
  app/
  pages/
    dashboard/
    interviews/
    resumes/
    knowledge/
    learning/
    growth/
    settings/
  components/
    layout/
    interview/
    resume/
    knowledge/
    charts/
  api/
  store/
  mock/
  types/
```

## 后端业务模块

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

建议后端目录：

```text
backend/src/main/java/com/example/careercopilot/
  user/
  resume/
  knowledge/
  rag/
  interview/
  agent/
  report/
  learning/
  file/
  common/
  config/
```

## AI/RAG 模块

| 模块 | 职责 |
|---|---|
| DocumentParser | PDF/DOCX/MD/TXT 文本提取 |
| TextCleaner | 去除多余空白、页眉页脚、乱码片段 |
| ChunkService | 标题路径切片、overlap、metadata 生成 |
| EmbeddingService | 调用 EmbeddingModel 生成向量 |
| VectorStoreRepository | pgvector 写入与相似度查询 |
| RagService | query rewrite、metadata filter、TopK 召回、上下文组装 |
| PromptService | 管理简历解析、提问、评估、报告、计划 prompt |

RAG 模块对外只暴露两个核心能力：

```text
indexDocument(documentId)
search(query, filters, topK)
```

## Agent 模块

| 模块 | 职责 |
|---|---|
| InterviewAgent | 控制面试状态机，统一调度 Tool |
| ResumeTool | 读取或生成 Resume Profile |
| RAGSearchTool | 按问题、方向、难度检索知识库 |
| QuestionTool | 生成主问题和追问 |
| EvaluationTool | 评估用户回答并决定是否追问 |
| ReportTool | 汇总消息和评估，生成结构化报告 |
| LearningPlanTool | 根据报告薄弱点生成学习计划 |

V1 中 Tool 是普通 Spring Bean：

```text
InterviewAgent
  -> ResumeTool
  -> RAGSearchTool
  -> QuestionTool
  -> EvaluationTool
  -> ReportTool
  -> LearningPlanTool
```

## 模块依赖方向

推荐依赖方向：

```text
Controller
  -> Application Service
  -> Domain Service / Tool
  -> Repository
```

Agent 只编排，不直接写 SQL。

```text
InterviewAgent
  -> InterviewService
  -> Tool
  -> RagService / ResumeService / ReportService
```

## MVP 优先级

P0 必做：

- ResumeModule
- KnowledgeModule
- RagModule
- InterviewModule
- AgentModule
- ReportModule
- SseModule

P1 做到可演示：

- LearningModule
- Dashboard 汇总接口
- ProjectDeepDive 页面和接口

P2 可后置：

- Settings 持久化
- Growth 趋势分析
- 高级筛选和统计
