package com.example.rural_education_platform.service;

import com.example.rural_education_platform.config.FileUploadProperties;
import com.example.rural_education_platform.exception.AppException;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.SecureRandom;

@Service
@RequiredArgsConstructor
public class FileStorageService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final FileUploadProperties fileUploadProperties;

    @PostConstruct
    public void ensureUploadDirectory() {
        try {
            Files.createDirectories(getUploadRoot());
        } catch (IOException ex) {
            throw AppException.internal("Failed to initialize upload directory", ex);
        }
    }

    public String store(MultipartFile file, String prefix) {
        if (file == null || file.isEmpty()) {
            throw AppException.badRequest("Upload file is required");
        }

        String originalFilename = StringUtils.cleanPath(
                file.getOriginalFilename() == null ? "file.bin" : file.getOriginalFilename());
        String sanitizedName = originalFilename.replaceAll("[^a-zA-Z0-9._-]", "_");
        String storedName = (prefix == null ? "file" : prefix) + "_" + nextToken(12) + "_" + sanitizedName;
        Path target = getUploadRoot().resolve(storedName).normalize();

        if (!target.startsWith(getUploadRoot())) {
            throw AppException.badRequest("Invalid upload target");
        }

        try {
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw AppException.internal("Failed to store file", ex);
        }

        return "uploads/" + storedName;
    }

    public ResponseEntity<Resource> download(String storedPath, String downloadName) {
        Path path = resolve(storedPath);
        if (!Files.exists(path)) {
            throw AppException.notFound("Resource file not found");
        }

        Resource resource = new FileSystemResource(path);
        String filename = StringUtils.hasText(downloadName) ? downloadName : path.getFileName().toString();
        MediaType mediaType = MediaTypeFactory.getMediaType(filename).orElse(MediaType.APPLICATION_OCTET_STREAM);

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
                .body(resource);
    }

    public void deleteIfExists(String storedPath) {
        if (!StringUtils.hasText(storedPath)) {
            return;
        }

        Path path = resolve(storedPath);
        try {
            Path uploadRoot = getUploadRoot();
            if (path.startsWith(uploadRoot) && Files.exists(path)) {
                Files.delete(path);
            }
        } catch (IOException ex) {
            throw AppException.internal("Failed to delete file", ex);
        }
    }

    public Path resolve(String storedPath) {
        if (!StringUtils.hasText(storedPath)) {
            throw AppException.notFound("Resource file not found");
        }

        Path path = Paths.get(storedPath);
        if (path.isAbsolute()) {
            return path.normalize();
        }

        Path projectRoot = Paths.get(System.getProperty("user.dir")).toAbsolutePath().normalize();
        Path candidate = projectRoot.resolve(storedPath).normalize();
        if (Files.exists(candidate)) {
            return candidate;
        }

        Path parentRoot = projectRoot.getParent();
        if (parentRoot != null) {
            candidate = parentRoot.resolve(storedPath).normalize();
            if (Files.exists(candidate)) {
                return candidate;
            }
        }

        Path uploadRoot = getUploadRoot();
        candidate = uploadRoot.resolve(path.getFileName().toString()).normalize();
        if (Files.exists(candidate)) {
            return candidate;
        }

        if (parentRoot != null && !Paths.get(fileUploadProperties.getPath()).isAbsolute()) {
            candidate = parentRoot.resolve(fileUploadProperties.getPath())
                    .resolve(path.getFileName().toString())
                    .normalize();
        }
        return candidate;
    }

    private Path getUploadRoot() {
        Path root = Paths.get(fileUploadProperties.getPath());
        if (!root.isAbsolute()) {
            Path projectRoot = Paths.get(System.getProperty("user.dir")).toAbsolutePath().normalize();
            Path parentRoot = projectRoot.getParent();
            if (parentRoot != null) {
                Path parentCandidate = parentRoot.resolve(fileUploadProperties.getPath()).normalize();
                if (Files.exists(parentCandidate)) {
                    return parentCandidate;
                }
            }
            root = projectRoot.resolve(fileUploadProperties.getPath());
        }
        return root.toAbsolutePath().normalize();
    }

    private String nextToken(int byteLength) {
        byte[] bytes = new byte[byteLength];
        SECURE_RANDOM.nextBytes(bytes);
        StringBuilder builder = new StringBuilder(byteLength * 2);
        for (byte value : bytes) {
            builder.append(Character.forDigit((value >> 4) & 0xF, 16));
            builder.append(Character.forDigit(value & 0xF, 16));
        }
        return builder.toString();
    }
}
