package com.example.inspection.controller;

import com.example.inspection.mapper.DailyRecordMapper;
import com.example.inspection.mapper.UserMapper;
import com.example.inspection.model.DailyRecord;
import com.example.inspection.model.InspectionItem;
import com.example.inspection.service.InspectionTemplateCache;
import com.example.inspection.service.RecordRetentionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InspectionControllerTest {
    private DailyRecordMapper recordMapper;
    private InspectionTemplateCache templateCache;
    private UserMapper userMapper;
    private RecordRetentionService recordRetentionService;
    private InspectionController controller;

    @BeforeEach
    void setUp() {
        recordMapper = mock(DailyRecordMapper.class);
        templateCache = mock(InspectionTemplateCache.class);
        userMapper = mock(UserMapper.class);
        recordRetentionService = new RecordRetentionService(recordMapper, 365);
        controller = new InspectionController(recordMapper, templateCache, userMapper, recordRetentionService);
    }

    @Test
    void rejectsInvalidDateFormatWithoutTouchingDatabase() {
        ResponseEntity<?> response = controller.getInspections("not-a-date");

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        verify(recordMapper, never()).findByDate(any());
        verify(recordMapper, never()).insert(any());
    }

    @Test
    void returnsArchivedRecordsWithoutRecreatingActiveRows() {
        String oldDate = LocalDate.now().minusDays(400).toString();
        DailyRecord archived = new DailyRecord();
        archived.setId(oldDate + "-1");
        archived.setDate(oldDate);
        archived.setItemId(1L);
        archived.setItemName("时统时间检查");
        archived.setStatus_00("normal");

        when(recordMapper.findByDate(oldDate)).thenReturn(List.of());
        when(recordMapper.findArchivedByDate(oldDate)).thenReturn(List.of(archived));
        when(templateCache.getAll()).thenReturn(List.of());

        ResponseEntity<?> response = controller.getInspections(oldDate);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(List.of(archived), response.getBody());
        verify(recordMapper, never()).insert(any());
    }

    @Test
    void returnsEmptyListForArchivedDateWithNoDataInsteadOfCreatingBlankRows() {
        String oldDate = LocalDate.now().minusDays(500).toString();

        when(recordMapper.findByDate(oldDate)).thenReturn(List.of());
        when(recordMapper.findArchivedByDate(oldDate)).thenReturn(List.of());

        ResponseEntity<?> response = controller.getInspections(oldDate);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(((List<?>) response.getBody()).isEmpty());
        verify(recordMapper, never()).insert(any());
    }

    @Test
    void createsRecordsForActiveDateWhenNotYetInitialized() {
        String today = LocalDate.now().toString();
        InspectionItem item = new InspectionItem();
        item.setId(10L);
        item.setSatellite("FY-2G");
        item.setCategory("时统");
        item.setName("时统时间检查");
        item.setInputType("select");

        when(recordMapper.findByDate(today)).thenReturn(List.of());
        when(recordMapper.findArchivedByDate(today)).thenReturn(List.of());
        when(templateCache.getAll()).thenReturn(List.of(item));

        ResponseEntity<?> response = controller.getInspections(today);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1, ((List<?>) response.getBody()).size());
        verify(recordMapper).insert(any(DailyRecord.class));
    }

    @Test
    void rejectsUpdatingArchivedRecordWithConflict() {
        String archivedId = "2024-01-01-1";
        DailyRecord archived = new DailyRecord();
        archived.setId(archivedId);

        when(recordMapper.findById(archivedId)).thenReturn(Optional.empty());
        when(recordMapper.findArchivedById(archivedId)).thenReturn(Optional.of(archived));

        Authentication auth = new UsernamePasswordAuthenticationToken(
                "alice", null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
        ResponseEntity<?> response = controller.updateInspection(archivedId, Map.of("status_00", "normal"), auth);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        verify(recordMapper, never()).update(any());
    }
}
