package com.medichannel.api.dto.response.access;

import lombok.Builder;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@Builder
public class AccessUserResponse {
    private Long id;
    private String fullName;
    private String email;
    private String role;
    private boolean active;
    private boolean locked;
    private OffsetDateTime lastLoginAt;
    private boolean mustChangePassword;
}
