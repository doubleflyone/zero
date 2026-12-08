package com.example.inspection.model;

import lombok.Data;

@Data
public class DailyRecord {
    private String id;
    private String date;
    private String satellite;
    private String category;
    private Long itemId;
    private String itemName;

    private String status_00 = "pending";
    private String status_08 = "pending";
    private String status_16 = "pending";

    private String inspector_00;
    private String inspector_08;
    private String inspector_16;

    private String remarks;

    // 关键字段：控制输入类型
    private String inputType = "select";
}