package com.example.careercopilot.agent.tool;

import com.example.careercopilot.knowledge.KnowledgeDocument;
import com.example.careercopilot.knowledge.KnowledgePersistenceService;
import com.example.careercopilot.knowledge.embedding.EmbeddingService;
import com.example.careercopilot.knowledge.embedding.VectorUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class RagSearchTool {

    private static final Logger log = LoggerFactory.getLogger(RagSearchTool.class);

    private final KnowledgePersistenceService knowledgePersistence;
    private final EmbeddingService embeddingService;

    public RagSearchTool(KnowledgePersistenceService knowledgePersistence, EmbeddingService embeddingService) {
        this.knowledgePersistence = knowledgePersistence;
        this.embeddingService = embeddingService;
    }

    public List<RagChunk> search(String query, String category, int topK) {
        return search(query, category, null, null, topK);
    }

    public List<RagChunk> search(
        String query,
        String category,
        String difficulty,
        Long documentId,
        int topK
    ) {
        try {
            List<Float> vector = embeddingService.embed(query);
            String vecLiteral = VectorUtils.toPgVector(vector);
            List<Map<String, Object>> rows = knowledgePersistence.searchNearestChunks(
                vecLiteral, category, difficulty, documentId, topK
            );

            List<Long> docIds = rows.stream()
                .map(r -> longVal(r, "document_id"))
                .distinct()
                .toList();

            Map<Long, String> docTitles = new java.util.HashMap<>();
            for (Long docId : docIds) {
                knowledgePersistence.findDocument(docId)
                    .ifPresent(d -> docTitles.put(docId, d.getTitle()));
            }

            List<RagChunk> chunks = new ArrayList<>();
            for (Map<String, Object> row : rows) {
                Long docId = longVal(row, "document_id");
                chunks.add(new RagChunk(
                    longVal(row, "id"),
                    docId,
                    docTitles.getOrDefault(docId, "unknown"),
                    strVal(row, "title_path"),
                    strVal(row, "chunk_text"),
                    strVal(row, "category"),
                    strVal(row, "difficulty")
                ));
            }
            return chunks;
        } catch (Exception e) {
            log.debug("Vector search failed, falling back to keyword search", e);
            return fallbackSearch(query, category, difficulty, documentId, topK);
        }
    }

    private List<RagChunk> fallbackSearch(
        String query,
        String category,
        String difficulty,
        Long documentId,
        int topK
    ) {
        List<KnowledgeDocument> docs;
        if (category != null && !category.isEmpty()) {
            docs = knowledgePersistence.findDocumentsByCategory(category);
        } else {
            docs = knowledgePersistence.findDocumentsByUser(1L);
        }

        List<RagChunk> results = new ArrayList<>();
        for (KnowledgeDocument doc : docs) {
            if (documentId != null && !documentId.equals(doc.getId())) {
                continue;
            }
            knowledgePersistence.findChunksByDocument(doc.getId()).stream()
                .filter(c -> difficulty == null || difficulty.isBlank() || difficulty.equals(c.getDifficulty()))
                .filter(c -> containsKeyword(c.getChunkText(), query))
                .limit(topK)
                .forEach(c -> results.add(new RagChunk(
                    c.getId(), doc.getId(), doc.getTitle(),
                    c.getTitlePath(), c.getChunkText(), c.getCategory(), c.getDifficulty()
                )));
        }
        return results.stream().limit(topK).toList();
    }

    private Long longVal(Map<String, Object> row, String key) {
        Object val = row.get(key);
        if (val instanceof Number n) return n.longValue();
        return 0L;
    }

    private String strVal(Map<String, Object> row, String key) {
        Object val = row.get(key);
        return val != null ? val.toString() : "";
    }

    private boolean containsKeyword(String text, String query) {
        String lowerText = text.toLowerCase();
        String lowerQuery = query.toLowerCase();
        String[] keywords = lowerQuery.split("[\\s，,。！？]+");
        for (String kw : keywords) {
            if (kw.length() >= 2 && lowerText.contains(kw)) {
                return true;
            }
        }
        return false;
    }

    public record RagChunk(Long chunkId, Long documentId, String documentTitle,
                           String titlePath, String content, String category, String difficulty) {}
}
