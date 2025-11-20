package com.example.migration_helper.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.migration_helper.service.MigrationService;

@RestController
public class MigrationController {

    private final MigrationService migrationService;

    public MigrationController(MigrationService migrationService) {
        this.migrationService = migrationService;
    }

    @PostMapping("/migrate/users")
    public ResponseEntity<String> migrateUsers() {
        int migrated = migrationService.migrateUsersTable();
        return ResponseEntity.ok("Migrated rows: " + migrated);
    }

    @PostMapping("/migrate/users/once")
    public ResponseEntity<List<Map<String,Object>>> migrateUsersOnce() {
        List<Map<String,Object>> results = migrationService.migrateUsersOnce();
        return ResponseEntity.ok(results);
    }
}
