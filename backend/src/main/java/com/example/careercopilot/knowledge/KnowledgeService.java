package com.example.careercopilot.knowledge;

import com.example.careercopilot.auth.AuthService;
import com.example.careercopilot.file.ChunkSplitter;
import com.example.careercopilot.file.DocumentParserFactory;
import com.example.careercopilot.file.FileStorageService;
import com.example.careercopilot.knowledge.dto.request.RetrievalTestRequest;
import com.example.careercopilot.knowledge.dto.response.KnowledgeChunkResponse;
import com.example.careercopilot.knowledge.dto.response.KnowledgeDocumentResponse;
import com.example.careercopilot.knowledge.dto.response.RetrievalResultVO;
import com.example.careercopilot.knowledge.dto.response.RetrievalTestResponse;
import com.example.careercopilot.knowledge.embedding.EmbeddingService;
import com.example.careercopilot.knowledge.embedding.VectorUtils;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

@Service
public class KnowledgeService {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeService.class);

    private final KnowledgePersistenceService persistence;
    private final FileStorageService fileStorage;
    private final DocumentParserFactory parserFactory;
    private final ChunkSplitter chunkSplitter;
    private final EmbeddingService embeddingService;
    private final KnowledgeMapper mapper;
    private final ObjectMapper objectMapper;
    private final AuthService authService;

    public KnowledgeService(KnowledgePersistenceService persistence, FileStorageService fileStorage,
                            DocumentParserFactory parserFactory, ChunkSplitter chunkSplitter,
                            EmbeddingService embeddingService, KnowledgeMapper mapper,
                            ObjectMapper objectMapper, AuthService authService) {
        this.persistence = persistence;
        this.fileStorage = fileStorage;
        this.parserFactory = parserFactory;
        this.chunkSplitter = chunkSplitter;
        this.embeddingService = embeddingService;
        this.mapper = mapper;
        this.objectMapper = objectMapper;
        this.authService = authService;
    }

    public KnowledgeDocumentResponse uploadDocument(MultipartFile file, String category, String sourceType) {
        String storedName = fileStorage.store(file);
        String fileType = extractFileType(file.getOriginalFilename());

        KnowledgeDocument doc = new KnowledgeDocument();
        doc.setUserId(authService.currentUser().userId());
        doc.setTitle(file.getOriginalFilename());
        doc.setCategory(category);
        doc.setSourceType(sourceType);
        doc.setFileUrl(storedName);
        doc.setFileType(fileType);
        doc.setChunkCount(0);
        doc.setStatus("PROCESSING");

        KnowledgeDocument saved = persistence.saveDocument(doc);

        processDocument(saved, storedName, category, "文档处理失败");

        persistence.saveDocument(saved);
        return mapper.toDocumentResponse(saved);
    }

    public List<KnowledgeDocumentResponse> listDocuments(String category, String status) {
        Stream<KnowledgeDocument> stream;
        Long userId = authService.currentUser().userId();
        if (category != null && !category.isEmpty()) {
            stream = persistence.findDocumentsByUserAndCategory(userId, category).stream();
        } else {
            stream = persistence.findDocumentsByUser(userId).stream();
        }
        if (status != null && !status.isEmpty()) {
            stream = stream.filter(d -> status.equals(d.getStatus()));
        }
        return stream.map(mapper::toDocumentResponse).toList();
    }

    public List<KnowledgeChunkResponse> listChunks(long documentId) {
        requireOwnedDocument(documentId);
        return persistence.findChunksByDocument(documentId).stream()
            .map(mapper::toChunkResponse)
            .toList();
    }

    public KnowledgeDocumentResponse reindex(long documentId) {
        KnowledgeDocument doc = requireOwnedDocument(documentId);
        doc.setStatus("PROCESSING");
        persistence.saveDocument(doc);

        persistence.deleteChunksByDocument(documentId);

        processDocument(doc, doc.getFileUrl(), doc.getCategory(), "重建索引失败");
        persistence.saveDocument(doc);
        return mapper.toDocumentResponse(doc);
    }

    private KnowledgeDocument requireOwnedDocument(long documentId) {
        KnowledgeDocument doc = persistence.findDocument(documentId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "文档不存在"));
        Long currentUserId = authService.currentUser().userId();
        if (!currentUserId.equals(doc.getUserId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "文档不存在");
        }
        return doc;
    }

    private void processDocument(KnowledgeDocument doc, String storedName, String category, String errorPrefix) {
        try {
            String rawText = parserFactory.parse(storedName);
            if (rawText == null || rawText.isBlank()) {
                doc.setChunkCount(0);
                doc.setStatus("FAILED");
                doc.setErrorMessage("文档内容为空，无法建立知识库索引。");
                return;
            }
            int chunkCount = chunkSplitter.splitAndEmbed(doc.getId(), doc.getTitle(), rawText, category);
            doc.setChunkCount(chunkCount);
            if (chunkCount > 0) {
                doc.setStatus("READY");
                doc.setErrorMessage(null);
            } else {
                doc.setStatus("FAILED");
                doc.setErrorMessage("文档未产生有效 Chunk，请检查文档内容格式。");
            }
        } catch (Exception e) {
            log.warn("{}: {}", errorPrefix, doc.getTitle(), e);
            doc.setChunkCount(0);
            doc.setStatus("FAILED");
            doc.setErrorMessage(errorPrefix + ": " + e.getMessage());
        }
    }

    public RetrievalTestResponse retrievalTest(RetrievalTestRequest request) {
        List<Float> queryVector = embeddingService.embed(request.query());
        String vectorLiteral = VectorUtils.toPgVector(queryVector);

        List<Map<String, Object>> rows;
        boolean lowConfidence = false;
        String message = null;
        try {
            rows = persistence.searchNearestChunks(
                vectorLiteral, request.category(), null, null, request.topK()
            );
        } catch (Exception e) {
            log.debug("Vector search unavailable, returning low-confidence empty results", e);
            rows = List.of();
            lowConfidence = true;
            message = "向量检索暂不可用，请确认 Embedding 配置、pgvector 扩展和索引状态。";
        }

        List<KnowledgeDocument> documents = persistence.findDocumentsByCategory(request.category());
        Map<Long, String> docTitleMap = new java.util.HashMap<>();
        for (KnowledgeDocument doc : documents) {
            docTitleMap.put(doc.getId(), doc.getTitle());
        }

        List<RetrievalResultVO> results = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Long docId = toLong(row.get("document_id"));
            results.add(mapper.toRetrievalResultVO(
                toLong(row.get("id")),
                docId,
                docTitleMap.getOrDefault(docId, "unknown"),
                1.0 - toDouble(row.get("distance")),
                toString(row.get("title_path")),
                truncatePreview(toString(row.get("chunk_text"))),
                toString(row.get("difficulty")),
                parseTags(row.get("tags"))
            ));
        }

        if (!lowConfidence && results.isEmpty()) {
            lowConfidence = true;
            message = "没有召回到相关知识片段，请先上传对应分类文档或调整检索关键词。";
        }

        return mapper.toRetrievalTestResponse(request.query(), results, lowConfidence, message);
    }

    private Long toLong(Object value) {
        if (value instanceof Number n) return n.longValue();
        return 0L;
    }

    private double toDouble(Object value) {
        if (value instanceof Number n) return n.doubleValue();
        return 0.0;
    }

    private String toString(Object value) {
        return value != null ? value.toString() : "";
    }

    private String truncatePreview(String text) {
        return text.length() > 120 ? text.substring(0, 120) + "..." : text;
    }

    private List<String> parseTags(Object tagsObj) {
        if (tagsObj == null) return Collections.emptyList();
        try {
            if (tagsObj instanceof String s) {
                return objectMapper.readValue(s, new TypeReference<List<String>>() {});
            }
            if (tagsObj instanceof com.fasterxml.jackson.databind.JsonNode
                || tagsObj instanceof java.util.Collection<?>) {
                return objectMapper.convertValue(tagsObj, new TypeReference<List<String>>() {});
            }
            return objectMapper.readValue(tagsObj.toString(), new TypeReference<List<String>>() {});
        } catch (Exception e) {
            log.debug("Failed to parse tags from {}", tagsObj, e);
            return Collections.emptyList();
        }
    }

    private String extractFileType(String fileName) {
        if (fileName == null) return "unknown";
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".pdf")) return "PDF";
        if (lower.endsWith(".docx")) return "DOCX";
        if (lower.endsWith(".md")) return "MD";
        if (lower.endsWith(".txt")) return "TXT";
        return "unknown";
    }
}
