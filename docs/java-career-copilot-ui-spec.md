# Java Career Copilot UI Spec

> 文件名：`java-career-copilot-ui-spec.md`  
> 版本：V1.0  
> 用途：交给 Codex / Cursor / Claude Code 解析并完成前端页面开发  
> 设计目标：不是后台管理系统，而是 AI Copilot 产品界面  
> 推荐风格：Claude + Cursor + Notion + Linear

---

## 1. UI 设计原则

### 1.1 产品气质

Java Career Copilot 的 UI 不应像传统管理后台，而应像一个专业的 AI 工作台。

关键词：

- 专业
- 克制
- 科技感
- 信息密度适中
- 对话体验清晰
- 数据分析可视化
- 面向开发者

---

### 1.2 视觉风格

推荐采用深色模式优先。

主色：

```text
Background: #0B1020
Panel:      #111827
Card:       #161E2E
Border:     #263244
Primary:    #6D7DFF
Accent:     #22D3EE
Success:    #22C55E
Warning:    #F59E0B
Danger:     #EF4444
Text Main:  #F8FAFC
Text Sub:   #94A3B8
```

---

### 1.3 布局原则

整体采用：

```text
顶部栏 + 左侧导航 + 主内容区
```

核心面试页采用：

```text
左侧问题列表 + 中间对话区 + 右侧实时分析区
```

---

### 1.4 Codex 前端实现建议

推荐技术栈：

```text
React + TypeScript + Vite
Tailwind CSS
shadcn/ui 风格组件
React Router
Zustand
Recharts
react-markdown
```

或者：

```text
Vue3 + TypeScript + Vite
Naive UI
Pinia
Vue Router
ECharts
```

如果由 Codex 生成，建议优先 React + Tailwind，因为更容易生成接近 Cursor / Linear 的现代 AI 产品界面。

---

## 2. 信息架构

### 2.1 页面树

```text
Java Career Copilot

├── Dashboard 首页
│
├── Interview AI面试中心
│   ├── InterviewCreate 创建面试
│   ├── InterviewRoom 面试进行页
│   ├── InterviewHistory 面试历史
│   └── InterviewReport 面试报告
│
├── Resume 简历中心
│   ├── ResumeUpload 简历上传
│   ├── ResumeAnalysis 简历解析结果
│   └── ResumeRisk 简历风险分析
│
├── ProjectDeepDive 项目深挖
│   ├── ProjectList 项目列表
│   ├── ProjectProfile 项目画像
│   └── ProjectTraining 深挖训练
│
├── KnowledgeBase 知识库中心
│   ├── DocumentList 文档管理
│   ├── ChunkViewer Chunk查看
│   ├── RetrievalTest 检索测试
│   └── EmbeddingViewer Embedding查看
│
├── Learning 学习中心
│   ├── LearningPlan 学习计划
│   ├── TodayTasks 今日任务
│   └── LearningHistory 学习记录
│
├── GrowthProfile 成长画像
│   ├── AbilityRadar 能力雷达
│   ├── TrendAnalysis 趋势分析
│   └── SkillMap 技术栈画像
│
└── Settings 设置中心
```

---

### 2.2 路由设计

```text
/                           Dashboard
/interviews                 面试中心
/interviews/create          创建面试
/interviews/:id             面试进行页
/interviews/:id/report      面试报告
/interviews/history         面试历史

/resumes                    简历中心
/resumes/upload             简历上传
/resumes/:id/analysis       简历解析
/resumes/:id/risk           简历风险

/projects                   项目深挖
/projects/:id               项目画像
/projects/:id/training      项目深挖训练

/knowledge                  知识库中心
/knowledge/documents        文档管理
/knowledge/documents/:id    文档详情/Chunk
/knowledge/retrieval-test   检索测试

/learning                   学习中心
/learning/plan              学习计划
/learning/today             今日任务
/learning/history           学习记录

/growth                     成长画像
/settings                   设置
```

---

## 3. 全局布局

### 3.1 AppShell

