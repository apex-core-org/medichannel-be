package com.medichannel.api.dto.response.manager;

import java.math.BigDecimal;

public record TopDoctorReportResponse(
        Long doctorId,
        String displayName,
        long completed,
        BigDecimal avgRating
) {
}
