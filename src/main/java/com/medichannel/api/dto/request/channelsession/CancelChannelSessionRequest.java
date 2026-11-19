package com.medichannel.api.dto.request.channelsession;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CancelChannelSessionRequest {

    @NotBlank
    @Size(max = 300)
    private String reason;
}
