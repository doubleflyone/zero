package com.example.inspection.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class User {
    private Long id;
   private String username;
   private String name;
   @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;
    private String role; // 'admin' 或 'user'
    private String status; // 'active' 或 'pending'
}
