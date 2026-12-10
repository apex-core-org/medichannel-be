package com.medichannel.api.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginRequest {

    /**
     * Email address or patient phone number (07XXXXXXXX).
     * Kept as {@code email} for backward compatibility with existing clients.
     */
    @NotBlank
    private String email;

    @NotBlank
    private String password;
}
