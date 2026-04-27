package com.example.careercopilot.knowledge;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface KnowledgeChunkRepository extends JpaRepository<KnowledgeChunk, Long> {
    List<KnowledgeChunk> findByDocumentId(Long documentId);

    List<KnowledgeChunk> findByCategory(String category);

    void deleteByDocumentId(Long documentId);
}
