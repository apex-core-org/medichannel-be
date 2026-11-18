package com.medichannel.api.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateStaffRequest {

    @NotBlank
    @Email
    @Size(max = 254)
    private String email;

    @NotBlank
    @Size(min = 2, max = 150)
    private String fullName;

    @NotBlank
    @Pattern(regexp = "^(DOCTOR|MANAGER|ADMIN)$", message = "role must be DOCTOR, MANAGER or ADMIN")
    private String role;

    /** Required when role is ADMIN or MANAGER. Format: 07XXXXXXXX */
    @Pattern(regexp = "^07\\d{8}$", message = "phone must be 07XXXXXXXX")
    private String phone;

    /** Optional for ADMIN / MANAGER profile */
    @Size(max = 100)
    private String designation;
}
