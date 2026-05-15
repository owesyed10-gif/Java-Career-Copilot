package com.example.careercopilot.knowledge;

import com.example.careercopilot.auth.AuthService;
import com.example.careercopilot.auth.AuthenticatedUser;
import com.example.careercopilot.file.ChunkSplitter;
import com.example.careercopilot.file.DocumentParserFactory;
import com.example.careercopilot.file.FileStorageService;
import com.example.careercopilot.knowledge.dto.response.KnowledgeDocumentResponse;
import com.example.careercopilot.knowledge.dto.request.RetrievalTestRequest;
import com.example.careercopilot.knowledge.dto.response.RetrievalTestResponse;
import com.example.careercopilot.knowledge.embedding.EmbeddingService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class KnowledgeServiceTest {

    @Test
    void retrievalTestMarksLowConfidenceWhenVectorSearchFails() {
        KnowledgePersistenceService persistence = mock(KnowledgePersistenceService.class);
        EmbeddingService embedding = mock(EmbeddingService.class);
        when(embedding.embed("Redis 缓存击穿")).thenReturn(List.of(0.1f, 0.2f));
        when(persistence.searchNearestChunks(any(), any(), any(), any(), anyInt()))
            .thenThrow(new IllegalStateException("pgvector unavailable"));
        when(persistence.findDocumentsByCategory("Redis")).thenReturn(List.of());

        KnowledgeService service = new KnowledgeService(
            persistence,
            mock(FileStorageService.class),
            mock(DocumentParserFactory.class),
            mock(ChunkSplitter.class),
            embedding,
            new KnowledgeMapper(new ObjectMapper()),
            new ObjectMapper(),
            mock(AuthService.class)
        );

        RetrievalTestResponse response = service.retrievalTest(
            new RetrievalTestRequest("Redis 缓存击穿", "Redis", 5)
        );

        assertTrue(response.lowConfidence());
        assertTrue(response.message().contains("向量检索暂不可用"));
    }

    @Test
    void uploadMarksDocumentFailedWhenParserReturnsBlankText() {
        KnowledgePersistenceService persistence = mock(KnowledgePersistenceService.class);
        FileStorageService storage = mock(FileStorageService.class);
        DocumentParserFactory parserFactory = mock(DocumentParserFactory.class);
        AuthService authService = mock(AuthService.class);
        when(authService.currentUser()).thenReturn(new AuthenticatedUser(1L, "user", "User"));
        when(storage.store(any())).thenReturn("stored-empty.md");
        when(persistence.saveDocument(any())).thenAnswer(invocation -> {
            KnowledgeDocument doc = invocation.getArgument(0);
            if (doc.getId() == null) {
                doc.setId(7L);
            }
            return doc;
        });
        when(parserFactory.parse("stored-empty.md")).thenReturn("   ");

        KnowledgeService service = new KnowledgeService(
            persistence,
            storage,
            parserFactory,
            mock(ChunkSplitter.class),
            mock(EmbeddingService.class),
            new KnowledgeMapper(new ObjectMapper()),
            new ObjectMapper(),
            authService
        );

        KnowledgeDocumentResponse response = service.uploadDocument(
            new org.springframework.mock.web.MockMultipartFile(
                "file", "empty.md", "text/markdown", new byte[0]
            ),
            "Redis",
            "UPLOAD"
        );

        assertTrue("FAILED".equals(response.status()));
    }

    @Test
    void uploadMarksDocumentFailedWhenNoChunksAreCreated() {
        KnowledgePersistenceService persistence = mock(KnowledgePersistenceService.class);
        FileStorageService storage = mock(FileStorageService.class);
        DocumentParserFactory parserFactory = mock(DocumentParserFactory.class);
        ChunkSplitter splitter = mock(ChunkSplitter.class);
        AuthService authService = mock(AuthService.class);

        when(authService.currentUser()).thenReturn(new AuthenticatedUser(1L, "user", "User"));
        when(storage.store(any())).thenReturn("stored-note.md");
        when(persistence.saveDocument(any())).thenAnswer(invocation -> {
            KnowledgeDocument doc = invocation.getArgument(0);
            if (doc.getId() == null) {
                doc.setId(8L);
            }
            return doc;
        });
        when(parserFactory.parse("stored-note.md")).thenReturn("只有标题");
        when(splitter.splitAndEmbed(8L, "note.md", "只有标题", "Redis")).thenReturn(0);

        KnowledgeService service = new KnowledgeService(
            persistence,
            storage,
            parserFactory,
            splitter,
            mock(EmbeddingService.class),
            new KnowledgeMapper(new ObjectMapper()),
            new ObjectMapper(),
            authService
        );

        KnowledgeDocumentResponse response = service.uploadDocument(
            new org.springframework.mock.web.MockMultipartFile(
                "file", "note.md", "text/markdown", "只有标题".getBytes()
            ),
            "Redis",
            "UPLOAD"
        );

        assertTrue("FAILED".equals(response.status()));
        assertTrue(response.errorMessage().contains("未产生有效 Chunk"));
    }
    @Test
    void listChunksRejectsDocumentOwnedByAnotherUser() {
        KnowledgePersistenceService persistence = mock(KnowledgePersistenceService.class);
        AuthService authService = mock(AuthService.class);
        KnowledgeDocument doc = new KnowledgeDocument();
        doc.setId(31L);
        doc.setUserId(2L);
        when(persistence.findDocument(31L)).thenReturn(Optional.of(doc));
        when(authService.currentUser()).thenReturn(new AuthenticatedUser(1L, "user", "User"));

        KnowledgeService service = new KnowledgeService(
            persistence,
            mock(FileStorageService.class),
            mock(DocumentParserFactory.class),
            mock(ChunkSplitter.class),
            mock(EmbeddingService.class),
            new KnowledgeMapper(new ObjectMapper()),
            new ObjectMapper(),
            authService
        );

        assertThrows(ResponseStatusException.class, () -> service.listChunks(31L));
        verify(persistence, never()).findChunksByDocument(31L);
    }

    @Test
    void reindexRejectsDocumentOwnedByAnotherUser() {
        KnowledgePersistenceService persistence = mock(KnowledgePersistenceService.class);
        AuthService authService = mock(AuthService.class);
        KnowledgeDocument doc = new KnowledgeDocument();
        doc.setId(32L);
        doc.setUserId(2L);
        when(persistence.findDocument(32L)).thenReturn(Optional.of(doc));
        when(authService.currentUser()).thenReturn(new AuthenticatedUser(1L, "user", "User"));

        KnowledgeService service = new KnowledgeService(
            persistence,
            mock(FileStorageService.class),
            mock(DocumentParserFactory.class),
            mock(ChunkSplitter.class),
            mock(EmbeddingService.class),
            new KnowledgeMapper(new ObjectMapper()),
            new ObjectMapper(),
            authService
        );

        assertThrows(ResponseStatusException.class, () -> service.reindex(32L));
        verify(persistence, never()).deleteChunksByDocument(32L);
    }
}
