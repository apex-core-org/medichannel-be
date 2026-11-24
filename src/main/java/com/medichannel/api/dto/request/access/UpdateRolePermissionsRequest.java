package com.medichannel.api.dto.request.access;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class UpdateRolePermissionsRequest {

    @NotNull
    private List<String> permissionCodes = new ArrayList<>();
}
