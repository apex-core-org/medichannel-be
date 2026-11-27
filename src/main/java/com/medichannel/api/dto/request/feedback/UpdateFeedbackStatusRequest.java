package com.medichannel.api.dto.request.feedback;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record UpdateFeedbackStatusRequest(

        @NotBlank(message = "Status is required")
        @Pattern(
                regexp = "APPROVED|HIDDEN|REMOVED",
                message = "Status must be APPROVED, HIDDEN, or REMOVED"
        )
        String status

) {
}
