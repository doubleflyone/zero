package com.example.inspection.service;

import com.example.inspection.mapper.BlogPostMapper;
import com.example.inspection.model.BlogPost;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Periodically removes uploaded image files that are no longer referenced
 * by any blog post cover or content and are older than the configured grace window.
 */
@Service
public class OrphanImageCleanupService {
    private static final Logger log = LoggerFactory.getLogger(OrphanImageCleanupService.class);
    private static final Pattern IMAGE_FILENAME_PATTERN =
            Pattern.compile("/(?:api/blog-images/files|uploads)/([a-zA-Z0-9._-]+)");

    private final BlogPostMapper postMapper;
    private final LocalImageStorage imageStorage;
    private final long graceHours;

    @Autowired
    public OrphanImageCleanupService(BlogPostMapper postMapper,
                                     LocalImageStorage imageStorage,
                                     @Value("${app.orphan-image-grace-hours:24}") long graceHours) {
        this.postMapper = postMapper;
        this.imageStorage = imageStorage;
        this.graceHours = graceHours;
    }

    @Scheduled(cron = "0 30 2 * * ?")
    public int cleanupOrphanImages() {
        if (graceHours < 0) {
            return 0;
        }

        Path uploadDir = imageStorage.uploadDirectory();
        if (!Files.isDirectory(uploadDir)) {
            return 0;
        }

        Set<String> referencedFilenames = collectReferencedFilenames(postMapper.findAllImageReferences());
        Instant cutoff = Instant.now().minus(Duration.ofHours(graceHours));
        int deletedCount = 0;

        try (Stream<Path> entries = Files.list(uploadDir)) {
            List<Path> files = entries.filter(Files::isRegularFile).toList();
            for (Path file : files) {
                String filename = file.getFileName().toString();
                if (filename.startsWith(".") || referencedFilenames.contains(filename)) {
                    continue;
                }
                try {
                    Instant lastModified = Files.getLastModifiedTime(file).toInstant();
                    if (!lastModified.isAfter(cutoff) && Files.deleteIfExists(file)) {
                        deletedCount++;
                    }
                } catch (IOException e) {
                    log.warn("清理孤儿图片失败: {}", filename, e);
                }
            }
        } catch (IOException e) {
            log.error("扫描上传目录 {} 失败", uploadDir, e);
        }

        if (deletedCount > 0) {
            log.info("孤儿图片清理完成：已删除 {} 个未被引用的历史图片文件", deletedCount);
        }
        return deletedCount;
    }

    Set<String> collectReferencedFilenames(List<BlogPost> posts) {
        Set<String> filenames = new HashSet<>();
        if (posts == null) return filenames;
        for (BlogPost post : posts) {
            extractFilenames(post.getCoverImage(), filenames);
            extractFilenames(post.getContent(), filenames);
        }
        return filenames;
    }

    private void extractFilenames(String text, Set<String> target) {
        if (text == null || text.isBlank()) return;
        Matcher matcher = IMAGE_FILENAME_PATTERN.matcher(text);
        while (matcher.find()) {
            target.add(matcher.group(1));
        }
    }
}
