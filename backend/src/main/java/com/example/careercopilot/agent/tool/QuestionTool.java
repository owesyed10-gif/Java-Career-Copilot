package com.example.careercopilot.agent.tool;

import com.example.careercopilot.agent.llm.ChatLlmService;
import com.example.careercopilot.agent.llm.LlmProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;

@Component
public class QuestionTool {

    private static final Logger log = LoggerFactory.getLogger(QuestionTool.class);

    private final Random random = new Random();
    private final ChatLlmService llmService;

    public QuestionTool(@Autowired(required = false) ChatLlmService llmService) {
        this.llmService = llmService;
    }

    public record GeneratedQuestion(String question, List<String> expectedPoints,
                                    List<Long> citationChunkIds) {
        public GeneratedQuestion(String question, List<String> expectedPoints) {
            this(question, expectedPoints, List.of());
        }
    }

    record LlmQuestionResponse(String question, List<String> expectedPoints) {}

    public GeneratedQuestion generateMainQuestion(String interviewType, String difficulty,
                                                    List<RagSearchTool.RagChunk> ragChunks) {
        if (llmService != null) {
            try {
                String rf = buildRagContext(ragChunks);
                String systemPrompt = """
                    你是一位资深Java后端面试官，精通技术面试。请根据面试类型和难度生成一道高质量的面试题。
                    返回JSON格式：{"question": "题目","expectedPoints": ["期望回答要点1","要点2",...]}
                    题目要有深度和区分度，expectedPoints列出回答中应该覆盖的核心要点。""";
                String userPrompt = "面试类型：" + interviewType
                    + "\n难度：" + difficulty
                    + (rf.isEmpty() ? "" : "\n参考知识：\n" + rf);
                LlmQuestionResponse resp = llmService.chatForJson(systemPrompt, userPrompt, LlmQuestionResponse.class);
                return new GeneratedQuestion(
                    resp.question(), resp.expectedPoints(), citationChunkIds(ragChunks)
                );
            } catch (Exception e) {
                log.warn("LLM question generation failed, falling back to template", e);
            }
        }
        if (!ragChunks.isEmpty()) {
            return fromRagChunks(ragChunks, difficulty);
        }
        return fromTemplates(interviewType, difficulty);
    }

    public GeneratedQuestion generateFollowUp(String topic, List<String> missingPoints) {
        if (llmService != null && !missingPoints.isEmpty()) {
            try {
                String systemPrompt = "你是面试官，需要就候选人的回答进行针对性追问。返回JSON：{\"question\":\"追问\",\"expectedPoints\":[\"要点\"]}";
                String userPrompt = "当前话题：" + topic + "\n遗漏要点：" + String.join("、", missingPoints);
                LlmQuestionResponse resp = llmService.chatForJson(systemPrompt, userPrompt, LlmQuestionResponse.class);
                return new GeneratedQuestion(resp.question(), resp.expectedPoints());
            } catch (Exception e) {
                log.warn("LLM follow-up generation failed", e);
            }
        }
        if (!missingPoints.isEmpty()) {
            String point = missingPoints.get(random.nextInt(missingPoints.size()));
            return new GeneratedQuestion("请详细说明" + point + "的具体原理和实现方式。", missingPoints);
        }
        return new GeneratedQuestion("对于刚才提到的" + topic + "，有没有其他相关的补充？", List.of(topic));
    }

    public GeneratedQuestion generateMainQuestionStreaming(
        String interviewType,
        String difficulty,
        List<RagSearchTool.RagChunk> ragChunks,
        Consumer<String> onDelta
    ) {
        return generateMainQuestionStreaming(interviewType, difficulty, ragChunks, List.of(), onDelta);
    }

