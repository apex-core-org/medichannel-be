package com.medichannel.api.dto.response.manager;

import java.time.LocalTime;

public record ManagerDashboardSessionResponse(
        Long id,
        String doctorName,
        String type,
        LocalTime startTime,
        String status,
        short nowServingNumber,
        int booked,
        short maxPatients
) {
}
