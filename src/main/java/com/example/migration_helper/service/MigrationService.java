package com.example.migration_helper.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class MigrationService {

    private final JdbcTemplate sourceJdbc;
    private final JdbcTemplate targetJdbc;
    private final MigrationHistoryService historyService;

    // Pragmatic email regex (not full RFC, but good for validation)
    private static final Pattern EMAIL_REGEX = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    public MigrationService(
            @Qualifier("sourceJdbc") JdbcTemplate sourceJdbc,
            @Qualifier("targetJdbc") JdbcTemplate targetJdbc,
            MigrationHistoryService historyService) {
        this.sourceJdbc = sourceJdbc;
        this.targetJdbc = targetJdbc;
        this.historyService = historyService;
    }

    /* -------------------------
       Validation helpers
       ------------------------- */
    private String validateRow(Integer id, String name, String email, Boolean migrated) {
        if (id == null) return "ID is null";
        if (name == null || name.isBlank()) return "Name is empty";
        // allow letters and spaces only
        if (!name.matches("^[A-Za-z ]+$")) return "Name must contain only letters and spaces";
        if (email == null || email.isBlank()) return "Email is empty";
        if (!EMAIL_REGEX.matcher(email).matches()) return "Invalid email format";
        if (Boolean.TRUE.equals(migrated)) return "Already migrated";
        return null;
    }

    /* =======================================================
       FULL MIGRATION (UPSERT ALL ROWS) - validation + failed_rows logging
       ======================================================= */
    public int migrateUsersTable() {
        List<Map<String, Object>> rows =
            sourceJdbc.queryForList("SELECT id, name, email FROM users");

        String upsertTargetSql = "INSERT INTO users (id, name, email) VALUES (?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE name=VALUES(name), email=VALUES(email)";

        String insertFailedSql = "INSERT INTO failed_rows (source_id, name, email, reason) VALUES (?, ?, ?, ?) "
                + "ON CONFLICT (source_id) DO UPDATE SET reason = EXCLUDED.reason, failed_at = now()";

        int success = 0;
        int fail = 0;

        for (Map<String, Object> row : rows) {
            Integer id = (row.get("id") instanceof Number) ? ((Number) row.get("id")).intValue() : null;
            String name = (row.get("name") == null) ? null : row.get("name").toString();
            String email = (row.get("email") == null) ? null : row.get("email").toString();

            String error = validateRow(id, name, email, false);
            if (error != null) {
                // record failure in Postgres failed_rows (best-effort)
                try {
                    sourceJdbc.update(insertFailedSql, id, name, email, error);
                } catch (Exception e) {
                    // ignore - we don't want audit failure to stop migration
                }
                fail++;
                continue;
            }

            try {
                int affected = targetJdbc.update(upsertTargetSql, id, name, email);
                if (affected >= 0) success++;
                else fail++;
            } catch (Exception e) {
                // record failure in failed_rows
                try {
                    sourceJdbc.update(insertFailedSql, id, name, email, e.getMessage());
                } catch (Exception ex) {
                    // ignore
                }
                fail++;
            }
        }

        historyService.recordHistory("full", rows.size(), success, fail, "Full migration with validation");
        return success;
    }

    /* =======================================================
       ONCE MODE (validate, upsert, mark migrated) with failed_rows capture
       ======================================================= */
    public List<Map<String, Object>> migrateUsersOnce() {

        List<Map<String, Object>> rows =
            sourceJdbc.queryForList("SELECT id, name, email, migrated FROM users ORDER BY id");

        List<Map<String, Object>> results = new ArrayList<>();

        String upsertTarget = "INSERT INTO users (id, name, email) VALUES (?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE name=VALUES(name), email=VALUES(email)";
        String markSourceSql = "UPDATE users SET migrated = true, migrated_at = NOW() WHERE id = ?";
        String insertFailedSql = "INSERT INTO failed_rows (source_id, name, email, reason) VALUES (?, ?, ?, ?) "
                + "ON CONFLICT (source_id) DO UPDATE SET reason = EXCLUDED.reason, failed_at = now()";

        int successCount = 0;
        int failCount = 0;

        for (Map<String, Object> row : rows) {
            Integer id = (row.get("id") instanceof Number) ? ((Number) row.get("id")).intValue() : null;
            String name = (row.get("name") == null) ? null : row.get("name").toString();
            String email = (row.get("email") == null) ? null : row.get("email").toString();
            Boolean migrated = (row.get("migrated") instanceof Boolean) ? (Boolean) row.get("migrated") : Boolean.FALSE;

            java.util.Map<String,Object> r = new java.util.HashMap<>();
            r.put("id", id);
            r.put("name", name);
            r.put("email", email);

            String error = validateRow(id, name, email, migrated);

            if (error != null) {
                // record failure into failed_rows (best-effort)
                try {
                    sourceJdbc.update(insertFailedSql, id, name, email, error);
                } catch (Exception ex) {
                    // ignore
                }
                r.put("success", false);
                r.put("message", error);
                results.add(r);
                failCount++;
                continue;
            }

            try {
                int affected = targetJdbc.update(upsertTarget, id, name, email);
                // mark source as migrated (even if affected==0 treat as success)
                sourceJdbc.update(markSourceSql, id);
                r.put("success", true);
                r.put("message", "migrated");
                successCount++;
            } catch (Exception e) {
                // record into failed_rows
                try {
                    sourceJdbc.update(insertFailedSql, id, name, email, e.getMessage());
                } catch (Exception ex) {
                    // ignore
                }
                r.put("success", false);
                r.put("message", e.getMessage());
                failCount++;
            }

            results.add(r);
        }

        historyService.recordHistory("once", rows.size(), successCount, failCount, "Once migration with validation & failed_rows");
        return results;
    }
}
