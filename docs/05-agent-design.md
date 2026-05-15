# 05. Agent 设计

## V1 架构选择

Java Career Copilot V1 使用：

```text
单 InterviewAgent + 多 Tool + RAG
```

不使用多 Agent。

原因：

- V1 面试流程目标单一。
- 会话上下文连续。
- 决策权集中更容易调试。
- 状态同步复杂度低。
- 更容易在 2~4 周内完成 MVP。

## Agent 总体结构

```text
InterviewAgent
  -> ResumeTool
  -> RAGSearchTool
  -> QuestionTool
  -> EvaluationTool
  -> ReportTool
  -> LearningPlanTool
```

V1 中 Tool 是普通 Spring Bean，由 InterviewAgent 显式调用。

## InterviewAgent 职责

InterviewAgent 是面试流程控制器，职责包括：

- 创建面试上下文。
- 控制面试状态流转。
- 根据面试方向决定提问策略。
- 调用 RAGSearchTool 获取参考知识。
- 调用 QuestionTool 生成问题和追问。
- 调用 EvaluationTool 评估用户回答。
- 判断是否继续追问。
- 判断是否进入下一题。
- 判断是否结束面试。
- 调用 ReportTool 生成报告。

## InterviewAgent 状态机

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
| EVALUATING | 不需追问且未达到题数 | QUESTIONING |
| EVALUATING | 达到题数 | SUMMARY |
| SUMMARY | ReportTool 完成 | FINISHED |

## 状态处理流程

```text
创建面试
  -> 加载简历画像
  -> 检索知识库
  -> 生成第一题
  -> 等待用户回答
  -> 评估回答
  -> 判断是否追问
  -> 追问或下一题
  -> 达到轮数后生成报告
```

## ResumeTool

### 职责

- 读取简历解析结果。
- 提取技能栈。
- 提取项目经历。
- 提取风险点和可追问点。
- 为项目深挖面试提供上下文。

### 输入

```json
{
  "resumeId": 1
}
```

### 输出

```json
{
  "experienceYears": 4,
  "targetRole": "Java后端研发工程师",
  "skills": ["Java", "Spring Boot", "Redis", "Kafka"],
  "projects": [
    {
      "name": "支付系统",
      "keywords": ["支付", "退款", "幂等", "MQ"],
      "riskPoints": ["资金一致性需要讲清楚"],
      "deepDiveQuestions": ["如何防止重复退款？"]
    }
  ]
}
```

## RAGSearchTool

### 职责

- 根据面试主题检索知识库。
- 返回相关 Chunk。
- 返回引用来源。
- 为题目生成和回答评估提供依据。

### 输入

```json
{
  "query": "HashMap底层结构",
  "category": "Java",
  "difficulty": "MIDDLE",
  "topK": 5
}
```

### 输出

```json
{
  "chunks": [
    {
      "chunkId": 12,
      "titlePath": "Java > 集合 > HashMap",
      "content": "HashMap 在 JDK8 中由数组、链表、红黑树组成...",
      "score": 0.91
    }
  ],
  "citations": [
    {
      "chunkId": 12,
      "documentTitle": "Java基础高频面试.md",
      "titlePath": "Java > 集合 > HashMap"
    }
  ]
}
```

## QuestionTool

### 职责

- 生成主问题。
- 生成追问问题。
- 根据知识库上下文生成 expectedPoints。
- 根据简历项目生成项目深挖问题。

### 输入

```json
{
  "interviewType": "JAVA_BASIC",
  "difficulty": "MIDDLE",
  "resumeProfile": {},
  "ragContext": []
}
```

### 输出

```json
{
  "question": "请介绍一下 HashMap 的底层结构。",
  "expectedPoints": ["数组", "链表", "红黑树", "扩容机制"],
  "questionType": "MAIN",
  "citations": []
}
```

## EvaluationTool

### 职责

- 评估用户回答质量。
- 输出分数。
- 输出命中点、遗漏点、错误点。
- 判断是否需要追问。
- 生成追问建议。
- 返回知识库依据。

### 输入

```json
{
  "question": "HashMap底层结构是什么？",
  "answer": "数组加链表。",
  "expectedPoints": ["数组", "链表", "红黑树", "扩容机制"],
  "ragContext": []
}
```

### 输出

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

### 评分权重

| 维度 | 权重 |
|---|---:|
| 准确性 | 35% |
| 完整性 | 25% |
| 深度 | 20% |
| 项目结合 | 15% |
| 表达结构 | 5% |

## ReportTool

### 职责

- 汇总面试消息。
- 汇总每题评估结果。
- 计算总分和模块分。
- 提取薄弱点。
- 生成下一次训练建议。

### 输入

```json
{
  "sessionId": 100,
  "messages": [],
  "evaluations": []
}
```

### 输出

```json
{
  "totalScore": 78,
  "summary": "整体达到中级水平，但 JVM 和并发深度不足。",
  "moduleScores": {
    "Java基础": 80,
    "Redis": 75,
    "JVM": 62
  },
  "weaknessPoints": ["HashMap扩容", "ThreadLocal内存泄漏"],
  "questionReviews": [],
  "nextSuggestions": []
}
```

## LearningPlanTool

### 职责

- 根据面试报告薄弱点生成学习计划。
- 支持 7 天冲刺计划。
- 支持 30 天系统计划。
- 推荐知识库资料。

### 输入

```json
{
  "reportId": 300,
  "planType": "SEVEN_DAYS",
  "weaknessPoints": ["JVM内存模型", "GC算法"]
}
```

### 输出

```json
{
  "title": "7天JVM冲刺计划",
  "days": [
    {
      "day": 1,
      "topic": "JVM内存模型",
      "tasks": ["阅读知识库材料", "整理回答框架", "完成专项面试"],
      "recommendedChunks": []
    }
  ]
}
```

## Agent 调用日志

每次 Tool 调用写入 `agent_tool_call_log`：

```json
{
  "agentName": "InterviewAgent",
  "toolName": "EvaluationTool",
  "inputJson": {},
  "outputJson": {},
  "status": "SUCCESS",
  "latencyMs": 1230,
  "modelName": "gpt-4.1-mini"
}
```

这样可以在演示中说明系统具备工程化可观测能力。