所有页面共用 AppShell。

```text
┌────────────────────────────────────────────────────────────┐
│ TopBar                                                     │
│ Logo: Java Career Copilot     Search        User Avatar     │
├───────────────┬────────────────────────────────────────────┤
│ Sidebar       │ Main Content                                │
│               │                                             │
│ Dashboard     │                                             │
│ Interviews    │                                             │
│ Resume        │                                             │
│ Projects      │                                             │
│ Knowledge     │                                             │
│ Learning      │                                             │
│ Growth        │                                             │
│ Settings      │                                             │
│               │                                             │
└───────────────┴────────────────────────────────────────────┘
```

### 3.2 Sidebar 菜单

菜单项：

| 菜单 | 图标建议 | 路由 |
|---|---|---|
| Dashboard | Home | / |
| AI 面试 | MessageCircle | /interviews |
| 简历中心 | FileText | /resumes |
| 项目深挖 | FolderSearch | /projects |
| 知识库 | Database | /knowledge |
| 学习中心 | BookOpen | /learning |
| 成长画像 | Radar | /growth |
| 设置 | Settings | /settings |

---

## 4. Dashboard 首页

### 4.1 页面目标

让用户一眼看到：

- 当前能力水平
- 最近训练情况
- 薄弱点
- 今日任务
- 下一步建议

---

### 4.2 页面布局

```text
┌────────────────────────────────────────────────────────────┐
│ Dashboard                                                  │
│ 你的 Java 成长状态概览                                      │
├──────────────┬──────────────┬──────────────┬──────────────┤
│ 综合评分 78  │ 今日任务 5   │ 连续训练 12  │ 面试次数 32  │
├──────────────────────────────┬─────────────────────────────┤
│ 能力雷达图                    │ 今日推荐训练                 │
│ Java / JVM / Redis / MQ       │ 1. JVM 内存模型               │
│ MySQL / 项目 / 系统设计        │ 2. Redis 缓存击穿              │
├──────────────────────────────┴─────────────────────────────┤
│ 最近面试记录                                                │
│ Java基础面试  78分   2026-06-13                             │
│ Redis专项面试 82分   2026-06-12                             │
└────────────────────────────────────────────────────────────┘
```

---

### 4.3 卡片组件

#### StatCard

字段：

```ts
interface StatCardProps {
  title: string;
  value: string | number;
  desc?: string;
  trend?: 'up' | 'down' | 'flat';
}
```

---

### 4.4 交互

- 点击“今日推荐训练”进入 `/interviews/create`
- 点击最近面试记录进入对应报告页
- 点击薄弱点标签进入学习计划页

---

## 5. AI 面试中心

## 5.1 InterviewCreate 创建面试页

### 页面目标

让用户选择面试方向、难度和是否基于简历。

### 页面线框

```text
┌────────────────────────────────────────────────────────────┐
│ 创建模拟面试                                                │
├────────────────────────────────────────────────────────────┤
│ 选择面试方向                                                │
│ [Java基础] [JUC并发] [JVM] [MySQL] [Redis] [MQ]             │
│ [项目深挖] [系统设计]                                       │
│                                                            │
│ 面试难度                                                    │
│ ○ 初级  ○ 中级  ○ 高级                                      │
│                                                            │
│ 是否结合简历                                                │
│ [✓] 使用已解析简历生成个性化问题                            │
│                                                            │
│ 面试轮数                                                    │
│ [ 10 ] 道主问题                                             │
│                                                            │
│                  [开始面试]                                 │
└────────────────────────────────────────────────────────────┘
```

### 交互

1. 用户选择面试方向。
2. 用户选择难度。
3. 如果选择项目深挖，则必须先上传简历。
4. 点击开始面试，调用 `POST /api/interviews`。
5. 创建成功后跳转 `/interviews/:id`。

---

## 5.2 InterviewRoom 面试进行页

### 页面目标

这是项目最核心页面。需要体现 AI Copilot、动态追问、实时分析。

### 页面布局

