package com.example.inspection.controller;

import com.example.inspection.mapper.BlogPostMapper;
import com.example.inspection.model.BlogPost;
import com.example.inspection.service.LocalImageStorage;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/blog-posts")
public class BlogController {
    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 50;

    private final BlogPostMapper postMapper;
    private final LocalImageStorage imageStorage;

    public BlogController(BlogPostMapper postMapper, LocalImageStorage imageStorage) {
        this.postMapper = postMapper;
        this.imageStorage = imageStorage;
    }

    @GetMapping
    public Object list(@RequestParam(required = false) Integer page,
                       @RequestParam(required = false) Integer size) {
        if (page == null && size == null) {
            return postMapper.findAll();
        }
        int safePage = page == null || page < 1 ? 1 : page;
        int safeSize = size == null ? DEFAULT_PAGE_SIZE : Math.min(MAX_PAGE_SIZE, Math.max(1, size));
        int offset = (safePage - 1) * safeSize;

        List<BlogPost> items = postMapper.findPageSummaries(offset, safeSize);
        long total = postMapper.count();
        boolean hasMore = (long) offset + items.size() < total;
        return Map.of(
                "items", items,
                "page", safePage,
                "size", safeSize,
                "total", total,
                "hasMore", hasMore
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<BlogPost> get(@PathVariable Long id) {
        return postMapper.findById(id).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    @Transactional
    public ResponseEntity<?> create(@RequestParam String title,
                                    @RequestParam(required = false, defaultValue = "") String summary,
                                    @RequestParam String content,
                                    @RequestPart(value = "image", required = false) MultipartFile image,
                                    Authentication authentication) throws IOException {
        validate(title, content);
        BlogPost post = new BlogPost();
        post.setTitle(title.trim());
        post.setSummary(summary.trim());
        post.setContent(content.trim());
        post.setCoverImage(imageStorage.save(image));
        post.setAuthor(authentication.getName());
        post.setPublishedAt(LocalDateTime.now());
        postMapper.insert(post);
        return ResponseEntity.ok(Map.of("success", true, "post", post));
    }

    // wx.uploadFile 使用 multipart POST；同时保留 PUT 供 Web 端使用。
    @RequestMapping(path = "/{id}", method = {RequestMethod.PUT, RequestMethod.POST})
    @Transactional
    public ResponseEntity<?> update(@PathVariable Long id,
                                    @RequestParam String title,
                                    @RequestParam(required = false, defaultValue = "") String summary,
                                    @RequestParam String content,
                                    @RequestParam(required = false, defaultValue = "false") boolean removeImage,
                                    @RequestPart(value = "image", required = false) MultipartFile image,
                                    Authentication authentication) throws IOException {
        validate(title, content);
        BlogPost post = postMapper.findById(id).orElse(null);
        if (post == null) return ResponseEntity.notFound().build();
        if (!canEdit(post, authentication)) {
            return ResponseEntity.status(403).body(Map.of("success", false, "message", "只能编辑自己发布的文章"));
        }

        String oldImage = post.getCoverImage();
        String newImage = imageStorage.save(image);
        post.setTitle(title.trim());
        post.setSummary(summary.trim());
        post.setContent(content.trim());
        if (newImage != null) post.setCoverImage(newImage);
        else if (removeImage) post.setCoverImage(null);
        postMapper.update(post);

        if ((newImage != null || removeImage) && oldImage != null) imageStorage.delete(oldImage);
        return ResponseEntity.ok(Map.of("success", true, "post", post));
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<?> delete(@PathVariable Long id, Authentication authentication) {
        BlogPost post = postMapper.findById(id).orElse(null);
        if (post == null) return ResponseEntity.notFound().build();
        if (!canEdit(post, authentication)) {
            return ResponseEntity.status(403).body(Map.of("success", false, "message", "只能删除自己发布的文章"));
        }
        postMapper.deleteById(id);
        imageStorage.delete(post.getCoverImage());
        return ResponseEntity.ok(Map.of("success", true));
    }

    private void validate(String title, String content) {
        if (title == null || title.isBlank()) throw new IllegalArgumentException("标题不能为空");
        if (content == null || content.isBlank()) throw new IllegalArgumentException("正文不能为空");
        if (title.length() > 200) throw new IllegalArgumentException("标题不能超过 200 个字符");
    }

    private boolean canEdit(BlogPost post, Authentication authentication) {
        return isAdmin(authentication) || post.getAuthor().equals(authentication.getName());
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }
}
