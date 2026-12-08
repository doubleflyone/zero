package com.example.inspection.config;

import com.example.inspection.service.LocalImageStorage;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.time.Duration;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final LocalImageStorage imageStorage;

    public WebConfig(LocalImageStorage imageStorage) {
        this.imageStorage = imageStorage;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        CacheControl imageCache = CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable();
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(imageStorage.uploadDirectory().toUri().toString())
                .setCacheControl(imageCache);
        registry.addResourceHandler("/api/blog-images/files/**")
                .addResourceLocations(imageStorage.uploadDirectory().toUri().toString())
                .setCacheControl(imageCache);
    }
}
