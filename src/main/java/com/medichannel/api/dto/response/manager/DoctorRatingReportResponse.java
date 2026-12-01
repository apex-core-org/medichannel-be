package com.medichannel.api.dto.response.manager;

import java.math.BigDecimal;

public record DoctorRatingReportResponse(
        Long doctorId,
        String displayName,
        BigDecimal avgRating,
        long ratingCount
) {
}
