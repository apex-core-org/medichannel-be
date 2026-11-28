package com.medichannel.api.dto.request.notice;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

public record UpdateNoticeRequest(

        @NotBlank(message = "Title is required")
        @Size(max = 200, message = "Title cannot exceed 200 characters")
        String title,

        @NotBlank(message = "Body is required")
        @Size(max = 50000, message = "Body is too long")
        String body,

        OffsetDateTime publishFrom,

        OffsetDateTime publishUntil

) {
}
