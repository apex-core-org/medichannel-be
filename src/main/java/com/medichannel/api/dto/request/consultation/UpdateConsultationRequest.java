package com.medichannel.api.dto.request.consultation;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateConsultationRequest {

    @Size(max = 8000)
    private String diagnosis;

    @Size(max = 8000)
    private String advice;

    @Size(max = 8000)
    private String prescription;
}
