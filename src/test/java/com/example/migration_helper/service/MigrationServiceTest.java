package com.example.migration_helper.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.HashMap;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.jdbc.core.JdbcTemplate;

public class MigrationServiceTest {

    private JdbcTemplate sourceJdbc;
    private JdbcTemplate targetJdbc;
    private MigrationHistoryService historyService;
    private MigrationService migrationService;

    @BeforeEach
    void setup() {
        sourceJdbc = Mockito.mock(JdbcTemplate.class);
        targetJdbc = Mockito.mock(JdbcTemplate.class);
        historyService = Mockito.mock(MigrationHistoryService.class);

        migrationService = new MigrationService(sourceJdbc, targetJdbc, historyService);
    }

    @Test
    void migrateUsersOnce_validRows_shouldUpsertAndMark() {
        // prepare two valid rows
        Map<String,Object> r1 = new HashMap<>();
        r1.put("id", 10);
        r1.put("name", "Alice");
        r1.put("email", "alice@example.com");
        r1.put("migrated", false);

        Map<String,Object> r2 = new HashMap<>();
        r2.put("id", 11);
        r2.put("name", "Bob");
        r2.put("email", "bob@example.com");
        r2.put("migrated", false);

        List<Map<String,Object>> rows = new ArrayList<>();
        rows.add(r1);
        rows.add(r2);

        when(sourceJdbc.queryForList("SELECT id, name, email, migrated FROM users ORDER BY id")).thenReturn(rows);
        when(targetJdbc.update(anyString(), any(), any(), any())).thenReturn(1);
        // Use type-specific matcher for the UPDATE (id is int)
        when(sourceJdbc.update(startsWith("UPDATE users SET migrated"), anyInt())).thenReturn(1);

        var results = migrationService.migrateUsersOnce();

        assertEquals(2, results.size());
        assertTrue(Boolean.TRUE.equals(results.get(0).get("success")));
        assertEquals("migrated", results.get(0).get("message"));
        assertTrue(Boolean.TRUE.equals(results.get(1).get("success")));
    }

    @Test
    void migrateUsersOnce_invalidRows_shouldRecordFailureAndReturnFalse() {
        Map<String,Object> bad = new HashMap<>();
        bad.put("id", 20);
        bad.put("name", "BadName123"); // invalid name (contains digits)
        bad.put("email", "bad@example.com");
        bad.put("migrated", false);

        List<Map<String,Object>> rows = new ArrayList<>();
        rows.add(bad);

        when(sourceJdbc.queryForList("SELECT id, name, email, migrated FROM users ORDER BY id")).thenReturn(rows);

        // when insertion to failed_rows is attempted, accept an int and three strings
        when(sourceJdbc.update(startsWith("INSERT INTO failed_rows"), anyInt(), anyString(), anyString(), anyString())).thenReturn(1);

        var results = migrationService.migrateUsersOnce();

        assertEquals(1, results.size());
        assertFalse(Boolean.TRUE.equals(results.get(0).get("success")));
        assertTrue(((String) results.get(0).get("message")).toLowerCase().contains("name must contain only letters"));
    }
}
