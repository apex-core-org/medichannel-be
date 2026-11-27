package com.medichannel.api.dto.request.notice;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record UpdateNoticeStatusRequest(

        @NotBlank(message = "Status is required")
        @Pattern(
                regexp = "PUBLISHED|HIDDEN|REMOVED",
                message = "Status must be PUBLISHED, HIDDEN, or REMOVED"
        )
        String status

) {
}
