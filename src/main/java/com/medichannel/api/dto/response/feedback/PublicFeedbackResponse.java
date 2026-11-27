package com.medichannel.api.dto.response.feedback;

import java.time.OffsetDateTime;

public record PublicFeedbackResponse(
        Long id,
        short rating,
        String comment,
        String doctorName,
        OffsetDateTime createdAt
) {
}
