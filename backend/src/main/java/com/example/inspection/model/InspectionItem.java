package com.example.inspection.model;

import lombok.Data;

@Data
public class InspectionItem {
    private Long id;
    private String satellite;
    private String category;
    private String name;
    private Integer sortOrder = 0;

    // 新增字段
    private String inputType = "select";   // "select" 或 "text"

    // 新增字段：分类排序专用（只控制分类块顺序）
    private Integer categorySortOrder = 0;
}
