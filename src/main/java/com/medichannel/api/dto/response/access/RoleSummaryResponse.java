package com.medichannel.api.dto.response.access;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class RoleSummaryResponse {
    private Long id;
    private String name;
    private String description;
    private boolean system;
    private long userCount;
    private int permissionCount;
}
