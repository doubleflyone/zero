package com.example.inspection.service;

import com.example.inspection.mapper.InspectionItemMapper;
import com.example.inspection.model.InspectionItem;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;

@Component
public class InspectionTemplateCache {
    private static final long TTL_MILLIS = Duration.ofMinutes(5).toMillis();

    private final InspectionItemMapper itemMapper;
    private volatile List<InspectionItem> cachedItems = List.of();
    private volatile long expiresAt;

    public InspectionTemplateCache(InspectionItemMapper itemMapper) {
        this.itemMapper = itemMapper;
    }

    public List<InspectionItem> getAll() {
        long now = System.currentTimeMillis();
        List<InspectionItem> snapshot = cachedItems;
        if (now < expiresAt) return snapshot;

        synchronized (this) {
            if (now >= expiresAt) {
                cachedItems = List.copyOf(itemMapper.findAllOrderBySatelliteAndCategoryAndSortOrder());
                expiresAt = now + TTL_MILLIS;
            }
            return cachedItems;
        }
    }

    public void invalidate() {
        expiresAt = 0;
    }
}
