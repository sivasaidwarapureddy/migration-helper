package com.example.migration_helper.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller for source DB test operations:
 * - POST /source/users         : insert a user into Postgres source
 * - GET  /source/users         : list users; optional ?migrated=true|false to filter
 */
@RestController
public class SourceController {

    private final JdbcTemplate sourceJdbc;

    public SourceController(@Qualifier("sourceJdbc") JdbcTemplate sourceJdbc) {
        this.sourceJdbc = sourceJdbc;
    }

    @PostMapping("/source/users")
    public ResponseEntity<String> addSourceUser(@RequestBody java.util.Map<String, Object> payload) {
        String name = payload.getOrDefault("name", "").toString();
        String email = payload.getOrDefault("email", "").toString();
        if (email.isEmpty()) {
            return ResponseEntity.badRequest().body("email is required");
        }

        try {
            sourceJdbc.update("INSERT INTO users (name, email) VALUES (?, ?)", name, email);
            return ResponseEntity.ok("Inserted into source: " + email);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Insert failed: " + e.getMessage());
        }
    }

    @GetMapping("/source/users")
    public ResponseEntity<List<Map<String,Object>>> listSourceUsers(@RequestParam(name = "migrated", required = false) String migrated) {
        String sql;
        if ("true".equalsIgnoreCase(migrated)) {
            sql = "SELECT id, name, email, migrated, migrated_at FROM users WHERE migrated = true ORDER BY id";
        } else if ("false".equalsIgnoreCase(migrated)) {
            sql = "SELECT id, name, email, migrated, migrated_at FROM users WHERE (migrated = false OR migrated IS NULL) ORDER BY id";
        } else {
            sql = "SELECT id, name, email, migrated, migrated_at FROM users ORDER BY id";
        }
        List<Map<String,Object>> rows = sourceJdbc.queryForList(sql);
        return ResponseEntity.ok(rows);
    }
}
