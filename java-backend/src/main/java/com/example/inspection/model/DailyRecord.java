package com.example.inspection.model;

import lombok.Data;

@Data
public class DailyRecord {
    private String id; // 格式：日期-卫星-巡检项ID
    private String date;
    private String satellite;
    private String category;
    private Long itemId;
    private String itemName;
    private String status00 = "pending";
    private String status08 = "pending";
    private String status16 = "pending";
    private String inspector00;
    private String inspector08;
    private String inspector16;
    private String remarks;
}
