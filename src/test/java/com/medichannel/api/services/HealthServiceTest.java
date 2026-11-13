package com.medichannel.api.services;

import com.medichannel.api.dto.response.HealthResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HealthServiceTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    @InjectMocks
    private HealthService healthService;

    @Test
    void checkHealth_whenDatabaseUp_returnsUp() {
        when(jdbcTemplate.queryForObject(anyString(), eq(Integer.class))).thenReturn(1);

        HealthResponse response = healthService.checkHealth();

        assertEquals("UP", response.getStatus());
        assertEquals("UP", response.getDatabase());
    }

    @Test
    void checkHealth_whenDatabaseDown_returnsDown() {
        when(jdbcTemplate.queryForObject(anyString(), eq(Integer.class)))
                .thenThrow(new RuntimeException("connection refused"));

        HealthResponse response = healthService.checkHealth();

        assertEquals("DOWN", response.getStatus());
        assertEquals("DOWN", response.getDatabase());
    }
}
