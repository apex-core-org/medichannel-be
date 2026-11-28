package com.medichannel.api.dto.response.consultation;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;

@Data
@Builder
public class ConsultationResponse {

    private Long id;
    private Long appointmentId;
    private short appointmentNumber;
    private String appointmentStatus;
    private String bookingReference;

    private Long sessionId;
    private String sessionType;
    private String sessionStatus;
    private LocalDate sessionDate;
    private LocalTime sessionStartTime;
    private LocalTime sessionEndTime;

    private Long doctorId;
    private String doctorName;

    private Long patientId;
    private String patientName;

    private String status;
    private String diagnosis;
    private String advice;
    private String prescription;
    private OffsetDateTime startedAt;
    private OffsetDateTime endedAt;
}
