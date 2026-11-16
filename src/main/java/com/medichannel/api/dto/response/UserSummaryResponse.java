package com.medichannel.api.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserSummaryResponse {

    private Long userId;
    private String email;
    private String fullName;
    private String role;
    private List<String> permissions;
    private boolean mustChangePassword;
    private boolean active;
}