    public GeneratedQuestion generateMainQuestionStreaming(
        String interviewType,
        String difficulty,
        List<RagSearchTool.RagChunk> ragChunks,
        List<String> avoidedTopics,
        Consumer<String> onDelta
    ) {
        if (llmService != null) {
            boolean[] emitted = {false};
            try {
                String context = buildRagContext(ragChunks);
                String systemPrompt = """
                    你是一名资深 Java 技术面试官。请生成一道有区分度的面试题。
                    只输出题目正文，不要输出答案、编号、Markdown 或 JSON。
                    """;
                String userPrompt = "面试类型：" + interviewType
                    + "\n难度：" + difficulty
                    + (avoidedTopics == null || avoidedTopics.isEmpty()
                        ? "" : "\n已问过的话题，避免重复：" + String.join("、", avoidedTopics))
                    + (context.isEmpty() ? "" : "\n参考知识：\n" + context);
                String question = llmService.chatStream(systemPrompt, userPrompt, delta -> {
                    emitted[0] = true;
                    onDelta.accept(delta);
                });
                return new GeneratedQuestion(
                    question.trim(), expectedPoints(ragChunks), citationChunkIds(ragChunks));
            } catch (Exception exception) {
                if (emitted[0]) {
                    throw exception;
                }
                log.warn("Streaming question generation failed, using template", exception);
            }
        }
        GeneratedQuestion fallback = ragChunks.isEmpty()
            ? fromTemplates(interviewType, difficulty, avoidedTopics)
            : fromRagChunks(ragChunks, difficulty, avoidedTopics);
        onDelta.accept(fallback.question());
        return fallback;
    }

    public GeneratedQuestion generateFollowUpStreaming(
        String topic,
        List<String> missingPoints,
        Consumer<String> onDelta
    ) {
        if (llmService != null && !missingPoints.isEmpty()) {
            boolean[] emitted = {false};
            try {
                String question = llmService.chatStream(
                    "你是一名 Java 技术面试官。只输出一句针对性追问，不要输出答案、Markdown 或 JSON。",
                    "当前题目：" + topic + "\n候选人遗漏点：" + String.join("、", missingPoints),
                    delta -> {
                        emitted[0] = true;
                        onDelta.accept(delta);
                    }
                );
                return new GeneratedQuestion(question.trim(), missingPoints);
            } catch (Exception exception) {
                if (emitted[0]) {
                    throw exception;
                }
                log.warn("Streaming follow-up generation failed, using template", exception);
            }
        }
        GeneratedQuestion fallback = generateFollowUp(topic, missingPoints);
        onDelta.accept(fallback.question());
        return fallback;
    }

    private List<String> expectedPoints(List<RagSearchTool.RagChunk> ragChunks) {
        if (ragChunks.isEmpty()) {
            return List.of("核心概念", "底层原理", "应用场景");
        }
        return extractKeywords(ragChunks.get(0).content());
    }

    private String buildRagContext(List<RagSearchTool.RagChunk> chunks) {
        if (chunks.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(5, chunks.size()); i++) {
            RagSearchTool.RagChunk c = chunks.get(i);
            sb.append("- [").append(c.titlePath()).append("] ").append(c.content()).append("\n");
        }
        return sb.toString();
    }

    private GeneratedQuestion fromRagChunks(List<RagSearchTool.RagChunk> chunks, String difficulty) {
        return fromRagChunks(chunks, difficulty, List.of());
    }

    private GeneratedQuestion fromRagChunks(List<RagSearchTool.RagChunk> chunks, String difficulty,
                                            List<String> avoidedTopics) {
        List<RagSearchTool.RagChunk> candidates = chunks.stream()
            .filter(chunk -> !matchesAvoidedTopic(chunk.titlePath(), avoidedTopics))
            .toList();
        if (candidates.isEmpty()) {
            candidates = chunks;
        }
        RagSearchTool.RagChunk chunk = candidates.get(random.nextInt(candidates.size()));
        String topic = extractTopic(chunk.titlePath());
        List<String> expectedPoints = extractKeywords(chunk.content());
        String question = switch (difficulty.toUpperCase()) {
            case "EASY" -> "请简单介绍一下" + topic + "的基本概念。";
            case "HARD" -> "请深入分析" + topic + "的底层原理，并结合实际项目场景说明可能遇到的问题和解决方案。";
            default -> "请详细说明" + topic + "的核心原理和应用场景。";
        };
        return new GeneratedQuestion(question, expectedPoints, List.of(chunk.chunkId()));
    }

    private GeneratedQuestion fromTemplates(String interviewType, String difficulty) {
        return fromTemplates(interviewType, difficulty, List.of());
    }

