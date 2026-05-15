package com.example.careercopilot;

import com.example.careercopilot.file.DocumentParserFactory;
import com.example.careercopilot.file.FileStorageService;
import com.example.careercopilot.file.TextDocumentParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DocumentParserTest {

    private DocumentParserFactory parserFactory;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        FileStorageService fileStorage = mock(FileStorageService.class);
        when(fileStorage.resolvePath(anyString()))
            .thenAnswer(invocation -> tempDir.resolve(invocation.getArgument(0, String.class)));
        parserFactory = new DocumentParserFactory(List.of(new TextDocumentParser()), fileStorage);
    }

    @Test
    void parsesMarkdownFile() throws IOException {
        String name = UUID.randomUUID() + "_test.md";
        Path source = tempDir.resolve(name);
        Files.writeString(source, "# Hello\n\nThis is a test markdown file.\n\n```java\nSystem.out.println(\"hello\");\n```");
        String text = parserFactory.parse(name);
        assertNotNull(text);
        assertTrue(text.contains("Hello"));
        assertTrue(text.contains("test markdown"));
    }

    @Test
    void parsesTextFile() throws IOException {
        String name = UUID.randomUUID() + "_test.txt";
        Path source = tempDir.resolve(name);
        Files.writeString(source, "Line one.\nLine two.\n\nLine three.", StandardCharsets.UTF_8);
        String text = parserFactory.parse(name);
        assertNotNull(text);
        assertTrue(text.contains("Line one"));
        assertTrue(text.contains("Line three"));
    }

    @Test
    void throwsForUnknownFileType() {
        assertThrows(IllegalArgumentException.class, () -> parserFactory.parse("image.png"));
    }

    @Test
    void parserBeansAreRegistered() {
        assertNotNull(parserFactory);
    }
}
