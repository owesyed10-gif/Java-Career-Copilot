# 04. API 接口设计

## 通用约定

统一响应结构：

```json
{
  "code": 0,
  "message": "ok",
  "data": {}
}
```

错误响应：

```json
{
  "code": 40001,
  "message": "请求参数错误",
  "data": null
}
```

V1 不做复杂权限。可以使用默认 demo 用户，后端通过配置或拦截器写死 `userId=1`。

---

## 1. 简历上传与解析

### 上传简历

```http
POST /api/resumes/upload
Content-Type: multipart/form-data
```

请求字段：

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| file | file | 是 | PDF/DOCX/MD/TXT 简历文件 |

响应：

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "resumeId": 1,
    "fileName": "resume.pdf",
    "status": "UPLOADED"
  }
}
```

### 解析简历

```http
POST /api/resumes/{id}/analyze
```

响应：

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "resumeId": 1,
    "status": "PARSED",
    "profile": {
      "experienceYears": 4,
      "targetRole": "Java后端研发工程师",
      "skills": ["Java", "Spring Boot", "Redis", "Kafka", "MySQL"]
    },
    "projects": [
      {
        "id": 11,
        "name": "支付系统",
        "keywords": ["支付", "退款", "分账", "幂等"],
        "riskPoints": ["资金一致性需要讲清楚"],
        "deepDiveQuestions": ["如何防止重复退款？"]
      }
    ]
  }
}
```

### 查询简历

```http
GET /api/resumes/{id}
```

### 获取简历深挖问题

```http
GET /api/resumes/{id}/deep-dive-questions
```

---

## 2. 知识库文档上传

### 上传知识库文档

```http
POST /api/knowledge/documents/upload
Content-Type: multipart/form-data
```

请求字段：

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| file | file | 是 | 知识库文档 |
| category | string | 是 | Java/JUC/JVM/MySQL/Redis/MQ |
| sourceType | string | 否 | UPLOAD/BUILT_IN |

响应：

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "documentId": 10,
    "status": "PROCESSING"
  }
}
```

### 查询知识库文档列表

```http
GET /api/knowledge/documents?category=Redis&status=READY
```

### 查询文档 Chunk

```http
GET /api/knowledge/documents/{id}/chunks
```

### 重新向量化

```http
POST /api/knowledge/documents/{id}/reindex
```

---

## 3. 知识库检索测试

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
  "code": 0,
  "message": "ok",
  "data": {
    "query": "Redis缓存击穿怎么解决？",
    "results": [
      {
        "chunkId": 1,
        "documentId": 10,
        "documentTitle": "Redis核心知识.md",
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
}
```

---

## 4. 创建面试会话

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
  "code": 0,
  "message": "ok",
  "data": {
    "sessionId": 100,
    "status": "RUNNING",
    "streamUrl": "/api/interviews/100/stream"
  }
}
```

### 查询面试会话

```http
GET /api/interviews/{id}
```

---

## 5. 发送回答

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
  "code": 0,
  "message": "ok",
  "data": {
    "accepted": true,
    "streamUrl": "/api/interviews/100/stream"
  }
}
```

---

## 6. 获取实时评估

```http
GET /api/interviews/{id}/latest-evaluation
```

响应：

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "score": 72,
    "hitPoints": ["数组", "链表", "红黑树"],
    "missingPoints": ["扩容机制", "线程安全"],
    "wrongPoints": [],
    "suggestion": "回答覆盖了基本结构，但缺少扩容和并发安全说明。",
    "followUpNeeded": true,
    "followUpQuestion": "HashMap 为什么线程不安全？"
  }
}
```

---

## 7. 结束面试

```http
POST /api/interviews/{id}/finish
```

响应：

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "sessionId": 100,
    "status": "SUMMARY",
    "streamUrl": "/api/interviews/100/report/stream"
  }
}
```

---

## 8. 获取面试报告

```http
GET /api/interviews/{id}/report
```

响应：

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "totalScore": 78,
    "summary": "整体达到中级水平，但 JVM 和并发深度不足。",
    "moduleScores": {
      "Java基础": 80,
      "Redis": 75,
      "JVM": 62
    },
    "weaknessPoints": ["HashMap扩容", "ThreadLocal内存泄漏"],
    "questionReviews": []
  }
}
```

---

## 9. 生成学习计划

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
  "code": 0,
  "message": "ok",
  "data": {
    "planId": 400,
    "title": "7天JVM冲刺计划",
    "days": [
      {
        "day": 1,
        "topic": "JVM内存模型",
        "tasks": ["阅读知识库材料", "完成专项面试 1 次"],
        "status": "TODO"
      }
    ]
  }
}
```

### 查询学习计划

```http
GET /api/learning-plans
```

### 完成学习任务

```http
PATCH /api/learning-plans/{planId}/tasks/{taskId}/complete
```
