package com.example.inspection.model;

import lombok.Data;

@Data
public class User {
    private Long id;
    private String username;
    private String password;
    private String role; // 'admin' 或 'user'
    private String status; // 'active' 或 'pending'
}