```text
┌────────────────────────────────────────────────────────────────────────────┐
│ Java高级开发模拟面试                                      进行中  08:23     │
├───────────────┬──────────────────────────────────────┬─────────────────────┤
│ 问题列表       │ 对话区                                │ 实时分析             │
│               │                                      │                     │
│ Q1 HashMap    │ AI面试官：                             │ 当前得分             │
│ Q2 Redis      │ 请介绍一下 HashMap 的底层结构。          │ 72 / 100             │
│ Q3 MQ         │                                      │                     │
│               │ 用户：                                │ 命中知识点           │
│               │ HashMap 是数组加链表...                │ ✓ 数组               │
│               │                                      │ ✓ 链表               │
│               │ AI面试官：                             │ ✓ 哈希定位           │
│               │ 那 JDK8 中为什么引入红黑树？             │                     │
│               │                                      │ 遗漏知识点           │
│               │ [输入你的回答...]                       │ ✗ 红黑树             │
│               │                                      │ ✗ 扩容机制           │
│               │ [提交回答] [结束面试]                    │ ✗ 线程安全           │
└───────────────┴──────────────────────────────────────┴─────────────────────┘
```

---

### 区域说明

#### 左侧：QuestionTimeline

显示当前面试的问题进度。

状态：

- 未开始
- 已回答
- 追问中
- 已完成

#### 中间：InterviewChat

包含：

- AI 提问
- 用户回答
- AI 追问
- SSE 流式输出
- Markdown 渲染

#### 右侧：LiveEvaluationPanel

实时展示：

- 当前得分
- 命中知识点
- 遗漏知识点
- 推荐追问
- 建议回答方向

---

### 交互流程

```mermaid
sequenceDiagram
    participant U as User
    participant FE as Frontend
    participant API as Backend
    participant Agent as InterviewAgent
    participant Eval as EvaluationTool

    U->>FE: 输入回答
    FE->>API: POST /api/interviews/{id}/answer
    API->>Agent: 处理回答
    Agent->>Eval: 评估回答
    Eval-->>Agent: 返回评分/遗漏/追问建议
    Agent-->>API: 返回下一步动作
    API-->>FE: SSE 流式输出
    FE-->>U: 展示追问和实时分析
```

---

### 页面状态

| 状态 | UI表现 |
|---|---|
| loading | 中间显示 skeleton，右侧分析区置灰 |
| streaming | AI 回答逐字输出，提交按钮 disabled |
| waiting_user | 输入框可用 |
| evaluating | 右侧显示“正在分析回答” |
| finished | 显示“查看报告”按钮 |
| error | 显示重试按钮 |

---

## 5.3 InterviewHistory 面试历史页

### 页面布局

```text
┌────────────────────────────────────────────────────────────┐
│ 面试历史                                                    │
├────────────────────────────────────────────────────────────┤
│ 筛选： [全部] [Java] [Redis] [项目深挖] [系统设计]           │
│                                                            │
│ Java基础模拟面试    78分    10题    2026-06-13   [查看报告] │
│ Redis专项面试       82分    8题     2026-06-12   [查看报告] │
│ 项目深挖面试        75分    12题    2026-06-11   [查看报告] │
└────────────────────────────────────────────────────────────┘
```

---

## 5.4 InterviewReport 面试报告页

### 页面布局

```text
┌────────────────────────────────────────────────────────────┐
│ 面试报告：Java基础模拟面试                                  │
├──────────────┬──────────────┬──────────────┬──────────────┤
│ 总分 78      │ 题目 10      │ 追问 6       │ 薄弱点 4     │
├──────────────────────────────┬─────────────────────────────┤
│ 模块得分                      │ 薄弱点 Top5                  │
│ Java基础 80                   │ 1. HashMap扩容               │
│ JVM 62                        │ 2. ThreadLocal内存泄漏        │
│ Redis 75                      │ 3. Kafka重复消费              │
├──────────────────────────────┴─────────────────────────────┤
│ 逐题复盘                                                    │
│ Q1 HashMap底层结构是什么？                                  │
│ 得分：72                                                    │
│ 命中：数组、链表                                             │
│ 遗漏：红黑树、扩容、线程安全                                  │
│ 推荐回答：...                                                │
└────────────────────────────────────────────────────────────┘
```

