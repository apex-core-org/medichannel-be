package com.medichannel.api.dto.response.admin;

import java.util.Map;

public record AdminDashboardResponse(
        Map<String, Long> usersByRole,
        long totalAccounts,
        long activeAccounts,
        long inactiveAccounts,
        long lockedAccounts,
        long mustChangePasswordAccounts,
        long loginSuccessToday,
        long loginFailedToday,
        long auditEventsToday,
        Map<String, Long> auditActionsToday
) {
}
