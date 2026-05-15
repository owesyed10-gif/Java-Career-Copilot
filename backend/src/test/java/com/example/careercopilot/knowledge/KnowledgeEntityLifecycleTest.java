package com.example.careercopilot.knowledge;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class KnowledgeEntityLifecycleTest {

    @Test
    void initializesDocumentTimestampsBeforeInsert() {
        KnowledgeDocument document = new KnowledgeDocument();
        document.initializeTimestamps();

        assertThat(document.getCreatedAt()).isNotNull();
        assertThat(document.getUpdatedAt()).isNotNull();
    }

    @Test
    void initializesChunkTimestampBeforeInsert() {
        KnowledgeChunk chunk = new KnowledgeChunk();
        chunk.initializeTimestamp();

        assertThat(chunk.getCreatedAt()).isNotNull();
    }
}