交互：

- 点击薄弱点进入学习计划
- 点击逐题复盘展开详情
- 点击“重新训练”创建同类型面试

---

## 6. 简历中心

## 6.1 ResumeUpload 简历上传页

```text
┌────────────────────────────────────────────────────────────┐
│ 简历中心                                                    │
├────────────────────────────────────────────────────────────┤
│ 上传你的 Java 简历                                          │
│                                                            │
│ ┌────────────────────────────────────────────────────────┐ │
│ │ 拖拽 PDF / DOCX / Markdown 到这里                       │ │
│ │ 或点击选择文件                                          │ │
│ └────────────────────────────────────────────────────────┘ │
│                                                            │
│ [开始解析]                                                  │
└────────────────────────────────────────────────────────────┘
```

交互：

1. 拖拽上传文件。
2. 前端校验文件类型和大小。
3. 调用 `/api/resumes/upload`。
4. 上传后调用 `/api/resumes/{id}/analyze`。
5. 跳转解析结果页。

---

## 6.2 ResumeAnalysis 简历解析页

```text
┌────────────────────────────────────────────────────────────┐
│ 简历解析结果                                                │
├─────────────────────┬──────────────────────────────────────┤
│ 技术栈               │ 项目经历                              │
│ Java                 │ 快递100寄件业务体系                    │
│ Spring Boot          │ - 订单                                │
│ Redis                │ - 支付                                │
│ Kafka                │ - 退款                                │
│ MySQL                │ - 分账                                │
├─────────────────────┴──────────────────────────────────────┤
│ 可追问点                                                    │
│ 1. 如何保证支付回调幂等？                                   │
│ 2. 退款失败如何补偿？                                       │
│ 3. MQ重复消费如何处理？                                     │
└────────────────────────────────────────────────────────────┘
```

---

## 6.3 ResumeRisk 简历风险页

展示：

- 项目描述是否空泛
- 技术点是否过度堆砌
- 量化指标是否可信
- 是否容易被深挖穿
- 建议优化方向

页面结构：

```text
┌────────────────────────────────────────────────────────────┐
│ 简历风险分析                                                │
├────────────────────────────────────────────────────────────┤
│ 风险等级：中                                                │
│                                                            │
│ 风险1：分账项目描述偏业务，技术设计需补充                    │
│ 建议：补充状态机、失败重试、异常补偿、幂等设计               │
│                                                            │
│ 风险2：MQ使用描述较少，可能被追问重复消费和消息堆积           │
│ 建议：准备实际案例和排查链路                                │
└────────────────────────────────────────────────────────────┘
```

---

## 7. 项目深挖

## 7.1 ProjectList 项目列表页

```text
┌────────────────────────────────────────────────────────────┐
│ 项目深挖                                                    │
├────────────────────────────────────────────────────────────┤
│ [快递100寄件交易体系]                                       │
│ 关键词：订单 / 支付 / 退款 / 分账 / MQ / Redis               │
│ 风险点：资金一致性、重复消费、状态补偿                       │
│ [查看画像] [开始深挖训练]                                   │
│                                                            │
│ [Java Career Copilot]                                      │
│ 关键词：RAG / Agent / Spring AI / pgvector                  │
│ [查看画像] [开始深挖训练]                                   │
└────────────────────────────────────────────────────────────┘
```

---

## 7.2 ProjectProfile 项目画像页

```text
┌────────────────────────────────────────────────────────────┐
│ 项目画像：快递100寄件交易体系                                │
├────────────────────┬───────────────────────────────────────┤
│ 项目关键词          │ 高频追问                                │
│ 支付                │ 如何保证支付幂等？                       │
│ 退款                │ 重复退款如何避免？                       │
│ 分账                │ 分账失败如何补偿？                       │
│ MQ                  │ MQ重复消费如何处理？                     │
├────────────────────┴───────────────────────────────────────┤
│ 推荐回答框架                                                │
│ 背景 → 问题 → 方案 → 风险 → 结果                             │
└────────────────────────────────────────────────────────────┘
```

