package com.smartcampus.controller;

import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
public class HealthController {
    private final JdbcTemplate jdbcTemplate;

    public HealthController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping({"/api/health", "/api/db-test"})
    public ResponseEntity<Map<String, Object>> health() {
        try {
            Integer databaseResult = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            if (!Integer.valueOf(1).equals(databaseResult)) {
                return databaseUnavailable();
            }
            return ResponseEntity.ok(Map.of(
                    "status", "UP", "database", "UP", "timestamp", Instant.now()));
        } catch (DataAccessException exception) {
            return databaseUnavailable();
        }
    }

    private ResponseEntity<Map<String, Object>> databaseUnavailable() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                "status", "DOWN", "database", "DOWN", "timestamp", Instant.now()));
    }
}
