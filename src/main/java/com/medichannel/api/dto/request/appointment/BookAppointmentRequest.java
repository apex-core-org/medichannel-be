package com.medichannel.api.dto.request.appointment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class BookAppointmentRequest {

    @NotNull
    private Long sessionId;

    @NotBlank
    @Size(max = 1000)
    private String reason;
}
