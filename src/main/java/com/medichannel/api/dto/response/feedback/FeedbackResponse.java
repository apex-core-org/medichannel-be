package com.medichannel.api.dto.response.feedback;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.OffsetDateTime;

@Data
@Builder
public class FeedbackResponse {

    private Long id;
    private Long appointmentId;
    private Long doctorId;
    private String doctorName;
    private Long patientId;
    private String patientName;
    private Long sessionId;
    private LocalDate sessionDate;
    private short rating;
    private String comment;
    private String status;
    private OffsetDateTime createdAt;
    private OffsetDateTime moderatedAt;
    private Long moderatedById;
    private String moderatedByName;
}
