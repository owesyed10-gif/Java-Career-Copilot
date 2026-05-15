# 08. 开发阶段规划

## 总体排期

Java Career Copilot V1 MVP 建议按 6 个阶段推进，总周期 2~4 周。

核心目标：

```text
上传简历
  -> 解析简历
  -> 上传知识库
  -> RAG 检索
  -> 创建面试
  -> Agent 提问
  -> 用户回答
  -> 动态追问
  -> 生成报告
  -> 生成学习计划
```

## Phase 1：前端静态页面 + Mock 数据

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
4. 实现 InterviewCreate
5. 实现 InterviewRoom 三栏布局
6. 实现 InterviewReport
7. 实现 ResumeUpload、ResumeAnalysis
8. 实现 Knowledge DocumentList、RetrievalTest
9. 实现 LearningPlan
10. 实现 mock SSE 逐字输出
```

Mock 数据目录：

```text
src/mock/interviews.ts
src/mock/resumes.ts
src/mock/knowledge.ts
src/mock/growth.ts
src/mock/learning.ts
```

验收标准：

- 所有核心路由可访问。
- InterviewRoom 三栏布局完整。
- Mock 面试可完成回答、追问、评估展示。
- RetrievalTest 可展示 TopK 召回结果。
- InterviewReport 可展示总分、模块分、薄弱点。

## Phase 2：Spring Boot 后端基础接口

周期：3~4 天。

目标：

- 搭建后端基础工程。
- 完成数据库表结构。
- 提供前端可联调的基础接口。

任务：

```text
1. 初始化 Spring Boot 工程
2. 接入 PostgreSQL、Redis、Flyway
3. 创建数据库表
4. 实现统一响应结构
5. 实现统一异常处理
6. 实现文件上传和本地存储
7. 实现简历基础接口
8. 实现知识库文档基础接口
9. 实现面试会话基础接口
10. 前端从 mock API 切换到真实 API
```

验收标准：

- Docker Compose 可启动 PostgreSQL 和 Redis。
- 后端可连接数据库。
- Flyway 可自动建表。
- 简历和知识库文件可上传。
- 面试会话可创建和查询。

## Phase 3：知识库上传与 RAG 检索

周期：4~5 天。

目标：

- 完成知识库从上传到向量检索的完整链路。
- Retrieval Test 页面可以展示真实召回结果。

任务：

```text
1. 实现 PDF/DOCX/MD/TXT 文本解析
2. 实现文本清洗
3. 实现 ChunkService
4. 接入 Spring AI EmbeddingModel
5. 写入 knowledge_chunk
6. 写入 pgvector embedding
7. 实现 TopK 检索接口
8. 实现 category/difficulty metadata 过滤
9. 返回 citation 引用来源
10. 联调 Knowledge Retrieval Test 页面
```

验收标准：

- 上传 Java 知识文档后可自动切片。
- Chunk 可写入数据库。
- Embedding 可写入 pgvector。
- 检索测试能返回相关片段、score 和引用来源。

## Phase 4：InterviewAgent 接入

周期：5~7 天。

目标：

- 实现单 Agent + 多 Tool 面试流程。
- 支持动态追问。
- 支持 SSE 流式输出。

任务：

```text
1. 实现 InterviewAgent 状态机
2. 实现 ResumeTool
3. 实现 RAGSearchTool
4. 实现 QuestionTool
5. 实现 EvaluationTool
6. 实现 agent_tool_call_log
7. 实现面试 SSE 流式输出
8. 实现回答提交和评估
9. 实现追问或下一题决策
10. 联调 InterviewRoom
```

验收标准：

- 创建面试后可生成第一题。
- 用户回答后可实时评估。
- 低质量回答能触发追问。
- 不需要追问时能进入下一题。
- 至少支持 10 轮文字模拟面试。
- Tool 调用日志可落库。

## Phase 5：报告与学习计划闭环

周期：3~4 天。

目标：

- 完成面试结束后的复盘闭环。
- 根据报告生成学习计划。

任务：

```text
1. 实现 ReportTool
2. 汇总 messages 和 evaluations
3. 生成结构化面试报告
4. 实现 InterviewReport 页面真实数据联调
5. 实现 LearningPlanTool
6. 根据薄弱点生成 7 天学习计划
7. 学习计划落库
8. 支持学习任务完成状态
```

验收标准：

- 面试结束后生成报告。
- 报告包含总分、模块分、逐题复盘、薄弱点。
- 可基于报告生成 7 天学习计划。
- 学习计划页面可展示任务并标记完成。

## Phase 6：部署与演示优化

周期：2~3 天。

目标：

- 完成一键启动。
- 准备演示数据。
- 打磨 UI 和文档。

任务：

```text
1. 编写 docker-compose.yml
2. 编写前端 Dockerfile
3. 编写后端 Dockerfile
4. 准备内置 Java/Redis/JVM 示例知识库
5. 准备 demo 简历
6. 增加 README 和启动说明
7. 优化 loading/error 状态
8. 准备 3~5 分钟演示脚本
```

验收标准：

- 一条命令启动完整系统。
- 能完成“上传简历 -> 上传知识库 -> 面试 -> 报告 -> 学习计划”闭环演示。
- README 能指导本地启动。
- 演示数据可复现。

## Codex 执行批次

推荐拆成 6 个 Codex 任务：

```text
Task 1: 创建 frontend 静态骨架和 mock 数据
Task 2: 创建 backend Spring Boot 工程、Flyway 表结构和基础接口
Task 3: 实现 knowledge upload + parse + chunk + embedding + retrieval
Task 4: 实现 interview session + InterviewAgent 状态机 + SSE
Task 5: 实现 evaluation + report + learning plan
Task 6: 实现 docker-compose + demo data + README
```

## V1 成功标准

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

## 范围控制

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
