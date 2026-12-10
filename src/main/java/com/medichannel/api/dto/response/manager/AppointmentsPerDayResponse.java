package com.medichannel.api.dto.response.manager;

import java.time.LocalDate;

public record AppointmentsPerDayResponse(
        LocalDate date,
        long count
) {
}
