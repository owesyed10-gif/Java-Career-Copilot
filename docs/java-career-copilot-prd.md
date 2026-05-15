# Java Career Copilot PRD

> 文件名：`java-career-copilot-prd.md`  
> 版本：V1.0  
> 项目定位：面向 Java 开发者的 AI 成长与面试训练平台  
> 当前重点：V1 MVP，可在 2~3 周内完成并用于 Gap 期间项目展示  
> 技术主线：Spring Boot + Spring AI + RAG + Agent + PostgreSQL/pgvector + SSE

---

## 1. 项目概述

### 1.1 项目名称

**Java Career Copilot**

副标题：**你的专属 Java 成长教练**

项目不是一个普通的“AI 面试官”，而是一个面向 Java 开发者的成长型 Copilot，围绕“简历解析、知识库、模拟面试、动态追问、复盘报告、学习规划”形成闭环。

---

### 1.2 项目背景

Java 社招准备过程中，开发者通常会遇到以下问题：

1. **八股文很多，但无法形成体系**  
   很多资料是零散的，用户不知道哪些知识点是高频、哪些知识点是自己真正薄弱的。

2. **面试训练缺少真实追问**  
   普通题库只提供题目和答案，无法像真实面试官一样根据回答继续追问。

3. **项目经验很难被系统化深挖**  
   简历里写了支付、退款、分账、MQ、Redis、MySQL，但用户不知道面试官会如何继续追问。

4. **AI 产品容易变成简单套壳**  
   市面上很多 AI 面试工具只是“输入简历 → 生成题目 → 给出评分”，缺少 RAG、Agent 编排、Tool Calling、回答评估和长期学习画像。

5. **Gap 期间需要一个能讲清楚的 AI 工程项目**  
   对 Java 后端求职者来说，一个完整但范围可控的 AI 应用项目，可以证明自己没有停止成长，并且具备 AI 应用落地能力。

---

### 1.3 产品目标

V1 目标：

> 在 2~3 周内完成一个可演示、可写入简历、可支撑面试深挖的 Java Interview / Career Copilot MVP。

核心闭环：

```text
上传简历
  ↓
解析技术栈和项目经历
  ↓
导入 Java 面试知识库
  ↓
选择面试方向
  ↓
Agent 提问 + 用户文字回答
  ↓
Evaluation Tool 评分与发现遗漏点
  ↓
Agent 动态追问
  ↓
生成面试报告与学习计划
```

---

## 2. 产品定位

### 2.1 一句话定位

**Java Career Copilot 是一个基于 RAG + Agent 的 Java 开发者成长平台，帮助用户完成面试训练、项目深挖、能力诊断和学习规划。**

---

### 2.2 不是什么

Java Career Copilot V1 不做以下定位：

- 不是普通 AI 聊天机器人
- 不是简单题库系统
- 不是简历美化工具
- 不是语音视频面试平台
- 不是多 Agent 炫技 Demo
- 不是完整招聘平台

---

### 2.3 是什么

Java Career Copilot 是：

- Java 面试训练工具
- Java 知识库 RAG 系统
- 简历项目深挖工具
- 动态追问 Agent
- 面试复盘与学习规划系统
- Java 后端 + AI 应用工程化项目

---

## 3. 用户画像

### 3.1 核心用户

| 用户类型 | 典型情况 | 核心诉求 |
|---|---|---|
| 1~3 年 Java 开发 | 基础还不系统，项目经验较浅 | 建立知识体系，熟悉面试追问 |
| 3~5 年 Java 开发 | 有项目经验，但表达和系统设计不足 | 项目深挖，补齐中高级问题 |
| Gap 求职者 | 离职后准备社招，担心空窗被质疑 | 证明持续学习和项目产出 |
| 转 AI 应用方向的 Java 开发 | 想从传统后端切入 AI 应用 | 掌握 RAG、Agent、Tool Calling |

---

### 3.2 当前项目优先服务对象

V1 优先服务：

> **3~5 年 Java 后端社招求职者**

重点覆盖：

- Java 基础
- JUC 并发
- JVM
- MySQL
- Redis
- MQ
- Spring Boot
- 项目深挖
- 系统设计入门

---

## 4. 产品版本规划

### 4.1 V1：Interview Copilot MVP

目标：完成面试训练闭环。

周期：2~3 周。

核心功能：

- 简历上传与解析
- Java 知识库管理
- RAG 检索
- 单 Agent + 多 Tool 面试流程
- 动态追问
- 回答评估
- 面试报告
- 学习计划

