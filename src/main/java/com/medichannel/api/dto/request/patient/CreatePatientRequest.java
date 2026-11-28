package com.medichannel.api.dto.request.patient;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreatePatientRequest(

        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 150, message = "Full name must be 2–150 characters")
        String fullName,

        @NotBlank(message = "NIC is required")
        @Pattern(
                regexp = "^([0-9]{9}[vVxX]|[0-9]{12})$",
                message = "NIC must be 9 digits + V/X or 12 digits"
        )
        String nic,

        @NotBlank(message = "Date of birth is required")
        @Pattern(regexp = "^\\d{4}-\\d{2}-\\d{2}$", message = "dob must be YYYY-MM-DD")
        String dob,

        @NotBlank(message = "Gender is required")
        @Pattern(regexp = "^(MALE|FEMALE|OTHER)$", message = "gender must be MALE, FEMALE or OTHER")
        String gender,

        @NotBlank(message = "Phone is required")
        @Pattern(regexp = "^07\\d{8}$", message = "phone must be 07XXXXXXXX")
        String phone,

        @NotBlank(message = "Address is required")
        @Size(min = 5, max = 500, message = "Address must be 5–500 characters")
        String address,

        @Email(message = "email must be valid")
        @Size(max = 254)
        String email

) {
}
