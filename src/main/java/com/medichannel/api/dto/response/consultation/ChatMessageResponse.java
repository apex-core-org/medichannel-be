package com.medichannel.api.dto.response.consultation;

import lombok.Builder;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@Builder
public class ChatMessageResponse {

    private Long id;
    private Long consultationId;
    private Long senderUserId;
    private String content;
    private OffsetDateTime sentAt;
}
