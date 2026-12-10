package com.medichannel.api.websocket.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QueueUpdatePayload {

    private Long sessionId;
    private Integer nowServingNumber;
    private String status;
    private Integer delayMinutes;
    private Integer lastNumberIssued;
    private Integer numbersLeft;
    private OffsetDateTime updatedAt;
}
