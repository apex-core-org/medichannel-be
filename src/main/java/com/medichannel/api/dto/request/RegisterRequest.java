package com.medichannel.api.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterRequest {

    @NotBlank
    @Email
    @Size(max = 254)
    private String email;

    @NotBlank
    @Size(min = 8, max = 72)
    @Pattern(
            regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,72}$",
            message = "password must include upper, lower and a digit"
    )
    private String password;

    @NotBlank
    @Size(min = 2, max = 150)
    private String fullName;

    @NotBlank
    @Pattern(
            regexp = "^([0-9]{9}[vVxX]|[0-9]{12})$",
            message = "NIC must be 9 digits + V/X or 12 digits"
    )
    private String nic;

    @NotBlank
    @Pattern(regexp = "^\\d{4}-\\d{2}-\\d{2}$", message = "dob must be YYYY-MM-DD")
    private String dob;

    @NotBlank
    @Pattern(regexp = "^(MALE|FEMALE|OTHER)$", message = "gender must be MALE, FEMALE or OTHER")
    private String gender;

    @NotBlank
    @Pattern(regexp = "^07\\d{8}$", message = "phone must be 07XXXXXXXX")
    private String phone;

    @NotBlank
    @Size(min = 5, max = 500)
    private String address;

    /** Ignored: public registration always assigns CUSTOMER. */
    private String role;
}