不做：

- 多 Agent
- 语音面试
- 视频面试
- 知识图谱
- 公司风格面试官
- P5/P6/P7 严格评级

---

### 4.2 V2：Real Interview Simulation

目标：增强真实面试体验。

新增能力：

- Observer Agent
- 语音面试
- 实时转写
- 公司面试模式
- 面经知识库
- 学习进度追踪
- Prompt 版本管理
- 更细粒度能力画像

V2 架构：

```text
InterviewAgent + ObserverAgent + Tool Calling + RAG
```

---

### 4.3 V3：Java Career Growth Platform

目标：从面试工具升级为职业成长平台。

新增能力：

- 多 Agent 协作
- Career Agent 职业规划
- Coach Agent 学习指导
- JD 匹配分析
- AI 简历优化
- 成长路线规划
- 职级能力模型
- 长期学习档案

V3 架构：

```text
InterviewerAgent
ObserverAgent
CoachAgent
CareerAgent
LearningPlannerAgent
```

---

## 5. 核心业务流程

### 5.1 新用户首次使用流程

```mermaid
flowchart TD
    A[进入系统] --> B[上传简历]
    B --> C[系统解析简历]
    C --> D[生成技术栈画像]
    D --> E[导入或选择知识库]
    E --> F[选择面试方向]
    F --> G[开始模拟面试]
    G --> H[动态追问]
    H --> I[生成面试报告]
    I --> J[生成学习计划]
```

---

### 5.2 面试训练流程

```mermaid
flowchart TD
    A[创建面试会话] --> B[选择面试方向]
    B --> C[InterviewAgent 生成第一题]
    C --> D[用户文字回答]
    D --> E[EvaluationTool 评估回答]
    E --> F{是否需要追问}
    F -->|是| G[生成追问问题]
    G --> D
    F -->|否| H{是否还有模块}
    H -->|是| C
    H -->|否| I[生成复盘报告]
```

---

### 5.3 RAG 检索流程

```mermaid
flowchart TD
    A[用户问题/当前面试主题] --> B[Query Rewrite]
    B --> C[向量检索 pgvector]
    B --> D[关键词检索]
    C --> E[TopK 合并]
    D --> E
    E --> F[Metadata 过滤]
    F --> G[上下文组装]
    G --> H[传给 LLM]
    H --> I[生成问题/标准答案/评估参考]
```

---

## 6. 功能模块设计

## 6.1 Dashboard 首页

### 6.1.1 功能目标

让用户快速看到当前面试准备状态。

### 6.1.2 核心内容

- 综合能力分
- 今日训练任务
- 最近面试记录
- 能力雷达图
- 薄弱模块提醒
- 学习计划进度

### 6.1.3 关键指标

| 指标 | 说明 |
|---|---|
| 综合评分 | 根据最近 N 次面试评估计算 |
| 连续训练天数 | 用户持续使用情况 |
| 今日任务数 | 学习计划中当天待完成任务 |
| 薄弱模块 | 低于阈值的知识模块 |

---

## 6.2 简历中心

### 6.2.1 功能目标

解析用户简历，提取技术栈、项目经历和可追问点。

### 6.2.2 支持格式

- PDF
- DOCX
- Markdown
- TXT

### 6.2.3 解析字段

| 字段 | 说明 |
|---|---|
| 基础信息 | 姓名、年限、岗位方向 |
| 技术栈 | Java、Spring、Redis、MQ 等 |
| 项目列表 | 项目名称、业务背景、职责 |
| 项目关键词 | 支付、退款、分账、幂等、补偿等 |
| 风险点 | 表述空泛、量化不足、技术深度不足 |
| 追问点 | 面试官可能继续深挖的问题 |

### 6.2.4 输出 Resume Profile

```json
{
  "experience_years": 4,
  "target_role": "Java后端研发工程师",
  "skills": ["Java", "Spring Boot", "Redis", "Kafka", "MySQL"],
  "projects": [
    {
      "name": "寄件交易系统",
      "keywords": ["订单", "支付", "退款", "分账", "幂等", "状态机"],
      "risk_points": ["资金一致性需要讲清楚", "MQ重复消费需要准备案例"],
      "deep_dive_questions": ["如何防止重复退款？", "分账失败如何补偿？"]
    }
  ]
}
```

---

## 6.3 AI 面试中心

### 6.3.1 功能目标

通过 Agent 模拟技术面试，支持动态追问和实时评估。

