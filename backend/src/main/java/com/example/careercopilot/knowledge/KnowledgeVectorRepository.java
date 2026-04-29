package com.example.careercopilot.knowledge;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class KnowledgeVectorRepository {

    private final JdbcTemplate jdbcTemplate;

    public KnowledgeVectorRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public int updateEmbedding(Long chunkId, String embeddingLiteral) {
        return jdbcTemplate.update(
            "update t_career_knowledge_chunk set embedding = ?::vector where id = ?",
            embeddingLiteral,
            chunkId
        );
    }

    public List<Map<String, Object>> searchNearest(
        String embeddingLiteral,
        String category,
        String difficulty,
        Long documentId,
        int limit
    ) {
        return jdbcTemplate.queryForList(
            """
                select
                  id,
                  document_id,
                  chunk_index,
                  title_path,
                  chunk_text,
                  category,
                  topic,
                  difficulty,
                  tags,
                  metadata,
                  token_count,
                  embedding <=> ?::vector as distance
                from t_career_knowledge_chunk
                where embedding is not null
                  and (cast(? as varchar) is null or category = ?)
                  and (cast(? as varchar) is null or difficulty = ?)
                  and (cast(? as bigint) is null or document_id = ?)
                order by embedding <=> ?::vector
                limit ?
                """,
            embeddingLiteral,
            category,
            category,
            difficulty,
            difficulty,
            documentId,
            documentId,
            embeddingLiteral,
            limit
        );
    }
}