---

## 7.3 ProjectTraining 深挖训练页

与 InterviewRoom 类似，但右侧分析区重点展示：

- 项目背景是否讲清楚
- 技术方案是否完整
- 风险点是否覆盖
- 是否有量化结果
- 是否有排查/补偿/兜底方案

---

## 8. 知识库中心

## 8.1 DocumentList 文档管理页

```text
┌────────────────────────────────────────────────────────────┐
│ 知识库中心                                  [上传文档]       │
├────────────────────────────────────────────────────────────┤
│ 分类筛选：[全部] [Java] [JUC] [JVM] [MySQL] [Redis] [MQ]     │
│                                                            │
│ Java基础高频面试.md     Java       32 chunks   已向量化       │
│ Redis核心知识.md        Redis      28 chunks   已向量化       │
│ JVM面试整理.md          JVM        35 chunks   处理中         │
└────────────────────────────────────────────────────────────┘
```

交互：

- 上传文档后显示解析进度
- 点击文档进入 ChunkViewer
- 支持删除、重新向量化

---

## 8.2 ChunkViewer Chunk 查看页

```text
┌────────────────────────────────────────────────────────────┐
│ 文档：Redis核心知识.md                                      │
├───────────────┬────────────────────────────────────────────┤
│ Chunk列表      │ Chunk详情                                  │
│ #1 缓存击穿    │ 标题路径：Redis > 缓存问题 > 缓存击穿         │
│ #2 缓存穿透    │                                            │
│ #3 缓存雪崩    │ 内容：                                     │
│               │ 缓存击穿是指热点key失效后...                 │
│               │                                            │
│               │ Metadata:                                  │
│               │ category=Redis                             │
│               │ difficulty=middle                          │
└───────────────┴────────────────────────────────────────────┘
```

---

## 8.3 RetrievalTest 检索测试页

这是展示 RAG 技术深度的关键页面。

```text
┌────────────────────────────────────────────────────────────┐
│ RAG 检索测试                                                │
├────────────────────────────────────────────────────────────┤
│ 输入问题：                                                  │
│ [ Redis缓存击穿怎么解决？                              ]     │
│                                                            │
│ TopK: [5]   分类：[Redis]    [开始检索]                     │
├────────────────────────────────────────────────────────────┤
│ 召回结果                                                    │
│ #1 score 0.89 Redis核心知识.md / 缓存击穿                    │
│ #2 score 0.82 Redis高频问题.md / 逻辑过期                    │
│ #3 score 0.76 Redis项目场景.md / 热点Key                     │
└────────────────────────────────────────────────────────────┘
```

---

## 8.4 EmbeddingViewer

V1 可做简单展示，不展示完整向量。

展示内容：

- 向量维度
- embedding model
- 生成时间
- 文本摘要
- 相似 chunk

---

## 9. 学习中心

## 9.1 LearningPlan 学习计划页

```text
┌────────────────────────────────────────────────────────────┐
│ 学习计划                                                    │
├────────────────────────────────────────────────────────────┤
│ 当前计划：7天JVM冲刺                                        │
│ 生成依据：最近3次面试 JVM 得分低于65                         │
│                                                            │
│ Day1 JVM内存模型       [未完成]                              │
│ Day2 GC算法            [未完成]                              │
│ Day3 类加载机制         [未完成]                              │
│ Day4 OOM排查           [未完成]                              │
│ Day5 Arthas实战         [未完成]                              │
└────────────────────────────────────────────────────────────┘
```

交互：

- 标记任务完成
- 点击任务进入知识库资料
- 点击“开始训练”进入对应专项面试

---

## 9.2 TodayTasks 今日任务页

展示：

