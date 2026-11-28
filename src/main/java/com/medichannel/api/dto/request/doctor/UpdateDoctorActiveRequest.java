package com.medichannel.api.dto.request.doctor;

import jakarta.validation.constraints.NotNull;

public record UpdateDoctorActiveRequest(

        @NotNull(message = "Active status is required")
        Boolean active

) {
}
