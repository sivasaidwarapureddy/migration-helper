package com.example.migration_helper.service;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * Service to write and read migration history records.
 */
@Service
public class MigrationHistoryService {

    private final JdbcTemplate targetJdbc;

    public MigrationHistoryService(@Qualifier("targetJdbc") JdbcTemplate targetJdbc) {
        this.targetJdbc = targetJdbc;
    }

    public void recordHistory(String runType, int totalRows, int successRows, int failedRows, String note) {
        String sql = "INSERT INTO migration_history (run_type, total_rows, success_rows, failed_rows, note) VALUES (?, ?, ?, ?, ?)";
        targetJdbc.update(sql, runType, totalRows, successRows, failedRows, note);
    }

    public List<Map<String,Object>> getHistory() {
        String sql = "SELECT id, run_type, total_rows, success_rows, failed_rows, note, run_at "
                   + "FROM migration_history ORDER BY id DESC";
        return targetJdbc.queryForList(sql);
    }
}
