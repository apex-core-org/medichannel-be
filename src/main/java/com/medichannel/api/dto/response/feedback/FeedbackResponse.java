package com.medichannel.api.dto.response.feedback;

import java.time.OffsetDateTime;

public record FeedbackResponse(
        Long id,
        Long appointmentId,
        Long patientId,
        String patientName,
        Long doctorId,
        String doctorName,
        short rating,
        String comment,
        String status,
        OffsetDateTime createdAt,
        OffsetDateTime moderatedAt,
        Long moderatedById,
        String moderatedByName
) {
}
