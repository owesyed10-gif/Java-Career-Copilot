package com.example.careercopilot.knowledge;

import com.example.careercopilot.knowledge.dto.response.KnowledgeChunkResponse;
import com.example.careercopilot.knowledge.dto.response.KnowledgeDocumentResponse;
import com.example.careercopilot.knowledge.dto.response.RetrievalMetadataVO;
import com.example.careercopilot.knowledge.dto.response.RetrievalResultVO;
import com.example.careercopilot.knowledge.dto.response.RetrievalTestResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

@Component
public class KnowledgeMapper {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeMapper.class);

    private final ObjectMapper objectMapper;

    public KnowledgeMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public KnowledgeDocumentResponse toDocumentResponse(KnowledgeDocument doc) {
        return new KnowledgeDocumentResponse(
            doc.getId(),
            doc.getTitle(),
            doc.getCategory(),
            doc.getChunkCount(),
            doc.getStatus(),
            doc.getCreatedAt() != null ? doc.getCreatedAt().toString() : null,
            doc.getErrorMessage()
        );
    }

    public KnowledgeChunkResponse toChunkResponse(KnowledgeChunk chunk) {
        return new KnowledgeChunkResponse(
            chunk.getId(),
            chunk.getDocumentId(),
            chunk.getChunkIndex(),
            chunk.getTitlePath(),
            preview(chunk.getChunkText()),
            chunk.getCategory(),
            chunk.getTopic(),
            chunk.getDifficulty(),
            readJsonList(chunk.getTags())
        );
    }

    private String preview(String content) {
        if (content == null || content.length() <= 240) {
            return content;
        }
        return content.substring(0, 240) + "...";
    }

    public RetrievalTestResponse toRetrievalTestResponse(String query, List<RetrievalResultVO> results) {
        return toRetrievalTestResponse(query, results, false, null);
    }

    public RetrievalTestResponse toRetrievalTestResponse(String query, List<RetrievalResultVO> results,
                                                         boolean lowConfidence, String message) {
        return new RetrievalTestResponse(query, results, lowConfidence, message);
    }

    public RetrievalResultVO toRetrievalResultVO(long chunkId, long documentId, String documentTitle,
                                                  double score, String titlePath, String contentPreview,
                                                  String difficulty, List<String> tags) {
        return new RetrievalResultVO(chunkId, documentId, documentTitle, score, titlePath, contentPreview,
            new RetrievalMetadataVO(difficulty, tags));
    }

    private List<String> readJsonList(JsonNode node) {
        if (node == null) {
            return Collections.emptyList();
        }
        try {
            if (node.isTextual()) {
                return objectMapper.readValue(node.asText(),
                    objectMapper.getTypeFactory().constructCollectionType(List.class, String.class));
            }
            return objectMapper.convertValue(node,
                objectMapper.getTypeFactory().constructCollectionType(List.class, String.class));
        } catch (JsonProcessingException e) {
            log.debug("Failed to convert JSON node to list", e);
            return Collections.emptyList();
        }
    }
}
