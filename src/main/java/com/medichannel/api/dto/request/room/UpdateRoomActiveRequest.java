package com.medichannel.api.dto.request.room;

import jakarta.validation.constraints.NotNull;

public record UpdateRoomActiveRequest(

        @NotNull(message = "Active status is required")
        Boolean active

) {
}
