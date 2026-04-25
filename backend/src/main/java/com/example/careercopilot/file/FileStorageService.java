package com.example.careercopilot.file;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Service
public class FileStorageService {

    @Value("${app.upload-dir:uploads}")
    private String uploadDir;

    private Path uploadPath;

    @PostConstruct
    void init() {
        uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
        if (!Files.exists(uploadPath)) {
            try {
                Files.createDirectories(uploadPath);
            } catch (IOException e) {
                throw new RuntimeException("Failed to create upload directory: " + uploadDir, e);
            }
        }
    }

    public String store(MultipartFile file) {
        String originalFilename = file.getOriginalFilename();
        String safeFilename = originalFilename == null || originalFilename.isBlank()
            ? "upload"
            : Paths.get(originalFilename).getFileName().toString();
        String storedName = UUID.randomUUID() + "_" + safeFilename;
        try {
            Path targetPath = uploadPath.resolve(storedName);
            file.transferTo(targetPath.toFile());
            return storedName;
        } catch (IOException e) {
            throw new RuntimeException("Failed to store file", e);
        }
    }

    public Path resolvePath(String storedName) {
        return uploadPath.resolve(storedName);
    }
}
