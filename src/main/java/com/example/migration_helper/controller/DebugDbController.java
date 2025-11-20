package com.example.migration_helper.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DebugDbController {

    private final JdbcTemplate sourceJdbc;
    private final JdbcTemplate targetJdbc;

    public DebugDbController(@Qualifier("sourceJdbc") JdbcTemplate sourceJdbc,
                             @Qualifier("targetJdbc") JdbcTemplate targetJdbc) {
        this.sourceJdbc = sourceJdbc;
        this.targetJdbc = targetJdbc;
    }

    @GetMapping("/debug/dbs")
    public Map<String, Object> dbInfo() {
        Map<String, Object> r = new HashMap<>();
        try {
            // Postgres: current_database(); MySQL: DATABASE()
            Object srcDb = safeQueryFirst(sourceJdbc, "SELECT current_database()", "SELECT DATABASE()");
            Object srcVer = safeQueryFirst(sourceJdbc, "SELECT version()", "SELECT VERSION()");
            r.put("source.database", srcDb);
            r.put("source.version", srcVer);
        } catch (Exception e) {
            r.put("source.error", e.getMessage());
        }

        try {
            Object tgtDb = safeQueryFirst(targetJdbc, "SELECT current_database()", "SELECT DATABASE()");
            Object tgtVer = safeQueryFirst(targetJdbc, "SELECT version()", "SELECT VERSION()");
            r.put("target.database", tgtDb);
            r.put("target.version", tgtVer);
        } catch (Exception e) {
            r.put("target.error", e.getMessage());
        }
        return r;
    }

    private Object safeQueryFirst(JdbcTemplate t, String primary, String fallback) {
        try {
            return t.queryForObject(primary, Object.class);
        } catch (Exception e) {
            // try fallback (MySQL vs Postgres differences)
            try {
                return t.queryForObject(fallback, Object.class);
            } catch (Exception ex) {
                throw new RuntimeException("both queries failed: " + e.getMessage() + " / " + ex.getMessage());
            }
        }
    }
}
