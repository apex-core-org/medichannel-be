package com.medichannel.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Application and database health status")
public class HealthResponse {

    @Schema(description = "Overall application status", example = "UP")
    private String status;

    @Schema(description = "Database connectivity status", example = "UP")
    private String database;

    @Schema(description = "Human-readable status message")
    private String message;

    @Schema(description = "Response timestamp in ISO-8601")
    private OffsetDateTime timestamp;
}
