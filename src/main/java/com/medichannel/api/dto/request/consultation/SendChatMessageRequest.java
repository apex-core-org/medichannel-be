package com.medichannel.api.dto.request.consultation;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SendChatMessageRequest {

    @NotBlank
    @Size(max = 2000)
    private String content;
}
