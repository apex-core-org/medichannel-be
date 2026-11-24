package com.medichannel.api.dto.response.access;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PermissionCatalogItemResponse {
    private Long id;
    private String code;
    private String module;
    private String action;
    private String description;
}
