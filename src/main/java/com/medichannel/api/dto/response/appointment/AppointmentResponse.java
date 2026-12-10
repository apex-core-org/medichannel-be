package com.medichannel.api.dto.response.appointment;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;

@Data
@Builder
public class AppointmentResponse {

    private Long id;
    private String bookingReference;
    private short appointmentNumber;
    private LocalTime estimatedTime;
    private String status;
    private String paymentStatus;
    private String paymentMethod;
    private BigDecimal feeAmount;
    private OffsetDateTime paidAt;
    private OffsetDateTime bookedAt;
    private OffsetDateTime arrivedAt;
    private OffsetDateTime cancelledAt;
    private String cancelReason;
    private String reason;

    private Long sessionId;
    private LocalDate sessionDate;
    private LocalTime sessionStartTime;
    private LocalTime sessionEndTime;
    private String sessionType;
    private String sessionStatus;
    private short sessionDelayMinutes;
    private short minutesPerPatient;
    private short nowServingNumber;
    private Long roomId;
    private String roomCode;
    private String roomName;
    private Long doctorId;
    private String doctorName;

    private Long patientId;
    private String patientName;

    private Integer patientsBeforeMe;
}
