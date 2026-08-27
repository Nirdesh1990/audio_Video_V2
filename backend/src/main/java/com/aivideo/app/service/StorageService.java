package com.aivideo.app.service;

import com.aivideo.app.config.AppProperties;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class StorageService {

    private static final Set<String> ALLOWED_AUDIO_EXT = Set.of("mp3", "wav", "m4a", "aac", "flac", "ogg");
    private static final Set<String> ALLOWED_IMAGE_EXT = Set.of("png", "jpg", "jpeg", "webp");

    private final Path storageRoot;

    public StorageService(AppProperties props) {
        this.storageRoot = Path.of(props.getStoragePath()).toAbsolutePath().normalize();
    }

    public Path jobDir(UUID jobId) {
        return storageRoot.resolve(jobId.toString()).normalize();
    }

    public Path createJobDirectories(UUID jobId) throws IOException {
        Path root = jobDir(jobId);
        // reject any jobId path that would escape the storage root
        if (!root.startsWith(storageRoot)) {
            throw new IllegalArgumentException("Invalid job path.");
        }
        Files.createDirectories(root.resolve("input"));
        Files.createDirectories(root.resolve("analysis"));
        Files.createDirectories(root.resolve("intermediate"));
        Files.createDirectories(root.resolve("output"));
        return root;
    }

    public String extensionOf(String originalFilename) {
        if (originalFilename == null || !originalFilename.contains(".")) {
            return "";
        }
        return originalFilename.substring(originalFilename.lastIndexOf('.') + 1).toLowerCase();
    }

    public void validateAudioExtension(String originalFilename) {
        String ext = extensionOf(originalFilename);
        if (!ALLOWED_AUDIO_EXT.contains(ext)) {
            throw new IllegalArgumentException("Unsupported audio format: ." + ext +
                    ". Allowed: " + ALLOWED_AUDIO_EXT);
        }
    }

    public void validateImageExtension(String originalFilename) {
        String ext = extensionOf(originalFilename);
        if (!ALLOWED_IMAGE_EXT.contains(ext)) {
            throw new IllegalArgumentException("Unsupported image format: ." + ext +
                    ". Allowed: " + ALLOWED_IMAGE_EXT);
        }
    }

    /** Always writes with a generated UUID name; never trusts the original file name as a path. */
    public Path saveAudio(UUID jobId, MultipartFile audio) throws IOException {
        validateAudioExtension(audio.getOriginalFilename());
        String ext = extensionOf(audio.getOriginalFilename());
        Path target = jobDir(jobId).resolve("input").resolve("audio." + ext);
        copySafely(audio, target);
        return target;
    }

    public Path saveCharacterImage(UUID jobId, MultipartFile image) throws IOException {
        validateImageExtension(image.getOriginalFilename());
        String ext = extensionOf(image.getOriginalFilename());
        Path target = jobDir(jobId).resolve("input").resolve("character." + ext);
        copySafely(image, target);
        return target;
    }

    private void copySafely(MultipartFile file, Path target) throws IOException {
        Path normalizedTarget = target.normalize();
        if (!normalizedTarget.startsWith(storageRoot)) {
            throw new IllegalArgumentException("Invalid target path.");
        }
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, normalizedTarget, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public void deleteJobFiles(UUID jobId) throws IOException {
        Path root = jobDir(jobId);
        if (!Files.exists(root)) {
            return;
        }
        try (var walk = Files.walk(root)) {
            List<Path> paths = walk.sorted((a, b) -> b.compareTo(a)).toList();
            for (Path p : paths) {
                Files.deleteIfExists(p);
            }
        }
    }

    public Path storageRoot() {
        return storageRoot;
    }
}
