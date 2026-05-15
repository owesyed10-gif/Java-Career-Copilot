# 09. 当前开发状态整理

> 更新时间：2026-06-14  
> 目的：记录 Java Career Copilot 当前已完成内容、未完成内容、风险点和后续开发顺序。  
> 当前状态：前端 V1 页面已全部切换为 API 数据源，后端第一阶段接口定义与占位响应已完成，8080 本地服务占位 API 已完成联调验证。

---

## 1. 总体结论

Java Career Copilot 当前已经完成了产品、技术、API、数据库、Agent、RAG、SSE 和前端 UI 相关设计文档，并已搭建前端工程结构。

前端已经具备演示型页面骨架，覆盖参考原型图中的核心页面。当前页面数据源已从本地 mock 文件切换到后端 API 占位实现，但还没有达到高还原度和完整业务交互联动状态。

后端已经完成第一阶段开发：先提供可供前端联调的 Spring Boot API 定义和占位响应。当前 8080 本地服务可返回前端所需基础接口，后续需要将占位数据逐步替换为 PostgreSQL、pgvector、Spring AI 和 Redis 的真实实现。

---

## 2. 已完成工作

### 2.1 产品与设计文档

已完成以下文档：

- `docs/java-career-copilot-prd.md`
- `docs/01-overall-technical-architecture.md`
- `docs/02-module-splitting.md`
- `docs/03-database-design.md`
- `docs/04-api-design.md`
- `docs/05-agent-design.md`
- `docs/06-rag-design.md`
- `docs/07-sse-streaming-design.md`
- `docs/08-development-phase-plan.md`
- `docs/java-career-copilot-ui-spec.md`
- `docs/design/java-career-copilot-ui-reference.png`

这些文档已经覆盖：

- 产品定位与 MVP 范围
- 前后端分离架构
- Spring Boot 后端模块划分
- PostgreSQL + pgvector 数据库设计
- 简历、知识库、面试、评估、报告、学习计划 API
- InterviewAgent 状态机与 Tool 编排
- RAG 文档切片、检索和防幻觉策略
- SSE 流式输出设计
- 前端页面结构与 UI 规范

### 2.2 前端工程结构

已按整体技术架构调整为前端子工程：

```text
frontend/
  index.html
  package.json
  vite.config.ts
  tailwind.config.ts
  postcss.config.js
  tsconfig.json
  src/
    main.tsx
    App.tsx
    styles.css
    api/
    components/
    pages/
    store/
    types/
```

当前前端技术栈已对齐设计文档：

- React
- TypeScript
- Vite
- Tailwind CSS
- React Router
- Zustand
- TanStack Query
- Recharts
- react-markdown
- lucide-react

根目录 `package.json` 已配置 workspace 脚本：

```bash
npm run dev
npm run build
npm run preview
```

### 2.3 前端页面覆盖

已实现以下页面：

| 页面 | 路由 | 状态 |
|---|---|---|
| Dashboard 首页 | `/` | 已完成骨架 |
| AI 面试进行中 | `/interviews` | 已完成骨架 |
| 面试报告 | `/interviews/:id/report` | 已完成骨架 |
| 简历解析结果 | `/resumes/:id/analysis` | 已完成骨架 |
| 项目深挖训练 | `/projects/:id/training` | 已完成骨架 |
| 知识库检索测试 | `/knowledge/retrieval-test` | 已完成骨架 |
| 学习计划 | `/learning/plan` | 已完成骨架 |
| 设置中心 | `/settings` | 已完成骨架 |

### 2.4 前端基础交互

已完成的基础交互：

- 侧边栏路由切换
- Dashboard 跳转训练和报告
- 面试页输入回答
- 面试页提交回答后的占位加载状态
- 面试报告跳转学习计划
- 简历深挖问题跳转项目训练
- 学习计划任务勾选
- 设置页表单控件展示
- 知识库检索页输入框和结果展示

### 2.5 API 接入与状态管理

已完成：

- `frontend/src/store/interviewStore.ts`
- `frontend/src/store/learningStore.ts`
- `frontend/src/types/domain.ts`
- `frontend/src/api/http.ts`
- `frontend/src/api/client.ts`
- `frontend/scripts/check-api-wiring.mjs`

当前核心页面已全部接入后端 API 占位实现：

