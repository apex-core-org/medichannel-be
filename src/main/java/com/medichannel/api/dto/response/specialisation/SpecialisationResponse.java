package com.medichannel.api.dto.response.specialisation;

public record SpecialisationResponse(
        Long id,
        String name,
        String description,
        Boolean active
) {
}
