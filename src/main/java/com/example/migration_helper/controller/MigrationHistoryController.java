package com.example.migration_helper.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.migration_helper.service.MigrationHistoryService;

@RestController
public class MigrationHistoryController {

    private final MigrationHistoryService historyService;

    public MigrationHistoryController(MigrationHistoryService historyService) {
        this.historyService = historyService;
    }

    @GetMapping("/migrate/history")
    public ResponseEntity<List<Map<String,Object>>> getHistory() {
        return ResponseEntity.ok(historyService.getHistory());
    }
}