- DashboardPage：接入首页汇总、能力雷达、今日计划和推荐训练接口。
- KnowledgePage：接入文档列表和 RAG 检索测试接口。
- InterviewRoomPage：接入面试会话、提交回答、实时评估接口。
- InterviewReportPage：接入面试报告接口。
- LearningPlanPage：接入学习计划查询和任务完成接口。
- ResumeAnalysisPage：接入简历解析接口。
- ProjectTrainingPage：接入项目深挖训练接口。
- SettingsPage：接入设置接口。

本地 `frontend/src/mock` 数据文件已删除，静态检查会拦截 `frontend/src` 下新增的 mock 数据导入。

### 2.6 前端视觉 Review

已完成一次前端和参考原型的对照 review。

证据目录：

```text
output/design-review/
```

已生成页面截图：

- `dashboard.png`
- `interview.png`
- `report.png`
- `resume.png`
- `project.png`
- `knowledge.png`
- `learning.png`
- `settings.png`

Review 结论：

- 页面范围和整体风格方向正确。
- 当前约为演示型骨架，不是高保真还原。
- 主要差距是信息密度、组件比例、雷达图表现和核心交互联动。

### 2.7 后端联调验证

已在本地 8080 服务验证以下占位 API 返回 `code=0`：

- `GET /api/dashboard/summary`
- `GET /api/knowledge/documents`
- `POST /api/knowledge/retrieval-test`
- `GET /api/interviews/100`
- `POST /api/interviews/100/answer`
- `GET /api/interviews/100/latest-evaluation`
- `GET /api/interviews/100/report`
- `GET /api/projects/pay/training`
- `GET /api/learning-plans`
- `GET /api/settings`

当前验证结论：

- 后端占位 API 可供前端继续联调。
- 中文响应内容本身按 UTF-8 字节可正确解码；PowerShell 直接打印时可能出现控制台编码乱码。
- 当前接口仍以静态占位数据为主，尚未真实读写数据库。

---

## 3. 待完成工作

### 3.1 前端必须修复

#### 3.1.1 构建验证

前端构建问题已修复，当前 `npm run build` 已通过。

#### 3.1.2 视觉对齐

待优化页面：

- Dashboard
- InterviewRoom
- InterviewReport
- Knowledge Retrieval Test

重点优化：

- 压缩首屏留白
- 调整卡片高度和间距
- 缩小 Dashboard 雷达区域占比
- 增强雷达图填充效果
- 调整 InterviewRoom 三栏比例
- 提高 Report 和 Knowledge 页的信息密度
- 让 1536 x 1024 视口更接近参考图

#### 3.1.3 前端交互补齐

当前交互仍偏基础，后续需要补：

- 面试问题推进
- 回答提交后评分更新
- 右侧实时分析动态变化
- SSE 流式逐字输出
- 知识库检索 loading、empty、error 状态
- 项目深挖问题展开/收起
- 设置项保存反馈
- Dashboard 任务和训练状态联动

### 3.2 前端接后端 API

已接入：

- Dashboard 汇总数据接口
- 简历解析
- 知识库文档列表
- RAG 检索测试
- 面试会话查询
- 提交回答
- 获取实时评估
- 获取面试报告
- 查询学习计划
- 完成学习任务
- 项目深挖训练
- 设置中心

待增强：

- 简历上传
- 知识库文档上传
- Chunk 查询
- 创建面试会话
- SSE 流式消息
- 结束面试按钮调用 API
- 生成学习计划按钮调用 API
- 设置保存接口

### 3.3 后端待开发

后端已完成接口定义和占位响应，后续建议按以下顺序补真实逻辑。

#### 3.3.1 Spring Boot 基础工程

已完成基础工程：

- Java 21
- Spring Boot 3
- Maven
- 基础包结构
- 统一响应结构
- 第一阶段 API controller/service 骨架
- MockMvc API 契约测试

待完善：

- 全局异常处理
- 参数校验
- 基础配置管理

建议结构：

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

#### 3.3.2 数据库与迁移

已完成：

