package com.medichannel.api.dto.response.access;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class PermissionMatrixResponse {
    private Long roleId;
    private String roleName;
    private List<ModuleMatrixRow> modules;

    @Data
    @Builder
    public static class ModuleMatrixRow {
        private String module;
        private boolean read;
        private boolean write;
        private boolean update;
        private boolean readAvailable;
        private boolean writeAvailable;
        private boolean updateAvailable;
    }
}
