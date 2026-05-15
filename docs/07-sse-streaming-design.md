# 07. SSE 流式输出设计

## 设计目标

SSE 用于提升 AI 面试体验，让系统表现得像真实 Copilot：

- 面试问题逐字输出。
- 回答分析实时更新。
- 报告生成分段输出。
- 前端能感知 AI 正在思考、正在评估、已完成。

V1 使用 Spring MVC `SseEmitter`，不引入 WebSocket。

## 1. 通用事件格式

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

## 2. 事件类型

| event | 说明 |
|---|---|
| agent.state | Agent 状态变化 |
| retrieval.start | 开始检索知识库 |
| citation | 返回引用来源 |
| message.delta | AI 消息增量 |
| message.done | AI 消息完成 |
| evaluation.start | 开始评估回答 |
| evaluation.update | 更新评估结果 |
| report.section | 报告分段生成 |
| error | 流式过程异常 |
| done | 本轮流式结束 |

## 3. 面试问题流式输出

接口：

```http
GET /api/interviews/{id}/stream
```

创建面试后，前端连接该 SSE 接口，后端驱动 InterviewAgent 生成第一题。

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

示例：

```text
event: agent.state
data: {"state":"QUESTIONING"}

event: retrieval.start
data: {"query":"HashMap底层结构","topK":5}

event: citation
data: {"chunkId":12,"titlePath":"Java > 集合 > HashMap","score":0.91}

event: message.delta
data: {"content":"请介绍一下"}

event: message.delta
data: {"content":" HashMap 的底层结构。"}

event: message.done
data: {"messageId":2001}

event: done
data: {"status":"WAITING_USER"}
```

前端表现：

- AI 问题逐字出现。
- 输入框禁用。
- 右上角显示“AI 正在思考”。
- 输出结束后进入 `waiting_user`。

## 4. 回答分析流式输出

用户提交回答：

```http
POST /api/interviews/{id}/answer
```

后端接受回答后，前端继续监听：

```http
GET /api/interviews/{id}/stream
```

事件顺序：

```text
answer.accepted
evaluation.start
evaluation.update
followup.delta 或 next_question.delta
done
```

示例：

```text
event: evaluation.start
data: {"message":"正在评估回答"}

event: evaluation.update
data: {
  "score":72,
  "hitPoints":["数组","链表","红黑树"],
  "missingPoints":["扩容机制","线程安全"],
  "followUpNeeded":true
}

event: message.delta
data: {"content":"那 HashMap 为什么线程不安全？"}

event: done
data: {"status":"WAITING_USER"}
```

前端表现：

- 右侧 LiveEvaluationPanel 显示“正在分析回答”。
- 收到 `evaluation.update` 后更新分数、命中点、遗漏点。
- 如果需要追问，中间对话区流式显示追问。
- 如果不需要追问，流式显示下一题。

## 5. 报告生成流式输出

结束面试：

```http
POST /api/interviews/{id}/finish
```

报告流：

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

示例：

```text
event: report.section
data: {"section":"summary","content":"本次面试总分 78..."}

event: report.section
data: {"section":"weakness","items":["HashMap扩容","ThreadLocal内存泄漏"]}

event: report.done
data: {"reportId":300}
```

前端表现：

- 报告分区逐步出现。
- 生成结束后展示“生成学习计划”按钮。

## 6. 取消流式输出

接口：

```http
POST /api/interviews/{id}/stream/cancel
```

V1 实现：

- 单机模式可使用内存 Map 保存 cancel flag。
- 如果后续多实例部署，再改为 Redis。

示例：

```json
{
  "sessionId": 100,
  "cancelled": true
}
```

## 7. 后端实现建议

核心类：

```text
SseController
SseEmitterRegistry
InterviewStreamService
ReportStreamService
```

职责：

- `SseController` 暴露 SSE endpoint。
- `SseEmitterRegistry` 管理 emitter 生命周期。
- `InterviewStreamService` 调用 InterviewAgent 并发送事件。
- `ReportStreamService` 调用 ReportTool 并发送报告事件。

注意点：

- SseEmitter 设置超时时间。
- finally 中 complete emitter。
- 异常时发送 error event。
- 业务结果必须落库，不能只存在 SSE 流里。

## 8. 前端实现建议

状态：

```ts
type StreamStatus =
  | 'idle'
  | 'connecting'
  | 'streaming'
  | 'evaluating'
  | 'waiting_user'
  | 'finished'
  | 'error';
```

处理逻辑：

- `message.delta` 追加到当前 AI 消息。
- `evaluation.update` 更新 LiveEvaluationPanel。
- `citation` 更新引用来源列表。
- `done` 切换 UI 状态。
- `error` 展示重试按钮。

## 9. MVP 验收标准

- 创建面试后，第一题可以流式输出。
- 提交回答后，右侧评估可以实时更新。
- 需要追问时，追问可以流式输出。
- 结束面试后，报告可以分段生成。
- 流式异常时前端能展示错误状态。
