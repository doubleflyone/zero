package com.example.inspection.model;

import lombok.Data;

@Data
public class InspectionItem {
    private Long id;
    private String satellite;
    private String category;
    private String name;
    private Integer sortOrder = 0;
}
