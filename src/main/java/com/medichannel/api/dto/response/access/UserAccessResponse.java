package com.medichannel.api.dto.response.access;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class UserAccessResponse {
    private Long userId;
    private String fullName;
    private String email;
    private String role;
    private List<String> rolePermissions;
    private List<String> extraPermissions;
    private List<String> effectivePermissions;
}
