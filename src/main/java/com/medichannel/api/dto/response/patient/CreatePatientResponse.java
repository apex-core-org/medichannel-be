package com.medichannel.api.dto.response.patient;

public record CreatePatientResponse(
        Long id,
        String fullName,
        String email,
        String temporaryPassword,
        boolean mustChangePassword
) {
}