    private GeneratedQuestion fromTemplates(String interviewType, String difficulty, List<String> avoidedTopics) {
        List<String[]> templates = getTemplates(interviewType);
        List<String[]> candidates = templates.stream()
            .filter(template -> !matchesAvoidedTopic(template[0], avoidedTopics))
            .toList();
        if (candidates.isEmpty()) {
            candidates = templates;
        }
        String[] picked = candidates.get(random.nextInt(candidates.size()));
        List<String> expectedPoints = List.of(picked[1].split("；"));
        return new GeneratedQuestion(picked[0], expectedPoints);
    }

    private boolean matchesAvoidedTopic(String value, List<String> avoidedTopics) {
        if (value == null || avoidedTopics == null || avoidedTopics.isEmpty()) {
            return false;
        }
        return avoidedTopics.stream()
            .filter(topic -> topic != null && !topic.isBlank())
            .anyMatch(topic -> value.contains(topic) || topic.contains(value));
    }

    private List<String[]> getTemplates(String type) {
        return switch (type) {
            case "REDIS" -> List.of(
                new String[]{"Redis 有哪些常见的数据结构？各自适用于什么场景？",
                    "String；Hash；List；Set；Sorted Set；Stream"},
                new String[]{"Redis 的过期策略和内存淘汰机制是什么？",
                    "惰性删除；定期删除；LRU；LFU；volatile-lru"},
                new String[]{"如何解决 Redis 缓存穿透、缓存击穿和缓存雪崩？",
                    "布隆过滤器；互斥锁；逻辑过期；限流；多级缓存"},
                new String[]{"Redis 实现分布式锁需要注意哪些问题？",
                    "SETNX；锁超时；守护线程续期；RedLock；可重入性"}
            );
            case "JVM" -> List.of(
                new String[]{"请详细说明 JVM 内存模型的结构和各区域的作用。",
                    "堆；栈；方法区；程序计数器；本地方法栈"},
                new String[]{"请解释垃圾回收算法并对比 CMS 和 G1 回收器。",
                    "标记清除；标记整理；复制算法；CMS；G1"},
                new String[]{"什么是类加载机制？双亲委派模型有什么作用？",
                    "Bootstrap ClassLoader；Extension；Application；自定义类加载器"}
            );
            case "JAVA_BASIC" -> List.of(
                new String[]{"请详细说明 HashMap 的底层数据结构和工作原理。",
                    "数组；链表；红黑树；hash算法；扩容机制"},
                new String[]{"ConcurrentHashMap 是如何实现线程安全的？",
                    "分段锁；CAS；synchronized；红黑树"},
                new String[]{"Java 中的异常体系是怎样的？checked 和 unchecked 有什么区别？",
                    "Throwable；Error；Exception；RuntimeException"}
            );
            default -> List.of(
                new String[]{"请介绍你在这个技术领域最熟悉的几个核心概念。",
                    "核心概念掌握；经验积累"},
                new String[]{"请分享你在实际项目中遇到的这个领域的技术挑战和解决方案。",
                    "问题分析；方案设计；技术选型"}
            );
        };
    }

    private String extractTopic(String titlePath) {
        if (titlePath == null) return "该主题";
        String[] parts = titlePath.split(" > ");
        return parts.length > 0 ? parts[parts.length - 1] : titlePath;
    }

    private List<Long> citationChunkIds(List<RagSearchTool.RagChunk> chunks) {
        return chunks.stream()
            .limit(5)
            .map(RagSearchTool.RagChunk::chunkId)
            .toList();
    }

    private List<String> extractKeywords(String content) {
        if (content == null || content.isBlank()) return Collections.emptyList();
        List<String> keywords = new ArrayList<>();
        String[] sentences = content.split("[。；\\n]");
        for (String sentence : sentences) {
            if (sentence.contains("包括") || sentence.contains("例如") || sentence.contains("常见")) {
                for (String word : new String[]{"Hash", "List", "Set", "Map", "队列", "锁", "缓存",
                    "索引", "事务", "线程", "JVM", "GC", "内存", "算法", "结构", "模式", "框架"}) {
                    if (sentence.contains(word) && !keywords.contains(word)) {
                        keywords.add(word);
                    }
                }
            }
        }
        return keywords.isEmpty() ? List.of("核心概念", "实现原理", "应用场景") : keywords.stream().limit(5).toList();
    }
}
