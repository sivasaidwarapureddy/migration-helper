package com.example.migration_helper.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.migration_helper.model.RowResult;

@RestController
public class MigrationDetailController {

    private final JdbcTemplate sourceJdbc;
    private final JdbcTemplate targetJdbc;

    public MigrationDetailController(@Qualifier("sourceJdbc") JdbcTemplate sourceJdbc,
                                     @Qualifier("targetJdbc") JdbcTemplate targetJdbc) {
        this.sourceJdbc = sourceJdbc;
        this.targetJdbc = targetJdbc;
    }

    @PostMapping("/migrate/users/detail")
    public ResponseEntity<List<RowResult>> migrateUsersDetailed() {
        List<Map<String,Object>> rows;
        try {
            rows = sourceJdbc.queryForList("SELECT id, name, email FROM users");
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(List.of(new RowResult(null, null, null, false, "Source read failed: " + e.getMessage())));
        }

        List<RowResult> results = new ArrayList<>();
        String insertSql = "INSERT INTO users (id, name, email) VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE name = VALUES(name), email = VALUES(email)";

        for (Map<String,Object> row : rows) {
            Integer id = null;
            try {
                Object idObj = row.get("id");
                if (idObj instanceof Number) id = ((Number) idObj).intValue();
                else if (idObj != null) id = Integer.valueOf(idObj.toString());
            } catch (Exception ex) {
                results.add(new RowResult(null, null, null, false, "id conversion failed: " + ex.getMessage()));
                continue;
            }
            String name = row.get("name") == null ? null : row.get("name").toString();
            String email = row.get("email") == null ? null : row.get("email").toString();

            try {
                int affected = targetJdbc.update(insertSql, id, name, email);
                results.add(new RowResult(id, name, email, affected > 0, "affected=" + affected));
            } catch (Exception ex) {
                results.add(new RowResult(id, name, email, false, ex.getMessage()));
            }
        }

        return ResponseEntity.ok(results);
    }
}
