package com.medichannel.api.dto.request.specialisation;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateSpecialisationRequest(

        @NotBlank(message = "Specialisation name is required")
        @Size(max = 100, message = "Specialisation name cannot exceed 100 characters")
        String name,

        @Size(max = 500, message = "Description cannot exceed 500 characters")
        String description

) {
}
