package com.medichannel.api.dto.request.appointment;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CancelAppointmentRequest {

    @Size(max = 300)
    private String reason;
}
