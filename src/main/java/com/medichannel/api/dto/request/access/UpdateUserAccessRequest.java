package com.medichannel.api.dto.request.access;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class UpdateUserAccessRequest {

    @NotBlank
    @Pattern(regexp = "^(CUSTOMER|DOCTOR|MANAGER)$", message = "role must be CUSTOMER, DOCTOR or MANAGER")
    private String role;

    private List<String> extraPermissionCodes = new ArrayList<>();
}
