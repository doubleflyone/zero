package com.example.inspection.controller;

import com.example.inspection.model.InspectionItem;
import com.example.inspection.mapper.InspectionItemMapper;
import com.example.inspection.service.InspectionTemplateCache;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class InspectionItemController {
    private static final Logger log = LoggerFactory.getLogger(InspectionItemController.class);
    private static final Set<String> ALLOWED_INPUT_TYPES = Set.of("select", "text", "ab");

    @Autowired
    private InspectionItemMapper itemMapper;
    @Autowired
    private InspectionTemplateCache templateCache;

    @GetMapping("/inspection-items")
    public List<InspectionItem> getAllItems() {
        return templateCache.getAll();
    }

    @PostMapping("/inspection-items")
    public Map<String, Object> createItem(@RequestBody InspectionItem item) {
        Map<String, Object> response = new HashMap<>();

        if (item.getName() == null || item.getName().trim().isEmpty()) {
            response.put("success", false);
            response.put("message", "巡检项名称不能为空");
            return response;
        }
        if (item.getSatellite() == null || item.getSatellite().trim().isEmpty()) {
            response.put("success", false);
            response.put("message", "所属卫星不能为空");
            return response;
        }
        item.setName(item.getName().trim());
        item.setSatellite(item.getSatellite().trim());
        if (item.getCategory() == null || item.getCategory().trim().isEmpty()) {
            item.setCategory("其他");
        } else {
            item.setCategory(item.getCategory().trim());
        }
        String inputType = item.getInputType() == null || item.getInputType().isBlank()
                ? "select"
                : item.getInputType().trim();
        if (!ALLOWED_INPUT_TYPES.contains(inputType)) {
            response.put("success", false);
            response.put("message", "不支持的输入类型");
            return response;
        }
        item.setInputType(inputType);

        // 获取当前卫星的所有项（按分类顺序和项顺序）
        List<InspectionItem> existing = itemMapper.findBySatelliteOrderBySortOrderAsc(item.getSatellite());

        // 检查是否已有相同分类的项
        Optional<Integer> existingCatOrder = existing.stream()
                .filter(i -> i.getCategory().equals(item.getCategory()))
                .map(InspectionItem::getCategorySortOrder)
                .findFirst();

        if (existingCatOrder.isPresent()) {
            // 已有该分类，使用已有的 categorySortOrder
            item.setCategorySortOrder(existingCatOrder.get());
        } else {
            // 新分类，分配新的 categorySortOrder（当前最大 + 1）
            int maxCatOrder = existing.stream()
                    .mapToInt(i -> i.getCategorySortOrder() != null ? i.getCategorySortOrder() : 0)
                    .max().orElse(0);
            item.setCategorySortOrder(maxCatOrder + 1);
        }

        // 设置 sort_order 为该分类内最大序号 + 1（放在分类末尾）
        List<InspectionItem> sameCategoryItems = existing.stream()
                .filter(i -> i.getCategory().equals(item.getCategory()))
                .collect(Collectors.toList());
        int maxSortOrder = sameCategoryItems.stream()
                .mapToInt(i -> i.getSortOrder() != null ? i.getSortOrder() : 0)
                .max().orElse(-1); // 如果没有项则从0开始
        item.setSortOrder(maxSortOrder + 1);

        // 插入数据库
        itemMapper.insert(item);
        templateCache.invalidate();

        response.put("success", true);
        response.put("item", item);
        return response;
    }

    @PutMapping("/inspection-items/category")
    public Map<String, Object> updateCategory(@RequestBody Map<String, String> payload) {
        String satellite = payload.get("satellite") == null ? "" : payload.get("satellite").trim();
        String oldCategory = payload.get("oldCategory") == null ? "" : payload.get("oldCategory").trim();
        String newCategory = payload.get("newCategory") == null ? "" : payload.get("newCategory").trim();

        if (satellite.isEmpty() || oldCategory.isEmpty() || newCategory.isEmpty()) {
            return Map.of("success", false, "message", "所属卫星和分类名称不能为空");
        }

        itemMapper.updateCategoryBySatelliteAndCategory(satellite, oldCategory, newCategory);
        templateCache.invalidate();

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        return response;
    }

    // ==================== 重点修改：分类排序持久化 ====================

    @PutMapping("/inspection-items/reorder")
    @Transactional
    public Map<String, Object> reorderItems(@RequestBody Map<String, Object> payload) {
        String satellite = (String) payload.get("satellite");
        List<?> rawIds = (List<?>) payload.get("itemIds");

        if (satellite == null || rawIds == null || rawIds.isEmpty()) {
            return Map.of("success", false, "message", "参数不能为空");
        }

        try {
            List<Long> itemIds = rawIds.stream()
                    .map(id -> Long.valueOf(id.toString()))
                    .toList();
            Map<Long, InspectionItem> itemsById = itemMapper.findBySatelliteOrderBySortOrderAsc(satellite).stream()
                    .collect(Collectors.toMap(InspectionItem::getId, item -> item));

            // 记录每个分类的新序号（从0开始）
            Map<String, Integer> categoryOrderMap = new HashMap<>();
            int currentCatOrder = 0;

            for (int i = 0; i < itemIds.size(); i++) {
                Long id = itemIds.get(i);
                int sortOrder = i; // 项在列表中的索引即为新的 sort_order

                InspectionItem item = itemsById.get(id);
                if (item == null) continue;

                // 更新项的顺序号
                item.setSortOrder(sortOrder);

                // 为分类分配新的 category_sort_order
                String category = item.getCategory();
                if (!categoryOrderMap.containsKey(category)) {
                    // 首次遇到该分类，分配下一个可用的序号
                    categoryOrderMap.put(category, currentCatOrder++);
                }
                int newCatOrder = categoryOrderMap.get(category);
                item.setCategorySortOrder(newCatOrder);

            }

            List<InspectionItem> orderedItems = itemIds.stream()
                    .map(itemsById::get)
                    .filter(Objects::nonNull)
                    .toList();
            if (orderedItems.isEmpty()) {
                return Map.of("success", false, "message", "没有可排序的巡检项");
            }
            itemMapper.updateOrder(satellite, orderedItems);
            templateCache.invalidate();

            return Map.of("success", true);
        } catch (NumberFormatException e) {
            return Map.of("success", false, "message", "巡检项 ID 格式不正确");
        } catch (Exception e) {
            log.error("保存卫星 {} 巡检项排序失败", satellite, e);
            return Map.of("success", false, "message", "排序保存失败，请稍后重试");
        }
    }
    @PutMapping("/inspection-items/{id}")
    public Map<String, Object> updateItem(@PathVariable Long id, @RequestBody InspectionItem itemDetails) {
        Map<String, Object> response = new HashMap<>();

        return itemMapper.findById(id)
                .map(item -> {
                   if (itemDetails.getName() != null) {
                       String trimmedName = itemDetails.getName().trim();
                       if (trimmedName.isEmpty()) {
                           response.put("success", false);
                           response.put("message", "巡检项名称不能为空");
                           return response;
                       }
                       item.setName(trimmedName);
                   }
                   if (itemDetails.getSatellite() != null) {
                       String trimmedSat = itemDetails.getSatellite().trim();
                       if (trimmedSat.isEmpty()) {
                           response.put("success", false);
                           response.put("message", "所属卫星不能为空");
                           return response;
                       }
                       item.setSatellite(trimmedSat);
                   }
                   if (itemDetails.getCategory() != null) {
                       String newCategory = itemDetails.getCategory().trim();
                       if (newCategory.isEmpty()) newCategory = "其他";
                       String oldCategory = item.getCategory();
                       item.setCategory(newCategory);
                       if (!oldCategory.equals(newCategory)) {
                           List<InspectionItem> satItems = itemMapper.findBySatelliteOrderBySortOrderAsc(item.getSatellite());
                           String finalNewCategory = newCategory;
                           Optional<Integer> existingCatOrder = satItems.stream()
                                   .filter(i -> i.getCategory().equals(finalNewCategory))
                                   .map(InspectionItem::getCategorySortOrder)
                                   .findFirst();
                           if (existingCatOrder.isPresent()) {
                               item.setCategorySortOrder(existingCatOrder.get());
                           } else {
                               int maxCatOrder = satItems.stream()
                                       .mapToInt(i -> i.getCategorySortOrder() != null ? i.getCategorySortOrder() : 0)
                                       .max().orElse(0);
                               item.setCategorySortOrder(maxCatOrder + 1);
                           }
                           List<InspectionItem> sameCatItems = satItems.stream()
                                   .filter(i -> i.getCategory().equals(finalNewCategory))
                                   .collect(Collectors.toList());
                           int maxSort = sameCatItems.stream()
                                   .mapToInt(i -> i.getSortOrder() != null ? i.getSortOrder() : 0)
                                   .max().orElse(-1);
                           item.setSortOrder(maxSort + 1);
                       }
                   }
                   if (itemDetails.getInputType() != null) {
                       String inputType = itemDetails.getInputType().trim();
                       if (!ALLOWED_INPUT_TYPES.contains(inputType)) {
                           response.put("success", false);
                           response.put("message", "不支持的输入类型");
                           return response;
                       }
                       item.setInputType(inputType);
                   }
                   if (itemDetails.getSortOrder() != null && item.getSortOrder() == null) item.setSortOrder(itemDetails.getSortOrder());
                   if (itemDetails.getCategorySortOrder() != null && item.getCategorySortOrder() == null) item.setCategorySortOrder(itemDetails.getCategorySortOrder());
                    itemMapper.update(item);
                    templateCache.invalidate();

                    response.put("success", true);
                    response.put("item", item);
                    return response;
                })
                .orElseGet(() -> {
                    response.put("success", false);
                    response.put("message", "巡检项不存在");
                    return response;
                });
    }

    @DeleteMapping("/inspection-items/{id}")
    public Map<String, Object> deleteItem(@PathVariable Long id) {
        itemMapper.deleteById(id);
        templateCache.invalidate();
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        return response;
    }
}
