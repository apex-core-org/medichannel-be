package com.medichannel.api.dto.request.profile;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateProfileRequest {

    @NotBlank(message = "Full name is required")
    @Size(min = 2, max = 150, message = "Full name must be 2–150 characters")
    private String fullName;

    /** Required for CUSTOMER; ignored for other roles. */
    @Email(message = "email must be valid")
    @Size(max = 254)
    private String email;

    /** Required for CUSTOMER; ignored for other roles. */
    @Pattern(
            regexp = "^([0-9]{9}[vVxX]|[0-9]{12})$",
            message = "NIC must be 9 digits + V/X or 12 digits"
    )
    private String nic;

    /** Required for CUSTOMER; ignored for other roles. YYYY-MM-DD */
    @Pattern(regexp = "^\\d{4}-\\d{2}-\\d{2}$", message = "dateOfBirth must be YYYY-MM-DD")
    private String dateOfBirth;

    /** Required for CUSTOMER; ignored for other roles. */
    @Pattern(regexp = "^(MALE|FEMALE|OTHER)$", message = "gender must be MALE, FEMALE or OTHER")
    private String gender;

    /** Required for CUSTOMER; ignored for other roles. */
    @Pattern(regexp = "^07\\d{8}$", message = "phone must be 07XXXXXXXX")
    private String phone;

    /** Required for CUSTOMER; ignored for other roles. */
    @Size(min = 5, max = 500, message = "Address must be 5–500 characters")
    private String address;
}
