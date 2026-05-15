package com.example.careercopilot;

import com.example.careercopilot.agent.tool.RagSearchTool;
import com.example.careercopilot.knowledge.KnowledgeDocument;
import com.example.careercopilot.knowledge.KnowledgePersistenceService;
import com.example.careercopilot.knowledge.embedding.EmbeddingService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RagSearchToolTest {

    @Test
    void passesCategoryFilterAndReturnsSourceReference() {
        KnowledgePersistenceService persistence = mock(KnowledgePersistenceService.class);
        EmbeddingService embeddingService = mock(EmbeddingService.class);
        when(embeddingService.embed("Redis cache penetration"))
            .thenReturn(List.of(0.1f, 0.2f));
        when(persistence.searchNearestChunks(anyString(), eq("Redis"), isNull(), isNull(), eq(5)))
            .thenReturn(List.of(Map.of(
                "id", 7L,
                "document_id", 3L,
                "title_path", "Redis > Cache penetration",
                "chunk_text", "Use cache-null values or a Bloom filter.",
                "category", "Redis",
                "difficulty", "middle"
            )));

        KnowledgeDocument document = new KnowledgeDocument();
        document.setId(3L);
        document.setTitle("Redis handbook");
        when(persistence.findDocument(3L)).thenReturn(Optional.of(document));

        RagSearchTool tool = new RagSearchTool(persistence, embeddingService);
        List<RagSearchTool.RagChunk> results = tool.search("Redis cache penetration", "Redis", 5);

        verify(persistence).searchNearestChunks(anyString(), eq("Redis"), isNull(), isNull(), eq(5));
        assertEquals(1, results.size());
        assertEquals("Redis handbook", results.getFirst().documentTitle());
        assertEquals("Redis > Cache penetration", results.getFirst().titlePath());
        assertEquals("Redis", results.getFirst().category());
    }
}
