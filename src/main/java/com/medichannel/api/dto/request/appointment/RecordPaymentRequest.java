package com.medichannel.api.dto.request.appointment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class RecordPaymentRequest {

    @NotBlank
    @Pattern(regexp = "^(PENDING|PAID)$", message = "paymentStatus must be PENDING or PAID")
    private String paymentStatus;

    @Pattern(regexp = "^(CASH|CARD)$", message = "paymentMethod must be CASH or CARD")
    private String paymentMethod;
}
