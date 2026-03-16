package com.example.inspection.controller;

import com.example.inspection.model.DailyRecord;
import com.example.inspection.model.InspectionItem;
import com.example.inspection.mapper.DailyRecordMapper;
import com.example.inspection.mapper.InspectionItemMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class InspectionController {

    @Autowired
    private DailyRecordMapper recordMapper;

    @Autowired
    private InspectionItemMapper itemMapper;

    @GetMapping("/inspections")
    @Transactional
    public ResponseEntity<?> getInspections(@RequestParam String date) {
        if (date == null || date.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Date is required"));
        }

        LocalDate requestDate = LocalDate.parse(date, DateTimeFormatter.ISO_LOCAL_DATE);
        LocalDate today = LocalDate.now();
        boolean isPastOrToday = !requestDate.isAfter(today);

        List<DailyRecord> records = recordMapper.findByDate(date);
        List<InspectionItem> allItems = itemMapper.findAllOrderBySatelliteAndCategoryAndSortOrder();

        if (records.isEmpty()) {
            // 基于当前模板生成新的巡检记录
            records = new ArrayList<>();
            for (InspectionItem item : allItems) {
                DailyRecord record = new DailyRecord();
                record.setId(date + "-" + item.getSatellite() + "-" + item.getId());
                record.setDate(date);
                record.setSatellite(item.getSatellite());
                record.setCategory(item.getCategory());
                record.setItemId(item.getId());
                record.setItemName(item.getName());
                records.add(record);
                recordMapper.insert(record);
            }
        } else if (!isPastOrToday) {
            // 对于未来日期，与模板保持同步
            Set<Long> currentItemIds = allItems.stream().map(InspectionItem::getId).collect(Collectors.toSet());
            
            // 移除不再存在的巡检项记录
            List<DailyRecord> toDelete = records.stream()
                    .filter(r -> !currentItemIds.contains(r.getItemId()))
                    .collect(Collectors.toList());
            if (!toDelete.isEmpty()) {
                for (DailyRecord r : toDelete) {
                    recordMapper.deleteById(r.getId());
                }
                records.removeAll(toDelete);
            }

            // 添加缺失的巡检项记录
            Set<Long> existingRecordItemIds = records.stream().map(DailyRecord::getItemId).collect(Collectors.toSet());
            List<DailyRecord> toAdd = new ArrayList<>();
            for (InspectionItem item : allItems) {
                if (!existingRecordItemIds.contains(item.getId())) {
                    DailyRecord record = new DailyRecord();
                    record.setId(date + "-" + item.getSatellite() + "-" + item.getId());
                    record.setDate(date);
                    record.setSatellite(item.getSatellite());
                    record.setCategory(item.getCategory());
                    record.setItemId(item.getId());
                    record.setItemName(item.getName());
                    toAdd.add(record);
                    recordMapper.insert(record);
                }
            }
            if (!toAdd.isEmpty()) {
                records.addAll(toAdd);
            }

            // 更新名称和分类
            for (DailyRecord record : records) {
                Optional<InspectionItem> itemOpt = allItems.stream().filter(i -> i.getId().equals(record.getItemId())).findFirst();
                if (itemOpt.isPresent()) {
                    InspectionItem item = itemOpt.get();
                    record.setItemName(item.getName());
                    record.setCategory(item.getCategory());
                    recordMapper.update(record);
                }
            }
        }

        // 按照模板顺序对记录进行排序
        Map<Long, Integer> itemOrderMap = new HashMap<>();
        for (int i = 0; i < allItems.size(); i++) {
            itemOrderMap.put(allItems.get(i).getId(), i);
        }
        
        records.sort(Comparator.comparingInt(r -> itemOrderMap.getOrDefault(r.getItemId(), Integer.MAX_VALUE)));

        return ResponseEntity.ok(records);
    }

    @PostMapping("/inspections/{id}")
    public ResponseEntity<?> updateInspection(@PathVariable String id, @RequestBody Map<String, Object> payload) {
        String date = (String) payload.get("date");
        if (date == null) return ResponseEntity.badRequest().body(Map.of("message", "Date is required"));

        Optional<DailyRecord> recordOpt = recordMapper.findById(id);
        if (recordOpt.isPresent()) {
            DailyRecord record = recordOpt.get();
            
            if (payload.containsKey("status_00")) record.setStatus00((String) payload.get("status_00"));
            if (payload.containsKey("status_08")) record.setStatus08((String) payload.get("status_08"));
            if (payload.containsKey("status_16")) record.setStatus16((String) payload.get("status_16"));
            
            if (payload.containsKey("inspector_00")) record.setInspector00((String) payload.get("inspector_00"));
            if (payload.containsKey("inspector_08")) record.setInspector08((String) payload.get("inspector_08"));
            if (payload.containsKey("inspector_16")) record.setInspector16((String) payload.get("inspector_16"));
            
            if (payload.containsKey("remarks")) record.setRemarks((String) payload.get("remarks"));
            
            recordMapper.update(record);
            return ResponseEntity.ok(record);
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Record not found"));
        }
    }
}
