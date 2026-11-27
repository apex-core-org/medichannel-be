package com.medichannel.api.dto.response;

import java.time.OffsetDateTime;

public record NotificationResponse(
        Long id,
        String notificationType,
        String title,
        String message,
        Long sessionId,
        Long appointmentId,
        String sessionType,
        boolean read,
        OffsetDateTime createdAt
) {
}
