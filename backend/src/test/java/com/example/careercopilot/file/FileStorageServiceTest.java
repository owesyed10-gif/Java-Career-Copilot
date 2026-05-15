package com.example.careercopilot.file;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class FileStorageServiceTest {

    @Test
    void resolvesRelativeUploadDirectoryToAbsolutePath() throws Exception {
        FileStorageService storage = new FileStorageService();
        ReflectionTestUtils.setField(storage, "uploadDir", "target/test-uploads");
        storage.init();

        String storedName = storage.store(new MockMultipartFile(
            "file", "notes.md", "text/markdown", "content".getBytes()));

        Path storedPath = storage.resolvePath(storedName);
        assertThat(storedPath).isAbsolute();
        assertThat(Files.readString(storedPath)).isEqualTo("content");
        Files.deleteIfExists(storedPath);
    }

    @Test
    void stripsPathSegmentsFromOriginalFilename() {
        FileStorageService storage = new FileStorageService();
        ReflectionTestUtils.setField(storage, "uploadDir", "target/test-uploads");
        storage.init();

        String storedName = storage.store(new MockMultipartFile(
            "file", "../notes.md", "text/markdown", "content".getBytes()));

        assertThat(storedName).doesNotContain("..").doesNotContain("/").doesNotContain("\\");
    }
}
