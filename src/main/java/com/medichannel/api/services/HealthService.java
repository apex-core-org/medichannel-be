package com.medichannel.api.services;

import com.medichannel.api.dto.response.HealthResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;

@Service
@RequiredArgsConstructor
public class HealthService {

    private final JdbcTemplate jdbcTemplate;

    public HealthResponse checkHealth() {
        boolean databaseUp = isDatabaseUp();
        boolean overallUp = databaseUp;

        return HealthResponse.builder()
                .status(overallUp ? "UP" : "DOWN")
                .database(databaseUp ? "UP" : "DOWN")
                .message(overallUp
                        ? "Backend is working and database connection succeeded"
                        : "Backend is running but database connection failed")
                .timestamp(OffsetDateTime.now())
                .build();
    }

    private boolean isDatabaseUp() {
        try {
            Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            return result != null && result == 1;
        } catch (Exception ex) {
            return false;
        }
    }
}
