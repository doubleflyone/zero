package com.example.inspection.model;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class BlogPost {
    private Long id;
    private String title;
    private String summary;
    private String content;
    private String coverImage;
    private String author;
    private LocalDateTime publishedAt;
}
