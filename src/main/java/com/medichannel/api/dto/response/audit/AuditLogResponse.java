package com.medichannel.api.dto.response.audit;

import java.time.OffsetDateTime;
import java.util.Map;

public record AuditLogResponse(
        Long id,
        Long userId,
        String userName,
        String action,
        String entityType,
        Long entityId,
        String ipAddress,
        Map<String, Object> details,
        OffsetDateTime createdAt
) {
}
