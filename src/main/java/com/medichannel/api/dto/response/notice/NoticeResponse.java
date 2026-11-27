package com.medichannel.api.dto.response.notice;

import java.time.OffsetDateTime;

public record NoticeResponse(
        Long id,
        String title,
        String body,
        String status,
        OffsetDateTime publishFrom,
        OffsetDateTime publishUntil,
        Long createdById,
        String createdByName,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
