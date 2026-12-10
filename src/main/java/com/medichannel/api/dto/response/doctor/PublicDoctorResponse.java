package com.medichannel.api.dto.response.doctor;

import java.math.BigDecimal;

public record PublicDoctorResponse(
        Long id,
        String displayName,
        Long specialisationId,
        String specialisationName,
        String qualifications,
        BigDecimal consultationFee,
        String bio,
        String slmcRegNumber
) {
}