- 今日学习任务
- 今日模拟面试
- 今日复盘任务
- 完成进度

---

## 10. 成长画像

## 10.1 GrowthProfile 页面

```text
┌────────────────────────────────────────────────────────────┐
│ 成长画像                                                    │
├──────────────────────────────┬─────────────────────────────┤
│ 能力雷达图                    │ 近30天趋势                   │
│ Java基础                      │                             │
│ JVM                           │                             │
│ Redis                         │                             │
│ MQ                            │                             │
│ MySQL                         │                             │
│ 项目经验                      │                             │
├──────────────────────────────┴─────────────────────────────┤
│ 技术栈掌握度                                                │
│ Java        ████████░░ 80                                   │
│ JVM         █████░░░░░ 55                                   │
│ Redis       ███████░░░ 70                                   │
└────────────────────────────────────────────────────────────┘
```

---

## 11. 设置中心

设置项：

- 模型配置
- Embedding 模型配置
- API Key 配置
- RAG 参数
- TopK
- Temperature
- Chunk Size
- UI 主题

页面结构：

```text
┌────────────────────────────────────────────────────────────┐
│ 设置                                                        │
├────────────────────────────────────────────────────────────┤
│ LLM Provider                                                │
│ [OpenAI / DeepSeek / 通义千问 / 本地模型]                    │
│                                                            │
│ Embedding Model                                             │
│ [text-embedding-xxx]                                        │
│                                                            │
│ RAG参数                                                     │
│ TopK: [5]                                                   │
│ ChunkSize: [800]                                            │
│ Overlap: [120]                                              │
└────────────────────────────────────────────────────────────┘
```

---

## 12. 通用组件清单

### 12.1 Layout 组件

- AppShell
- TopBar
- Sidebar
- PageHeader
- ContentPanel

### 12.2 数据展示组件

- StatCard
- AbilityRadarChart
- TrendChart
- ScoreBadge
- SkillTag
- WeaknessList

### 12.3 面试组件

- InterviewChat
- QuestionTimeline
- LiveEvaluationPanel
- AnswerInput
- StreamingMessage
- EvaluationCard

### 12.4 知识库组件

- DocumentUploader
- DocumentTable
- ChunkList
- ChunkDetail
- RetrievalResultList
- MetadataPanel

### 12.5 简历组件

- ResumeUploader
- SkillExtractPanel
- ProjectExtractPanel
- ResumeRiskCard
- DeepDiveQuestionList

---

## 13. 前端数据类型建议

```ts
export type InterviewType =
  | 'JAVA_BASIC'
  | 'JUC'
  | 'JVM'
  | 'MYSQL'
  | 'REDIS'
  | 'MQ'
  | 'PROJECT_DEEP_DIVE'
  | 'SYSTEM_DESIGN';

export interface InterviewSession {
  id: string;
  title: string;
  type: InterviewType;
  status: 'CREATED' | 'RUNNING' | 'FINISHED';
  totalScore?: number;
  createdAt: string;
}

export interface InterviewMessage {
  id: string;
  role: 'assistant' | 'user' | 'system';
  content: string;
  createdAt: string;
}

export interface EvaluationResult {
  score: number;
  hitPoints: string[];
  missingPoints: string[];
  wrongPoints: string[];
  suggestion: string;
  followUpNeeded: boolean;
  followUpQuestion?: string;
}

export interface KnowledgeDocument {
  id: string;
  title: string;
  category: string;
  chunkCount: number;
  status: 'PENDING' | 'PROCESSING' | 'READY' | 'FAILED';
  createdAt: string;
}

export interface KnowledgeChunk {
  id: string;
  documentId: string;
  titlePath: string;
  content: string;
  category: string;
  tags: string[];
  score?: number;
}
```

---

## 14. 交互细节

### 14.1 SSE 流式输出

面试页中 AI 消息必须支持流式输出。

UI 表现：

- AI 消息逐字出现
- 右上角显示 “AI 正在思考”
- 流式输出期间禁用提交按钮
- 允许用户点击“停止生成”

