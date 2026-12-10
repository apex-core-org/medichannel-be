package com.medichannel.api.dto.response.manager;

import java.math.BigDecimal;

public record NoShowRateResponse(
        long noShow,
        long seen,
        BigDecimal ratePercent
) {
}
