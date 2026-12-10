package com.medichannel.api.dto.response.manager;

import java.math.BigDecimal;

public record RevenuePeriodResponse(
        String period,
        BigDecimal amount
) {
}
