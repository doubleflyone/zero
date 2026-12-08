package com.example.inspection.controller;

import com.example.inspection.service.LocalImageStorage;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/blog-images")
public class BlogImageController {
    private final LocalImageStorage imageStorage;

    public BlogImageController(LocalImageStorage imageStorage) {
        this.imageStorage = imageStorage;
    }

    @PostMapping
    public ResponseEntity<?> upload(@RequestPart("image") MultipartFile image) throws IOException {
        String path = imageStorage.save(image);
        return ResponseEntity.ok(Map.of("success", true, "path", path));
    }
}
