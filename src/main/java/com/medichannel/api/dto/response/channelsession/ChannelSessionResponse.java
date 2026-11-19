package com.medichannel.api.dto.response.channelsession;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;

@Data
@Builder
public class ChannelSessionResponse {

    private Long id;
    private Long doctorId;
    private String doctorName;
    private Long specialisationId;
    private String specialisationName;
    private Long roomId;
    private String roomCode;
    private String roomName;
    private LocalDate sessionDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private String sessionType;
    private short maxPatients;
    private short minutesPerPatient;
    private BigDecimal feeLkr;
    private String status;
    private short delayMinutes;
    private short lastNumberIssued;
    private short nowServingNumber;
    private short numbersLeft;
    private String cancelReason;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}
