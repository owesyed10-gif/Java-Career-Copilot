package com.example.careercopilot.file;

import com.example.careercopilot.knowledge.KnowledgePersistenceService;
import com.example.careercopilot.knowledge.embedding.EmbeddingService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ChunkSplitterTest {

    @Test
    void propagatesEmbeddingFailureWithoutPersistingUnusableChunk() {
        KnowledgePersistenceService persistence = mock(KnowledgePersistenceService.class);
        EmbeddingService embeddingService = mock(EmbeddingService.class);
        when(embeddingService.embed(anyString())).thenThrow(new RuntimeException("embedding unavailable"));
        ChunkSplitter splitter = new ChunkSplitter(persistence, embeddingService, new ObjectMapper());

        assertThatThrownBy(() -> splitter.splitAndEmbed(1L, "notes.md", "Redis cache notes", "Redis"))
            .hasMessageContaining("embedding unavailable");

        verify(persistence, never()).saveChunk(org.mockito.ArgumentMatchers.any());
    }
}
