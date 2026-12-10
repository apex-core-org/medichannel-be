package com.medichannel.api.dto.request.channelsession;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

@Data
public class CreateChannelSessionRequest {

    @NotNull
    private Long doctorId;

    private Long roomId;

    @NotNull
    private LocalDate sessionDate;

    @NotNull
    private LocalTime startTime;

    @NotNull
    private LocalTime endTime;

    @NotNull
    @Pattern(regexp = "^(PHYSICAL|ONLINE)$", message = "sessionType must be PHYSICAL or ONLINE")
    private String sessionType;

    @NotNull
    @Min(1)
    @Max(60)
    private Short maxPatients;

    @NotNull
    @Min(5)
    @Max(30)
    private Short minutesPerPatient;

    @NotNull
    @DecimalMin(value = "0.00", inclusive = true)
    private BigDecimal feeLkr;
}
