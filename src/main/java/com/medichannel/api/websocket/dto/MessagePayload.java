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
public class MessagePayload {

    private Long consultationId;
    private Long messageId;
    private Long senderUserId;
    private String content;
    private OffsetDateTime sentAt;
}
