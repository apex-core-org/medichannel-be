package com.medichannel.api.dto.response.manager;

import java.math.BigDecimal;
import java.util.List;

public record ManagerDashboardResponse(
        List<ManagerDashboardSessionResponse> todaySessions,
        long appointmentsToday,
        long noShowsToday,
        BigDecimal revenueToday
) {
}
