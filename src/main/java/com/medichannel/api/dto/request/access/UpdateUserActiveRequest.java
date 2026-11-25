package com.medichannel.api.dto.request.access;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateUserActiveRequest {

    @NotNull
    private Boolean active;
}
