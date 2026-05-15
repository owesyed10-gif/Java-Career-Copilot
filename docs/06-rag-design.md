# 06. RAG 设计

## RAG 目标

Java Career Copilot 的 RAG 用于增强以下能力：

- 根据知识库生成面试题。
- 根据知识库评估用户回答。
- 为报告和学习计划提供引用来源。
- 降低模型幻觉。

V1 只做：

```text
文档解析 -> Chunk 切片 -> Embedding -> pgvector 存储 -> TopK 召回 -> metadata 过滤 -> 引用来源返回
```

不做复杂知识图谱，不做 rerank，不做混合检索，避免 MVP 过重。

## 1. 文档解析

支持文件：

| 文件类型 | 解析方案 |
|---|---|
| PDF | PDFBox |
| DOCX | Apache POI 或 Apache Tika |
| Markdown | 直接读取并按标题解析 |
| TXT | 直接读取 UTF-8 |

解析结果统一结构：

```json
{
  "documentId": 10,
  "title": "Redis核心知识.md",
  "text": "...",
  "metadata": {
    "fileType": "md",
    "category": "Redis",
    "sourceType": "UPLOAD"
  }
}
```

文本清洗：

- 去除多余空行。
- 去除页眉页脚。
- 合并断行。
- 保留 Markdown 标题。
- 保留代码块和关键列表。

## 2. Chunk 切片策略

V1 推荐：

```text
优先按 Markdown 标题切分
chunkSize: 500~800 中文字
overlap: 100~150 中文字
保留 titlePath
metadata 记录 category/topic/difficulty/tags/source/pageNo
```

示例：

```json
{
  "chunkIndex": 1,
  "titlePath": "Redis > 缓存问题 > 缓存击穿",
  "chunkText": "缓存击穿是指热点 key 在失效瞬间...",
  "metadata": {
    "category": "Redis",
    "topic": "缓存击穿",
    "difficulty": "middle",
    "source": "用户上传文档",
    "tags": ["缓存", "互斥锁", "逻辑过期"],
    "questionType": "scenario"
  }
}
```

切片规则：

- 如果文档有标题，按标题层级切分。
- 如果单个标题段落过长，再按长度切分。
- 如果文档没有标题，按段落合并到 chunkSize。
- overlap 只在连续 chunk 之间保留。

## 3. Embedding 生成

流程：

```text
DocumentUpload
  -> parse text
  -> clean text
  -> split chunks
  -> embeddingModel.embed(chunkText)
  -> insert knowledge_chunk
```

异常处理：

- 单个 chunk embedding 失败，记录失败原因。
- 文档整体失败，`knowledge_document.status = FAILED`。
- 部分成功，V1 可先标记为 `READY`，并在 error_message 中记录失败 chunk 数。

## 4. pgvector 存储

启用扩展：

```sql
create extension if not exists vector;
```

核心字段：

```sql
embedding vector(1536)
```

索引：

```sql
create index idx_knowledge_chunk_embedding on knowledge_chunk
using ivfflat (embedding vector_cosine_ops) with (lists = 100);
```

如果使用不同 embedding 模型，需要同步调整向量维度。

## 5. TopK 召回

基础向量查询：

```sql
select id,
       document_id,
       title_path,
       chunk_text,
       metadata,
       1 - (embedding <=> :queryEmbedding) as score
from knowledge_chunk
where (:category is null or category = :category)
order by embedding <=> :queryEmbedding
limit :topK;
```

推荐 TopK：

| 场景 | topK |
|---|---:|
| 检索测试 | 用户可配置，默认 5 |
| 生成问题 | 5 |
| 评估回答 | 6~8 |
| 生成报告 | 按薄弱点分别检索 3 条 |
| 学习计划 | 每个学习主题检索 3 条 |

## 6. Metadata 过滤

支持过滤项：

```text
category
topic
difficulty
tags
source_type
document_id
```

V1 必做：

- category 过滤。
- difficulty 过滤。
- document_id 过滤。

示例请求：

```json
{
  "query": "Redis缓存击穿怎么解决？",
  "filters": {
    "category": "Redis",
    "difficulty": "middle"
  },
  "topK": 5
}
```

## 7. 引用来源返回

所有 RAG 检索结果都返回 citation：

```json
{
  "citations": [
    {
      "chunkId": 12,
      "documentId": 10,
      "documentTitle": "Redis核心知识.md",
      "titlePath": "Redis > 缓存问题 > 缓存击穿",
      "score": 0.89
    }
  ]
}
```

用于：

- InterviewRoom 展示知识来源。
- EvaluationTool 说明评估依据。
- ReportTool 生成推荐复习资料。
- LearningPlanTool 关联学习材料。

## 8. RAG 服务接口

建议后端内部接口：

```java
public interface RagService {
    List<RagChunkResult> search(RagSearchRequest request);
    void indexDocument(Long documentId);
}
```

请求对象：

```json
{
  "query": "HashMap扩容机制",
  "category": "Java",
  "difficulty": "MIDDLE",
  "topK": 5
}
```

返回对象：

```json
{
  "results": [
    {
      "chunkId": 1,
      "score": 0.91,
      "titlePath": "Java > 集合 > HashMap",
      "content": "...",
      "metadata": {}
    }
  ]
}
```

## 9. 防幻觉策略

V1 必做：

- QuestionTool 生成题目时必须带 expectedPoints。
- EvaluationTool 输出必须包含 evidenceChunks。
- ReportTool 中区分“知识库依据”和“模型建议”。
- 无召回结果时标记 `lowConfidence=true`。
- 前端展示引用来源，证明答案不是纯模型生成。

示例：

```json
{
  "answer": "...",
  "evidenceChunks": [12, 18],
  "lowConfidence": false
}
```

## 10. V2 可扩展方向

V1 完成后再考虑：

- 关键词检索。
- 向量 + BM25 混合检索。
- Rerank。
- Query Rewrite。
- Prompt 版本管理。
- 知识库质量评分。
