package com.medichannel.api.controllers;

import com.medichannel.api.dto.response.HealthResponse;
import com.medichannel.api.services.HealthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Health", description = "Application and database health checks")
public class HealthController {

    private final HealthService healthService;

    @GetMapping("/health")
    @Operation(
            summary = "Health check",
            description = "Returns whether the API process is running and whether the database connection succeeds."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "API and database are healthy",
                    content = @Content(schema = @Schema(implementation = HealthResponse.class))
            ),
            @ApiResponse(
                    responseCode = "503",
                    description = "API is up but database connection failed",
                    content = @Content(schema = @Schema(implementation = HealthResponse.class))
            )
    })
    public ResponseEntity<HealthResponse> health() {
        HealthResponse response = healthService.checkHealth();
        HttpStatus status = "UP".equals(response.getStatus()) ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE;
        return ResponseEntity.status(status).body(response);
    }
}