### 6.3.2 面试类型

| 类型 | 说明 |
|---|---|
| Java 基础面试 | 集合、异常、泛型、IO、反射 |
| JUC 并发面试 | AQS、线程池、锁、ThreadLocal |
| JVM 面试 | 内存模型、GC、类加载、排查 |
| MySQL 面试 | 索引、事务、锁、SQL优化 |
| Redis 面试 | 缓存、数据结构、持久化、高可用 |
| MQ 面试 | Kafka、消息可靠性、重复消费、堆积 |
| 项目深挖 | 基于简历项目追问 |
| 系统设计 | 订单、支付、秒杀、任务调度等 |

### 6.3.3 面试会话状态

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

---

## 6.4 动态追问

### 6.4.1 功能目标

根据用户回答质量决定是否追问，而不是机械切换下一题。

### 6.4.2 判断依据

- 是否命中核心知识点
- 是否缺失关键机制
- 是否存在明显错误
- 是否只会背定义但不会结合项目
- 是否需要进入源码/场景/排查维度

### 6.4.3 示例

问题：

> HashMap 底层结构是什么？

用户回答：

> 数组加链表。

Evaluation Tool 输出：

```json
{
  "score": 45,
  "hit_points": ["数组", "链表"],
  "missing_points": ["红黑树", "扩容机制", "线程安全", "JDK8变化"],
  "follow_up_needed": true,
  "follow_up_question": "JDK8中HashMap什么时候会树化？为什么树化阈值是8？"
}
```

Agent 继续追问。

---

## 6.5 回答评估

### 6.5.1 输出结构

```json
{
  "score": 78,
  "level": "basic_pass",
  "hit_points": ["索引结构", "B+树", "回表"],
  "missing_points": ["最左前缀", "覆盖索引", "索引下推"],
  "wrong_points": [],
  "suggestion": "回答有基础概念，但缺少优化场景和项目案例。",
  "follow_up_needed": true,
  "follow_up_question": "你项目中遇到过慢SQL吗？当时怎么定位和优化？"
}
```

### 6.5.2 评分维度

| 维度 | 权重 | 说明 |
|---|---:|---|
| 准确性 | 35% | 是否有明显错误 |
| 完整性 | 25% | 是否覆盖核心点 |
| 深度 | 20% | 是否能讲机制、源码、原理 |
| 项目结合 | 15% | 是否能结合真实业务 |
| 表达结构 | 5% | 是否清晰、有层次 |

---

## 6.6 知识库中心

### 6.6.1 功能目标

管理 Java 面试知识资料，为 RAG 检索提供数据源。

### 6.6.2 V1 知识库分类

- Java 基础
- JUC 并发
- JVM
- MySQL
- Redis
- MQ
- Spring Boot
- 项目经验

### 6.6.3 文档处理流程

```mermaid
flowchart TD
    A[上传文档] --> B[文本提取]
    B --> C[清洗 Markdown]
    C --> D[Chunk 切片]
    D --> E[生成 Embedding]
    E --> F[写入 knowledge_chunk]
    F --> G[可用于检索]
```

### 6.6.4 Chunk Metadata

```json
{
  "category": "Redis",
  "topic": "缓存击穿",
  "difficulty": "middle",
  "source": "用户上传文档",
  "tags": ["缓存", "互斥锁", "逻辑过期"],
  "question_type": "scenario"
}
```

---

## 6.7 项目深挖

### 6.7.1 功能目标

针对简历中的项目经历生成真实面试追问。

### 6.7.2 输入

- 简历项目描述
- 项目关键词
- 用户目标岗位
- 面试方向

### 6.7.3 输出

- 项目画像
- 项目风险点
- 项目亮点
- 高频追问
- 推荐回答框架

### 6.7.4 示例问题

支付/退款/分账项目：

- 支付回调重复通知如何处理？
- 订单支付成功但订单状态未更新怎么办？
- 退款失败如何补偿？
- 如何防止重复退款？
- 分账失败如何重试？
- MQ 重复消费如何保证幂等？
- 状态机如何设计？
- 对账怎么做？

---

## 6.8 学习计划

### 6.8.1 功能目标

根据面试报告生成学习计划。

### 6.8.2 支持计划

- 7 天冲刺计划
- 30 天系统计划
- 自定义计划

### 6.8.3 计划内容

