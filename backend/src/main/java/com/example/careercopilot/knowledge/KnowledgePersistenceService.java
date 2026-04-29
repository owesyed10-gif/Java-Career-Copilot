package com.example.careercopilot.knowledge;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class KnowledgePersistenceService {

    private final KnowledgeDocumentRepository documentRepository;
    private final KnowledgeChunkRepository chunkRepository;
    private final KnowledgeVectorRepository vectorRepository;

    public KnowledgePersistenceService(
        KnowledgeDocumentRepository documentRepository,
        KnowledgeChunkRepository chunkRepository,
        KnowledgeVectorRepository vectorRepository
    ) {
        this.documentRepository = documentRepository;
        this.chunkRepository = chunkRepository;
        this.vectorRepository = vectorRepository;
    }

    @Transactional(readOnly = true)
    public Optional<KnowledgeDocument> findDocument(Long id) {
        return documentRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public List<KnowledgeDocument> findDocumentsByUser(Long userId) {
        return documentRepository.findByUserId(userId);
    }

    @Transactional(readOnly = true)
    public List<KnowledgeDocument> findDocumentsByCategory(String category) {
        return documentRepository.findByCategory(category);
    }

    @Transactional(readOnly = true)
    public List<KnowledgeDocument> findDocumentsByUserAndCategory(Long userId, String category) {
        return documentRepository.findByUserIdAndCategory(userId, category);
    }

    @Transactional(readOnly = true)
    public List<KnowledgeChunk> findChunksByDocument(Long documentId) {
        return chunkRepository.findByDocumentId(documentId);
    }

    @Transactional
    public KnowledgeDocument saveDocument(KnowledgeDocument document) {
        return documentRepository.save(document);
    }

    @Transactional
    public KnowledgeChunk saveChunk(KnowledgeChunk chunk) {
        return chunkRepository.save(chunk);
    }

    @Transactional
    public void deleteChunksByDocument(Long documentId) {
        chunkRepository.deleteByDocumentId(documentId);
    }

    @Transactional
    public int updateChunkEmbedding(Long chunkId, String embeddingLiteral) {
        return vectorRepository.updateEmbedding(chunkId, embeddingLiteral);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> searchNearestChunks(
        String embeddingLiteral,
        String category,
        String difficulty,
        Long documentId,
        int limit
    ) {
        return vectorRepository.searchNearest(
            embeddingLiteral,
            normalizeFilter(category),
            normalizeFilter(difficulty),
            documentId,
            limit
        );
    }

    private String normalizeFilter(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
