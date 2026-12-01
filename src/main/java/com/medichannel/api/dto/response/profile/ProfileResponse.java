package com.medichannel.api.dto.response.profile;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ProfileResponse {

    private Long userId;
    private String fullName;
    private String email;
    private String role;

    /** Patient-only fields */
    private String nic;
    private String dateOfBirth;
    private String gender;
    private String phone;
    private String address;
}
