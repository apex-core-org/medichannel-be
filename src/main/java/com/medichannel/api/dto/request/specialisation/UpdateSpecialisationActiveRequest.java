package com.medichannel.api.dto.request.specialisation;

import jakarta.validation.constraints.NotNull;

public record UpdateSpecialisationActiveRequest(

        @NotNull(message = "Active status is required")
        Boolean active

) {
}
