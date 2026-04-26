package com.streaming.platform.service.impl;

import com.streaming.platform.dto.VideoResponse;
import com.streaming.platform.entity.Video;
import com.streaming.platform.exception.FileStorageException;
import com.streaming.platform.exception.InvalidVideoFileException;
import com.streaming.platform.mapper.VideoMapper;
import com.streaming.platform.repository.VideoRepository;
import com.streaming.platform.service.VideoService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
public class VideoServiceImpl implements VideoService {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "video/mp4",
            "video/x-matroska",
            "video/avi"
    );

    private final VideoRepository videoRepository;
    private final Path videosDir;

    public VideoServiceImpl(
            VideoRepository videoRepository,
            @Value("${app.storage.videos-dir}") String videosDir
    ) {
        this.videoRepository = videoRepository;
        this.videosDir = Paths.get(videosDir).normalize();
    }

    @Override
    public VideoResponse uploadVideo(MultipartFile file, String title, String description) {
        validateFile(file);

        String sanitizedTitle = StringUtils.hasText(title) ? title.trim() : null;
        if (!StringUtils.hasText(sanitizedTitle)) {
            throw new InvalidVideoFileException("Title is required");
        }

        String originalName = StringUtils.cleanPath(StringUtils.hasText(file.getOriginalFilename())
                ? file.getOriginalFilename()
                : "video");
        String ext = extractExtension(originalName);

        String uniqueName = UUID.randomUUID() + (ext.isEmpty() ? "" : "." + ext);

        try {
            Files.createDirectories(videosDir);
            Path target = videosDir.resolve(uniqueName).normalize();

            if (!target.startsWith(videosDir)) {
                throw new InvalidVideoFileException("Invalid upload path");
            }

            log.info("Uploading video: title='{}', filename='{}', contentType='{}', size={}",
                    sanitizedTitle, originalName, file.getContentType(), file.getSize());

            file.transferTo(target);

            String storedPath = toCleanStoredPath(videosDir, target);

            Video video = Video.builder()
                    .title(sanitizedTitle)
                    .description(StringUtils.hasText(description) ? description.trim() : null)
                    .filePath(storedPath)
                    .size(file.getSize())
                    .createdAt(Instant.now())
                    .build();

            Video saved = videoRepository.save(video);
            return VideoMapper.toResponse(saved);
        } catch (IOException ex) {
            log.error("Failed to store uploaded file: {}", ex.getMessage(), ex);
            throw new FileStorageException("Failed to store uploaded file", ex);
        }
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidVideoFileException("File must not be empty");
        }
        String contentType = file.getContentType();
        if (!StringUtils.hasText(contentType) || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new InvalidVideoFileException("Unsupported video content type: " + contentType);
        }
    }

    private String extractExtension(String filename) {
        String name = StringUtils.cleanPath(filename);
        int lastDot = name.lastIndexOf('.');
        if (lastDot < 0 || lastDot == name.length() - 1) {
            return "";
        }
        String ext = name.substring(lastDot + 1).toLowerCase(Locale.ROOT);
        // Keep extensions aligned with accepted formats (mp4/mkv/avi)
        return switch (ext) {
            case "mp4", "mkv", "avi" -> ext;
            default -> "";
        };
    }

    private String toCleanStoredPath(Path baseDir, Path target) {
        try {
            Path relative = baseDir.toAbsolutePath().normalize().relativize(target.toAbsolutePath().normalize());
            return baseDir.getFileName().resolve(relative).toString().replace('\\', '/');
        } catch (Exception ignored) {
            return target.toString().replace('\\', '/');
        }
    }
}