| 字段 | 说明 |
|---|---|
| 日期 | 第几天 |
| 学习模块 | JVM / Redis / MQ 等 |
| 任务列表 | 阅读、背诵、模拟面试 |
| 推荐资料 | 来自知识库 |
| 完成状态 | 待完成 / 已完成 |

---

## 6.9 面试报告

### 6.9.1 功能目标

面试结束后输出结构化复盘。

### 6.9.2 报告内容

- 总分
- 各模块得分
- 问题列表
- 每题回答评价
- 命中知识点
- 遗漏知识点
- 错误知识点
- 高频薄弱点
- 推荐复习内容
- 下一次训练建议

---

## 7. Agent 设计

## 7.1 V1 架构选择

V1 采用：

```text
单 Agent + 多 Tool + RAG
```

不使用多 Agent。

原因：

- V1 面试流程目标单一
- 会话上下文连续
- 决策权应统一
- 降低状态同步复杂度
- 更容易在 2~3 周内完成 MVP

---

## 7.2 V1 Agent 架构

```mermaid
flowchart TD
    A[InterviewAgent] --> B[ResumeTool]
    A --> C[RAGSearchTool]
    A --> D[QuestionTool]
    A --> E[EvaluationTool]
    A --> F[ReportTool]
    A --> G[LearningPlanTool]
```

### InterviewAgent 职责

- 控制面试流程
- 判断当前阶段
- 决定提问方向
- 调用 RAG 获取参考知识
- 调用 EvaluationTool 评估回答
- 决定是否追问
- 生成最终总结

### Tool 职责

| Tool | 职责 |
|---|---|
| ResumeTool | 解析简历，提取技能和项目 |
| RAGSearchTool | 检索知识库 |
| QuestionTool | 根据主题生成问题 |
| EvaluationTool | 评估用户回答 |
| ReportTool | 生成面试报告 |
| LearningPlanTool | 生成学习计划 |

---

## 7.3 V2 Agent 架构

V2 增加 Observer Agent。

```text
InterviewAgent：负责提问和流程推进
ObserverAgent：负责实时观察、评分、发现遗漏点
```

适合语音面试和更真实的实时评估。

---

## 7.4 V3 Agent 架构

V3 多 Agent：

| Agent | 职责 |
|---|---|
| InterviewerAgent | 模拟面试官 |
| ObserverAgent | 实时评分和分析 |
| CoachAgent | 学习建议 |
| CareerAgent | 职业规划 |
| LearningPlannerAgent | 学习计划拆解 |

---

## 8. RAG 设计

## 8.1 文档切片策略

V1 推荐：

- 按 Markdown 标题切分
- 每个 Chunk 500~800 字
- 保留标题路径
- 重叠 100~150 字
- Metadata 中记录模块、主题、难度、标签

---

## 8.2 检索策略

V1：

```text
向量检索 TopK + Metadata 过滤
```

V2：

```text
向量检索 + 关键词检索 + Rerank
```

---

## 8.3 防幻觉策略

- 回答必须引用知识库片段
- 面试题生成时带上知识点来源
- 标准答案优先来自知识库
- 评估结果区分“知识库依据”和“模型推理”
- 对不确定内容标记“低置信度”

---

## 9. 技术架构

### 9.1 后端技术栈

| 类型 | 技术 |
|---|---|
| 主框架 | Spring Boot 3 |
| AI 框架 | Spring AI |
| 数据库 | PostgreSQL |
| 向量扩展 | pgvector |
| 缓存 | Redis |
| 文档解析 | Apache Tika / PDFBox |
| 流式输出 | SSE |
| 部署 | Docker Compose |

---

### 9.2 前端技术栈

| 类型 | 技术 |
|---|---|
| 框架 | Vue3 或 React |
| 语言 | TypeScript |
| 状态管理 | Pinia / Zustand |
| UI 组件 | Naive UI / Ant Design / shadcn 风格 |
| 图表 | ECharts / Recharts |
| Markdown | markdown-it / react-markdown |

---

### 9.3 系统部署结构

```mermaid
flowchart TD
    A[Frontend] --> B[Spring Boot API]
    B --> C[PostgreSQL + pgvector]
    B --> D[Redis]
    B --> E[LLM Provider]
    B --> F[Embedding Model]
    B --> G[Object Storage Optional]
```

---

## 10. 数据模型

### 10.1 核心表

```text
user_profile
resume
resume_project
resume_skill
knowledge_document
knowledge_chunk
interview_session
interview_question
interview_answer
evaluation_result
interview_report
learning_plan
learning_task
agent_tool_call_log
```

---

