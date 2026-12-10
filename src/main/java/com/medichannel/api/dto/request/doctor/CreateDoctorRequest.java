package com.medichannel.api.dto.request.doctor;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateDoctorRequest(

        @NotNull(message = "User ID is required")
        Long userId,

        @NotNull(message = "Specialisation ID is required")
        Long specialisationId,

        @NotBlank(message = "Display name is required")
        @Size(max = 150, message = "Display name cannot exceed 150 characters")
        String displayName,

        @NotBlank(message = "SLMC registration number is required")
        @Size(max = 20, message = "SLMC registration number cannot exceed 20 characters")
        String slmcRegNumber,

        @Size(max = 500, message = "Qualifications cannot exceed 500 characters")
        String qualifications,

        @NotNull(message = "Consultation fee is required")
        @DecimalMin(value = "0.0", inclusive = true, message = "Consultation fee cannot be negative")
        BigDecimal consultationFee,

        String bio

) {
}
