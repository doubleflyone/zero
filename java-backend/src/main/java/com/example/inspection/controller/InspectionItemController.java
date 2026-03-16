package com.example.inspection.controller;

import com.example.inspection.model.InspectionItem;
import com.example.inspection.mapper.InspectionItemMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class InspectionItemController {

    @Autowired
    private InspectionItemMapper itemMapper;

    @GetMapping("/inspection-items")
    public List<InspectionItem> getAllItems() {
        return itemMapper.findAllOrderBySatelliteAndCategoryAndSortOrder();
    }

    @PostMapping("/inspection-items")
    public ResponseEntity<?> createItem(@RequestBody InspectionItem item) {
        if (item.getName() == null || item.getName().trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "巡检项名称不能为空"));
        }
        if (item.getSatellite() == null || item.getSatellite().trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "所属卫星不能为空"));
        }
        if (item.getCategory() == null || item.getCategory().trim().isEmpty()) {
            item.setCategory("其他");
        }
        
        // 查找该卫星下最大的排序号
        List<InspectionItem> existingItems = itemMapper.findBySatelliteOrderBySortOrderAsc(item.getSatellite());
        int maxSort = existingItems.stream().mapToInt(i -> i.getSortOrder() != null ? i.getSortOrder() : 0).max().orElse(0);
        item.setSortOrder(maxSort + 1);

        itemMapper.insert(item);
        return ResponseEntity.ok(Map.of("success", true, "item", item));
    }

    @PutMapping("/inspection-items/category")
    public ResponseEntity<?> updateCategory(@RequestBody Map<String, String> payload) {
        String satellite = payload.get("satellite");
        String oldCategory = payload.get("oldCategory");
        String newCategory = payload.get("newCategory");
        
        itemMapper.updateCategoryBySatelliteAndCategory(satellite, oldCategory, newCategory);
        return ResponseEntity.ok(Map.of("success", true));
    }

    @PutMapping("/inspection-items/reorder")
    public ResponseEntity<?> reorderItems(@RequestBody Map<String, Object> payload) {
        String satellite = (String) payload.get("satellite");
        List<Integer> itemIds = (List<Integer>) payload.get("itemIds");
        
        for (int i = 0; i < itemIds.size(); i++) {
            Long id = Long.valueOf(itemIds.get(i));
            Optional<InspectionItem> itemOpt = itemMapper.findById(id);
            if (itemOpt.isPresent()) {
                InspectionItem item = itemOpt.get();
                item.setSortOrder(i);
                itemMapper.update(item);
            }
        }
        
        return ResponseEntity.ok(Map.of("success", true));
    }

    @PutMapping("/inspection-items/{id}")
    public ResponseEntity<?> updateItem(@PathVariable Long id, @RequestBody InspectionItem itemDetails) {
        Optional<InspectionItem> itemOpt = itemMapper.findById(id);
        if (itemOpt.isPresent()) {
            InspectionItem item = itemOpt.get();
            if (itemDetails.getName() != null) item.setName(itemDetails.getName());
            if (itemDetails.getSatellite() != null) item.setSatellite(itemDetails.getSatellite());
            if (itemDetails.getCategory() != null) item.setCategory(itemDetails.getCategory());
            
            itemMapper.update(item);
            return ResponseEntity.ok(Map.of("success", true, "item", item));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("success", false, "message", "巡检项不存在"));
        }
    }

    @DeleteMapping("/inspection-items/{id}")
    public ResponseEntity<?> deleteItem(@PathVariable Long id) {
        itemMapper.deleteById(id);
        return ResponseEntity.ok(Map.of("success", true));
    }
}
