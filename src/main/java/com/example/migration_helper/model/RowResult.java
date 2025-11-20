package com.example.migration_helper.model;

public class RowResult {
    public Integer id;
    public String name;
    public String email;
    public boolean success;
    public String message;

    public RowResult(Integer id, String name, String email, boolean success, String message) {
        this.id = id; 
        this.name = name; 
        this.email = email; 
        this.success = success; 
        this.message = message;
    }
}
