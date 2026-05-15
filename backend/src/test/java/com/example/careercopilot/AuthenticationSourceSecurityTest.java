package com.example.careercopilot;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;

class AuthenticationSourceSecurityTest {

    @Test
    void productionEmailComponentsDoNotCacheOrExposePlaintextCodes() throws IOException {
        Path authSource = Path.of("src/main/java/com/example/careercopilot/auth");
        String source = Files.walk(authSource)
            .filter(path -> path.toString().endsWith(".java"))
            .map(AuthenticationSourceSecurityTest::read)
            .reduce("", (left, right) -> left + "\n" + right);

        assertFalse(source.contains("latestCodes"), "production code must not cache plaintext codes");
        assertFalse(source.contains("latestCode("), "production code must not expose plaintext codes");
        assertFalse(source.contains("Code: {}"), "production code must not log plaintext codes");
    }

    private static String read(Path path) {
        try {
            return Files.readString(path);
        } catch (IOException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
