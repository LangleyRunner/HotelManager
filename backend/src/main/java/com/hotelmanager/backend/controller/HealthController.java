package com.hotelmanager.backend.controller;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class HealthController {
    private final DataSource dataSource;
    private volatile boolean ready;
    @org.springframework.context.event.EventListener(org.springframework.boot.context.event.ApplicationReadyEvent.class)
    public void applicationReady(){ready=true;}
    public HealthController(DataSource dataSource) { this.dataSource = dataSource; }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        if(!ready) return ResponseEntity.status(503).body(Map.of("status","STARTING"));
        try (Connection connection = dataSource.getConnection()) {
            if (connection.isValid(2)) return ResponseEntity.ok(Map.of("status", "UP"));
        } catch (SQLException ignored) {
            // Only return availability; never expose connection details or credentials.
        }
        return ResponseEntity.status(503).body(Map.of("status", "DOWN"));
    }
}
