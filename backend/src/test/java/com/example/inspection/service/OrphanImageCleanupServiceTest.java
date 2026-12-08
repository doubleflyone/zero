package com.example.inspection.service;

import com.example.inspection.mapper.BlogPostMapper;
import com.example.inspection.model.BlogPost;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OrphanImageCleanupServiceTest {

    @Test
    void deletesOnlyUnreferencedImagesOlderThanGracePeriod(@TempDir Path tempDir) throws Exception {
        LocalImageStorage storage = new LocalImageStorage(tempDir.toString());
        BlogPostMapper postMapper = mock(BlogPostMapper.class);

        Path referencedCover = tempDir.resolve("cover.jpg");
        Path referencedInline = tempDir.resolve("inline.jpg");
        Path recentDraft = tempDir.resolve("recent-draft.jpg");
        Path expiredOrphan = tempDir.resolve("expired-orphan.jpg");

        Files.writeString(referencedCover, "a");
        Files.writeString(referencedInline, "b");
        Files.writeString(recentDraft, "c");
        Files.writeString(expiredOrphan, "d");

        FileTime twoDaysAgo = FileTime.from(Instant.now().minus(48, ChronoUnit.HOURS));
        Files.setLastModifiedTime(referencedCover, twoDaysAgo);
        Files.setLastModifiedTime(referencedInline, twoDaysAgo);
        Files.setLastModifiedTime(expiredOrphan, twoDaysAgo);

        BlogPost post = new BlogPost();
        post.setCoverImage("/api/blog-images/files/cover.jpg");
        post.setContent("正文 ![插图](/uploads/inline.jpg)");
        when(postMapper.findAllImageReferences()).thenReturn(List.of(post));

        OrphanImageCleanupService service = new OrphanImageCleanupService(postMapper, storage, 24);
        int deleted = service.cleanupOrphanImages();

        assertEquals(1, deleted);
        assertTrue(Files.exists(referencedCover));
        assertTrue(Files.exists(referencedInline));
        assertTrue(Files.exists(recentDraft));
        assertFalse(Files.exists(expiredOrphan));
    }
}