- Flyway V1 migration 脚本：`backend/src/main/resources/db/migration/V1__init_schema.sql`
- pgvector 扩展声明：`create extension if not exists vector`
- 核心表结构脚本
- 实体与 Repository 骨架，实体表名已对齐 `t_career_*`
- 实体已接入 Lombok，提供 getter、setter 和无参构造
- `jsonb` 字段已改为 `JsonNode` + `@JdbcTypeCode(SqlTypes.JSON)`
- `vector(1536)` 字段已从 JPA 实体映射中剥离，改由 `JdbcTemplate` 专用 Repository 处理
- Mapper 骨架：基于 Spring 组件的手写对象映射层，不引入 MyBatis
- Persistence Service 骨架：封装 Spring Data JPA Repository，供后续业务 service 调用

核心表：

- user_profile
- resume
- resume_project
- knowledge_document
- knowledge_chunk
- interview_session
- interview_message
- answer_evaluation
- interview_report
- learning_plan
- agent_tool_call_log

待联调验证：

- PostgreSQL 16 实例
- pgvector 扩展安装
- Flyway 对真实 PostgreSQL 执行
- Spring Data JPA Repository 启动扫描
- 后端依赖下载完成后的编译、测试和启动验证

#### 3.3.3 文件上传与解析

待完成：

- 简历上传
- 知识库文档上传
- 本地文件存储
- PDF/DOCX/MD/TXT 文本解析
- 文件元数据入库

#### 3.3.4 RAG 主链路

待完成：

- 文档清洗
- Markdown 标题切片
- Chunk metadata
- Embedding 生成
- pgvector 入库
- TopK 向量检索
- Metadata 过滤
- 检索结果返回引用来源

#### 3.3.5 InterviewAgent 主流程

待完成：

- 创建面试会话
- 生成第一题
- 用户提交回答
- EvaluationTool 评估回答
- 判断是否追问
- 生成追问
- 切换下一题
- 结束面试
- 生成报告

#### 3.3.6 SSE 流式输出

待完成：

- 面试消息流式输出
- 评估状态推送
- 报告生成流式输出
- 连接断开处理
- 错误事件处理

#### 3.3.7 报告与学习计划

待完成：

- 面试报告生成
- 模块得分
- 问题复盘
- 薄弱点提取
- 学习计划生成
- 学习任务完成状态

### 3.4 部署与工程化

待完成：

- Dockerfile for frontend
- Dockerfile for backend
- Docker Compose
- PostgreSQL + pgvector 容器
- Redis 容器
- 本地文件 volume
- 环境变量模板
- README 启动说明

### 3.5 后端真实逻辑 Backlog

#### P0：把占位 Service 替换为真实数据库读写

待改造 service：

- `KnowledgeService`
- `ResumeService`
- `InterviewService`
- `LearningPlanService`
- `DashboardService`

目标：

- 查询接口优先从 Repository / PersistenceService 获取数据。
- 创建、提交、完成类接口优先写入数据库。
- 保持现有 API response 字段兼容前端。

#### P0：知识库上传与入库

待完成：

- `POST /api/knowledge/documents/upload` 接收文件和分类。
- 文件保存到本地上传目录。
- `t_career_knowledge_document` 写入上传记录。
- 返回文档 ID、状态、文件元信息。
- 增加上传失败的异常处理和错误响应。

#### P0：知识库解析与 Chunk 入库

待完成：

- 支持 TXT / MD 优先解析。
- 后续补 PDF / DOCX 解析。
- 按标题和长度切分 chunk。
- 写入 `t_career_knowledge_chunk`。
- 更新 `knowledge_document.chunk_count` 和 `status`。

#### P1：RAG 检索真实实现

待完成：

- 接入 EmbeddingModel。
- 调用 embedding 并写入 pgvector。
- 使用 `KnowledgeVectorRepository` 做 `embedding <=> ?::vector` 相似度检索。
- 支持 category、difficulty、tags 等 metadata 过滤。
- 替换当前 `/api/knowledge/retrieval-test` 静态结果。

#### P1：面试主链路落库

待完成：

- `POST /api/interviews` 创建 `t_career_interview_session`。
- 面试官问题写入 `t_career_interview_message`。
- 用户回答写入 `t_career_interview_message`。
- 评估结果写入 `t_career_answer_evaluation`。
- 结束面试时生成 `t_career_interview_report`。

#### P1：报告与学习计划真实生成

待完成：

- 根据评估结果聚合模块得分。
- 生成问题复盘、薄弱点、推荐主题。
- 写入 `t_career_interview_report`。
- 根据报告生成 `t_career_learning_plan`。
- 前端完成任务时更新学习计划状态。

