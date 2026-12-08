package com.example.inspection.controller;

import com.example.inspection.model.DailyRecord;
import com.example.inspection.model.InspectionItem;
import com.example.inspection.mapper.DailyRecordMapper;
import com.example.inspection.mapper.UserMapper;
import com.example.inspection.service.InspectionTemplateCache;
import com.example.inspection.service.RecordRetentionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class InspectionController {
    private static final Logger log = LoggerFactory.getLogger(InspectionController.class);

    private final DailyRecordMapper recordMapper;
    private final InspectionTemplateCache templateCache;
    private final UserMapper userMapper;
    private final RecordRetentionService recordRetentionService;

    public InspectionController(DailyRecordMapper recordMapper,
                                InspectionTemplateCache templateCache,
                                UserMapper userMapper,
                                RecordRetentionService recordRetentionService) {
        this.recordMapper = recordMapper;
        this.templateCache = templateCache;
        this.userMapper = userMapper;
        this.recordRetentionService = recordRetentionService;
    }

    @GetMapping("/inspections")
    @Transactional
    public ResponseEntity<?> getInspections(@RequestParam String date) {
        final LocalDate parsedDate;
        try {
            parsedDate = LocalDate.parse(date);
        } catch (DateTimeParseException | NullPointerException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("success", false, "message", "日期格式不正确，应为 YYYY-MM-DD"));
        }

        String normalizedDate = parsedDate.format(DateTimeFormatter.ISO_LOCAL_DATE);

        try {
            List<DailyRecord> records = recordMapper.findByDate(normalizedDate);

            if (records.isEmpty()) {
                List<DailyRecord> archivedRecords = recordMapper.findArchivedByDate(normalizedDate);
                if (!archivedRecords.isEmpty()) {
                    List<DailyRecord> sortedArchived = new ArrayList<>(archivedRecords);
                    sortRecordsByTemplate(sortedArchived, templateCache.getAll());
                    return ResponseEntity.ok(sortedArchived);
                }
                // 超过保留期的历史日期不再回写空白记录，避免污染活动表及触发归档主键冲突。
                if (recordRetentionService.isArchivedDate(parsedDate)) {
                    return ResponseEntity.ok(List.of());
                }
                records = createRecordsForDate(normalizedDate);
            } else {
                syncRecordsWithTemplate(records, normalizedDate);
            }

            return ResponseEntity.ok(records);
        } catch (Exception e) {
            log.error("获取 {} 巡检数据失败", normalizedDate, e);
            return ResponseEntity.internalServerError()
                    .body(Map.of("success", false, "message", "获取巡检数据失败"));
        }
    }

    // 创建当天所有记录
    private List<DailyRecord> createRecordsForDate(String date) {
        List<InspectionItem> items = templateCache.getAll();
        List<DailyRecord> records = new ArrayList<>();

        for (InspectionItem item : items) {
            DailyRecord record = new DailyRecord();
            String id = date + "-" + item.getId();

            record.setId(id);
            record.setDate(date);
            record.setSatellite(item.getSatellite());
            record.setCategory(item.getCategory());
            record.setItemId(item.getId());
            record.setItemName(item.getName());
            record.setInputType(item.getInputType() != null ? item.getInputType() : "select");

            record.setStatus_00("");
            record.setStatus_08("");
            record.setStatus_16("");

            recordMapper.insert(record);
            records.add(record);
        }
        return records;
    }

    private void syncRecordsWithTemplate(List<DailyRecord> records, String date) {
        List<InspectionItem> items = templateCache.getAll();
        Map<Long, DailyRecord> recordMap = records.stream()
                .collect(Collectors.toMap(DailyRecord::getItemId, record -> record, (first, second) -> first));
        Map<Long, InspectionItem> itemMap = items.stream()
                .collect(Collectors.toMap(InspectionItem::getId, item -> item));

        // 历史记录是业务凭证。模板项删除后保留已经生成的记录，只影响未来日期。

        // 添加新增的记录（带 inputType）
        for (InspectionItem item : items) {
            if (!recordMap.containsKey(item.getId())) {
                DailyRecord record = new DailyRecord();
                String id = date + "-" + item.getId();

                record.setId(id);
                record.setDate(date);
                record.setSatellite(item.getSatellite());
                record.setCategory(item.getCategory());
                record.setItemId(item.getId());
                record.setItemName(item.getName());
                record.setInputType(item.getInputType() != null ? item.getInputType() : "select");
                record.setStatus_00("");
                record.setStatus_08("");
                record.setStatus_16("");

                recordMapper.insert(record);
                records.add(record);
                recordMap.put(item.getId(), record);
            }
        }

        // 只同步尚未填写的记录；已填写记录保留当时的项目快照，避免历史被后续模板修改覆盖。
        for (DailyRecord record : records) {
            if (!isUntouched(record)) continue;
            InspectionItem item = itemMap.get(record.getItemId());
            if (item == null || !metadataChanged(record, item)) continue;
            record.setItemName(item.getName());
            record.setSatellite(item.getSatellite());
            record.setCategory(item.getCategory());
            record.setInputType(item.getInputType() != null ? item.getInputType() : "select");
            recordMapper.update(record);
        }

        sortRecordsByTemplate(records, items);
    }

    private void sortRecordsByTemplate(List<DailyRecord> records, List<InspectionItem> items) {
        Set<Long> currentItemIds = items.stream().map(InspectionItem::getId).collect(Collectors.toSet());
        Map<Long, List<DailyRecord>> recordsByItemId = new LinkedHashMap<>();
        for (DailyRecord record : records) {
            recordsByItemId.computeIfAbsent(record.getItemId(), key -> new ArrayList<>()).add(record);
        }

        List<DailyRecord> sortedRecords = new ArrayList<>(records.size());
        for (InspectionItem item : items) {
            List<DailyRecord> matched = recordsByItemId.get(item.getId());
            if (matched != null) {
                sortedRecords.addAll(matched);
            }
        }
        records.stream()
                .filter(record -> !currentItemIds.contains(record.getItemId()))
                .forEach(sortedRecords::add);
        records.clear();
        records.addAll(sortedRecords);
    }

    private boolean metadataChanged(DailyRecord record, InspectionItem item) {
        String inputType = item.getInputType() != null ? item.getInputType() : "select";
        return !Objects.equals(record.getItemName(), item.getName())
                || !Objects.equals(record.getSatellite(), item.getSatellite())
                || !Objects.equals(record.getCategory(), item.getCategory())
                || !Objects.equals(record.getInputType(), inputType);
    }

    private boolean isUntouched(DailyRecord record) {
        return isBlank(record.getStatus_00()) && isBlank(record.getStatus_08())
                && isBlank(record.getStatus_16()) && isBlank(record.getRemarks())
                && isBlank(record.getInspector_00()) && isBlank(record.getInspector_08())
                && isBlank(record.getInspector_16());
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank() || "pending".equals(value);
    }

    @PostMapping("/inspections/{id}")
    public ResponseEntity<?> updateInspection(@PathVariable String id, @RequestBody Map<String, Object> payload,
                                              Authentication authentication) {
        Optional<DailyRecord> recordOpt = recordMapper.findById(id);
        if (recordOpt.isEmpty()) {
            if (recordMapper.findArchivedById(id).isPresent()) {
                return ResponseEntity.status(HttpStatus.CONFLICT)
                        .body(Map.of("success", false, "message", "历史归档记录仅供查看，不可修改"));
            }
            return ResponseEntity.notFound().build();
        }

        DailyRecord record = recordOpt.get();

        String inspectorName = userMapper.findByUsername(authentication.getName())
                .map(u -> u.getName() != null && !u.getName().isBlank() ? u.getName() : authentication.getName())
                .orElse(authentication.getName());

        if (payload.containsKey("status_00")) {
            record.setStatus_00(readBoundedText(payload.get("status_00"), 1000, "巡检状态"));
            record.setInspector_00(inspectorName);
        }
        if (payload.containsKey("status_08")) {
            record.setStatus_08(readBoundedText(payload.get("status_08"), 1000, "巡检状态"));
            record.setInspector_08(inspectorName);
        }
        if (payload.containsKey("status_16")) {
            record.setStatus_16(readBoundedText(payload.get("status_16"), 1000, "巡检状态"));
            record.setInspector_16(inspectorName);
        }
        if (payload.containsKey("remarks")) {
            record.setRemarks(readBoundedText(payload.get("remarks"), 5000, "备注"));
        }
        recordMapper.update(record);
        return ResponseEntity.ok(record);
    }

    private String readBoundedText(Object raw, int maxLength, String fieldName) {
        String value = raw == null ? "" : String.valueOf(raw);
        if (value.length() > maxLength) {
            throw new IllegalArgumentException(fieldName + "长度不能超过 " + maxLength + " 个字符");
        }
        return value;
    }
}
