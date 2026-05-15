package com.cloneai.knowledge;

import com.cloneai.common.config.AppProperties;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class FileStorageService {

    private final AppProperties properties;

    public FileStorageService(AppProperties properties) {
        this.properties = properties;
    }

    public StoredFile save(UUID userId, UUID botId, UUID fileId, MultipartFile multipartFile) throws IOException {
        Path directory = rootPath().resolve(userId.toString()).resolve(botId.toString()).resolve(fileId.toString());
        Files.createDirectories(directory);
        String storedFilename = UUID.randomUUID() + "-" + multipartFile.getOriginalFilename();
        Path path = directory.resolve(storedFilename);
        Files.copy(multipartFile.getInputStream(), path, StandardCopyOption.REPLACE_EXISTING);

        return new StoredFile(path, storedFilename, sha256(path));
    }

    public Path resolve(UUID userId, UUID botId, UUID fileId, String storedFilename) {
        return rootPath().resolve(userId.toString()).resolve(botId.toString()).resolve(fileId.toString()).resolve(storedFilename);
    }

    public void delete(UUID userId, UUID botId, UUID fileId, String storedFilename) throws IOException {
        Path path = resolve(userId, botId, fileId, storedFilename);
        Files.deleteIfExists(path);
        Path parent = path.getParent();
        if (parent != null && Files.exists(parent)) {
            try (var files = Files.list(parent)) {
                if (files.findAny().isEmpty()) {
                    Files.deleteIfExists(parent);
                }
            }
        }
    }

    private Path rootPath() {
        return Path.of(properties.uploadRoot());
    }

    private String sha256(Path path) throws IOException {
        try (InputStream inputStream = Files.newInputStream(path)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            inputStream.transferTo(new java.io.OutputStream() {
                @Override
                public void write(int b) {
                    digest.update((byte) b);
                }

                @Override
                public void write(byte[] b, int off, int len) {
                    digest.update(b, off, len);
                }
            });
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    public record StoredFile(Path path, String storedFilename, String checksum) {
    }
}