---

### 14.2 回答提交

用户输入文字后点击提交。

提交后：

1. 输入框 disabled。
2. 显示“正在评估回答”。
3. 右侧 LiveEvaluationPanel 更新。
4. 如果需要追问，中间区域显示追问。
5. 如果不需要追问，进入下一题。

---

### 14.3 错误状态

所有接口错误统一展示：

```text
请求失败，请稍后重试
[重试]
```

知识库解析失败需要展示失败原因。

---

## 15. 响应式设计

### 桌面端

三栏布局：

```text
Sidebar + Main + RightPanel
```

### 平板端

右侧分析区折叠成 Drawer。

### 移动端

V1 不重点适配移动端，但要保证基础可用：

```text
顶部 Tab 切换：对话 / 问题 / 分析
```

---

## 16. Codex 开发任务建议

建议按以下顺序生成前端：

### Step 1：项目骨架

- Vite + React + TypeScript
- Tailwind
- Router
- AppShell
- Sidebar
- TopBar

### Step 2：首页

- StatCard
- AbilityRadarChart
- RecentInterviewList
- TodayTaskCard

### Step 3：面试中心

- InterviewCreate
- InterviewRoom
- InterviewHistory
- InterviewReport

### Step 4：简历中心

- ResumeUpload
- ResumeAnalysis
- ResumeRisk

### Step 5：知识库中心

- DocumentList
- ChunkViewer
- RetrievalTest

### Step 6：学习中心和成长画像

- LearningPlan
- TodayTasks
- GrowthProfile

### Step 7：Mock API

在后端未完成前，前端使用 mock 数据。

建议创建：

```text
src/mock/interviews.ts
src/mock/resumes.ts
src/mock/knowledge.ts
src/mock/growth.ts
```

---

## 17. 前端验收标准

V1 前端完成后，应满足：

- 所有路由可访问
- AppShell 布局完整
- Dashboard 有完整数据展示
- 可以进入创建面试页
- 面试进行页具备三栏布局
- 面试对话支持 mock 流式展示
- 右侧实时分析区可更新
- 简历上传页具备拖拽区域
- 知识库中心可展示文档和 Chunk
- 检索测试页可展示 TopK 结果
- 面试报告页完整展示评分和薄弱点
- 学习计划页可展示并完成任务
- 整体风格统一，不像传统后台 CRUD

---

## 18. 关键页面优先级

| 页面 | 优先级 | 原因 |
|---|---|---|
| InterviewRoom | P0 | 项目核心演示页面 |
| Dashboard | P0 | 产品第一印象 |
| Knowledge Retrieval Test | P0 | 展示 RAG 能力 |
| ResumeAnalysis | P0 | 展示个性化能力 |
| InterviewReport | P0 | 形成闭环 |
| LearningPlan | P1 | 成长闭环 |
| ProjectProfile | P1 | 差异化能力 |
| Settings | P2 | 可后置 |

---

## 19. 推荐首屏文案

### Dashboard 空状态

```text
欢迎使用 Java Career Copilot

上传你的简历，导入 Java 知识库，开始一次真实的 AI 模拟面试。
系统会根据你的回答动态追问，并在结束后生成复盘报告和学习计划。
```

### 面试开始页

```text
选择一个方向，开始你的技术面试训练。
这不是普通题库，AI 会根据你的回答继续追问，直到发现真正的薄弱点。
```

### 知识库页

```text
知识库是 Copilot 的大脑。
你可以上传自己的 Java 笔记、面试题、项目复盘文档，系统会自动切片、向量化并用于后续面试训练。
```

---

## 20. UI 总结

Java Career Copilot 前端最重要的不是页面数量，而是三个体验：

1. **像真实面试一样连续追问**
2. **像 AI Copilot 一样实时分析**
3. **像成长工具一样持续复盘**

只要 InterviewRoom、Knowledge Retrieval Test、InterviewReport 三个页面做扎实，整个项目就具备很强的演示价值。
