package com.medichannel.api.dto.request.appointment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class WalkInBookRequest {

    @NotNull
    private Long sessionId;

    @NotNull
    private Long patientId;

    @NotBlank
    @Size(max = 1000)
    private String reason;
}
