package com.medichannel.api.dto.response;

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
public class CreateStaffResponse {

    private Long userId;
    private Long adminId;
    private Long managerId;
    private String email;
    private String fullName;
    private String role;
    private String phone;
    private String designation;
    private String temporaryPassword;
    private boolean mustChangePassword;
}