#### P2：SSE 流式输出

待完成：

- `GET /api/interviews/{id}/stream`
- `GET /api/interviews/{id}/report/stream`
- 面试消息流式输出。
- 评估状态推送。
- 报告生成进度推送。
- 断线、超时和错误事件处理。

#### P2：工程化与配置

待完成：

- 环境变量模板。
- 本地上传目录配置。
- Dockerfile。
- Docker Compose。
- PostgreSQL + pgvector + Redis 本地编排。
- README 启动说明。

---

## 4. 当前风险与注意事项

### 4.1 前端不是高保真完成态

当前前端适合用于：

- 页面范围确认
- 后端 API 联调前的 UI 骨架
- 演示产品大致方向

当前前端不适合直接作为最终 UI：

- 视觉密度不够接近原型
- 雷达图效果不足
- 交互联动较弱
- loading、error、empty 状态不完整

### 4.2 后端应先做主链路，不要铺太大

后端 V1 不建议一开始做完整平台能力，应优先打通：

```text
知识库上传
  -> Chunk
  -> Embedding
  -> 检索
  -> 创建面试
  -> 提交回答
  -> 评估
  -> 追问
  -> 报告
  -> 学习计划
```

### 4.3 API 需要保持和前端类型一致

后端实现时需要对齐：

- `docs/04-api-design.md`
- `frontend/src/types/domain.ts`
- `frontend/src/api/http.ts`

如 API 字段命名发生变化，需要同步修改前端类型、API client 和后端契约测试。

---

## 5. 推荐下一步

### Step 1：实现数据库 migration

已完成脚本和实体/Repository 骨架。下一步在安装依赖并准备 PostgreSQL 后验证：

- knowledge_document
- knowledge_chunk
- interview_session
- interview_message
- answer_evaluation
- interview_report
- learning_plan

### Step 2：实现文件上传与解析

完成简历、知识库文档上传，以及 PDF/DOCX/MD/TXT 文本解析。

### Step 3：实现 RAG 检索测试

优先完成知识库上传、切片、embedding 和 `/api/knowledge/retrieval-test`。

原因：

- 这是项目技术亮点。
- 前端已有知识库检索页面。
- 便于尽早验证 pgvector 和 Spring AI 集成。

### Step 4：实现面试主链路

完成：

- `POST /api/interviews`
- `POST /api/interviews/{id}/answer`
- `GET /api/interviews/{id}/latest-evaluation`
- `POST /api/interviews/{id}/finish`
- `GET /api/interviews/{id}/report`

### Step 5：实现 SSE 流式交互

完成面试消息流、评估状态流和报告生成流。

### Step 6：前端从占位 API 联调到真实 API

接口字段尽量保持兼容；如果真实实现调整字段，需要同步更新 `frontend/src/api/client.ts` 和契约测试。

---

## 6. 当前完成度评估

| 模块 | 完成度 | 说明 |
|---|---:|---|
| 产品设计 | 90% | MVP 范围清晰 |
| 技术设计 | 85% | 主体架构清晰，细节可边做边补 |
| API 设计 | 80% | V1 接口已覆盖主链路 |
| 数据库设计 | 80% | 核心表已设计 |
| 前端工程结构 | 90% | 已对齐 React + Vite 架构 |
| 前端页面覆盖 | 80% | 核心页面已覆盖 |
| 前端视觉还原 | 70% | 方向正确，密度和比例待优化 |
| 前端交互完整度 | 70% | 页面已接 API，占位交互已具备，SSE 和完整状态联动待补 |
| 后端实现 | 42% | 已创建 Spring Boot 工程、V1 API 定义、数据库 migration、实体、Repository、Mapper 和 persistence service 骨架，实体表名、Lombok、jsonb/vector 映射策略已补齐，真实业务逻辑待补 |
| 部署工程 | 0% | 尚未开始 |

---

## 7. 阶段判断

当前项目已经完成“设计 + 前端骨架 + API 占位联调”阶段，可以进入“后端真实主链路开发”阶段。

建议后续不要继续大规模扩展前端页面数量，而是优先实现后端知识库上传入库、RAG 和面试 Agent 主链路。前端只做必要修复、视觉优化和真实 API 联调。
