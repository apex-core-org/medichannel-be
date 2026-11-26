package com.medichannel.api.dto.response.doctor;

import java.math.BigDecimal;

public record DoctorResponse(
        Long id,
        Long userId,
        String userFullName,
        Long specialisationId,
        String specialisationName,
        String displayName,
        String slmcRegNumber,
        String qualifications,
        BigDecimal consultationFee,
        String bio,
        Boolean active
) {
}
