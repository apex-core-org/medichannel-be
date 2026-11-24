package com.medichannel.api.websocket.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AppointmentUpdatePayload {

    private Long appointmentId;
    private Long sessionId;
    private String status;
    private Integer appointmentNumber;
}
