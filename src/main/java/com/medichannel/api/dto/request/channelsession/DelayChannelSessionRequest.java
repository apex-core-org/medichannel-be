package com.medichannel.api.dto.request.channelsession;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class DelayChannelSessionRequest {

    @NotNull
    @Min(1)
    @Max(240)
    private Short delayMinutes;
}
