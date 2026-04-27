package com.example.careercopilot.knowledge;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface KnowledgeDocumentRepository extends JpaRepository<KnowledgeDocument, Long> {
    List<KnowledgeDocument> findByUserId(Long userId);

    List<KnowledgeDocument> findByCategory(String category);

    List<KnowledgeDocument> findByUserIdAndCategory(Long userId, String category);
}
