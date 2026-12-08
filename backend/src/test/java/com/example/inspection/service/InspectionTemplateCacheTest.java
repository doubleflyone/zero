package com.example.inspection.service;

import com.example.inspection.mapper.InspectionItemMapper;
import com.example.inspection.model.InspectionItem;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InspectionTemplateCacheTest {
    @Test
    void cachesTemplateAndReloadsAfterInvalidation() {
        InspectionItemMapper mapper = mock(InspectionItemMapper.class);
        when(mapper.findAllOrderBySatelliteAndCategoryAndSortOrder())
                .thenReturn(List.of(new InspectionItem()));

        InspectionTemplateCache cache = new InspectionTemplateCache(mapper);
        assertEquals(1, cache.getAll().size());
        assertEquals(1, cache.getAll().size());
        verify(mapper, times(1)).findAllOrderBySatelliteAndCategoryAndSortOrder();

        cache.invalidate();
        assertEquals(1, cache.getAll().size());
        verify(mapper, times(2)).findAllOrderBySatelliteAndCategoryAndSortOrder();
    }
}