### 10.2 knowledge_document

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 主键 |
| title | varchar | 文档标题 |
| category | varchar | 分类 |
| source_type | varchar | 上传/内置 |
| file_url | varchar | 文件地址 |
| status | varchar | 解析状态 |
| created_at | timestamp | 创建时间 |

---

### 10.3 knowledge_chunk

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 主键 |
| document_id | bigint | 文档ID |
| chunk_text | text | 切片文本 |
| embedding | vector | 向量 |
| category | varchar | 分类 |
| topic | varchar | 主题 |
| tags | jsonb | 标签 |
| metadata | jsonb | 元数据 |
| created_at | timestamp | 创建时间 |

---

### 10.4 interview_session

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 主键 |
| user_id | bigint | 用户ID |
| title | varchar | 面试标题 |
| interview_type | varchar | 面试类型 |
| status | varchar | 状态 |
| total_score | int | 总分 |
| started_at | timestamp | 开始时间 |
| finished_at | timestamp | 结束时间 |

---

### 10.5 evaluation_result

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 主键 |
| answer_id | bigint | 回答ID |
| score | int | 分数 |
| hit_points | jsonb | 命中点 |
| missing_points | jsonb | 遗漏点 |
| wrong_points | jsonb | 错误点 |
| follow_up_needed | boolean | 是否追问 |
| follow_up_question | text | 推荐追问 |
| suggestion | text | 建议 |

---

## 11. API 设计草案

### 11.1 简历

```http
POST /api/resumes/upload
GET  /api/resumes/{id}
POST /api/resumes/{id}/analyze
GET  /api/resumes/{id}/deep-dive-questions
```

### 11.2 知识库

```http
POST /api/knowledge/documents/upload
GET  /api/knowledge/documents
GET  /api/knowledge/documents/{id}/chunks
POST /api/knowledge/search
POST /api/knowledge/retrieval-test
```

### 11.3 面试

```http
POST /api/interviews
GET  /api/interviews/{id}
POST /api/interviews/{id}/answer
GET  /api/interviews/{id}/stream
POST /api/interviews/{id}/finish
GET  /api/interviews/{id}/report
```

### 11.4 学习计划

```http
POST /api/learning-plans/generate
GET  /api/learning-plans
PATCH /api/learning-tasks/{id}/complete
```

---

## 12. 开发排期

### Week 1：基础框架 + RAG

- 搭建前后端工程
- PostgreSQL + pgvector 初始化
- 文档上传
- Markdown/PDF 文本解析
- Chunk 切片
- Embedding 入库
- TopK 检索接口
- 知识库管理页

### Week 2：Interview Agent

- 简历上传与解析
- InterviewAgent 状态机
- QuestionTool
- EvaluationTool
- 动态追问
- SSE 流式输出
- 面试进行页

### Week 3：报告 + 学习计划 + 打磨

- 面试报告生成
- 学习计划生成
- Dashboard 数据展示
- 项目深挖页
- UI 优化
- Docker Compose 部署
- README 与演示数据

---

## 13. 简历描述建议

```text
Java Career Copilot｜Java 开发者 AI 成长平台

基于 Spring Boot + Spring AI + PostgreSQL/pgvector 构建面向 Java 开发者的智能面试训练系统，支持简历解析、Java 知识库 RAG 检索、单 Agent 面试流程编排、动态追问、回答评估、复盘报告与学习计划生成。

项目采用单 Agent + 多 Tool 架构，将简历解析、知识检索、题目生成、回答评估、报告生成拆分为独立工具，由 InterviewAgent 统一调度；通过向量检索和知识库增强提升问题生成与回答评估准确性，并基于 SSE 实现流式交互体验。
```

---

## 14. V1 成功标准

V1 达到以下效果即可认为成功：

- 可以上传简历并解析出项目和技术栈
- 可以上传 Java 知识文档并完成向量化
- 可以根据知识库生成问题
- 可以进行至少 10 轮文字模拟面试
- 可以根据回答动态追问
- 可以生成结构化面试报告
- 可以生成 7 天学习计划
- 可以通过 Docker Compose 本地启动
- 可以录制 3~5 分钟项目演示视频

---

## 15. 范围控制原则

V1 必须控制范围。

坚决不做：

- 多 Agent 炫技
- 复杂知识图谱
- 语音视频面试
- 社区功能
- 企业招聘功能
- 大而全题库系统

优先做深：

- RAG
- 动态追问
- 项目深挖
- 回答评估
- 复盘报告
