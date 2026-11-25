package com.medichannel.api.controllers;

import com.medichannel.api.common.http.ClientIpResolver;
import com.medichannel.api.dto.request.CreateStaffRequest;
import com.medichannel.api.dto.request.access.UpdateRolePermissionsRequest;
import com.medichannel.api.dto.request.access.UpdateUserAccessRequest;
import com.medichannel.api.dto.request.access.UpdateUserActiveRequest;
import com.medichannel.api.dto.response.ApiResponse;
import com.medichannel.api.dto.response.CreateStaffResponse;
import com.medichannel.api.dto.response.PageResponse;
import com.medichannel.api.dto.response.access.AccessUserResponse;
import com.medichannel.api.dto.response.access.PermissionCatalogItemResponse;
import com.medichannel.api.dto.response.access.PermissionMatrixResponse;
import com.medichannel.api.dto.response.access.RoleSummaryResponse;
import com.medichannel.api.dto.response.access.UserAccessResponse;
import com.medichannel.api.security.UserPrincipal;
import com.medichannel.api.services.AccessControlService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/access")
@RequiredArgsConstructor
public class AccessController {

    private final AccessControlService accessControlService;

    @GetMapping("/users")
    @PreAuthorize("hasAuthority('USER_READ')")
    public ResponseEntity<ApiResponse<PageResponse<AccessUserResponse>>> listUsers(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) Integer offset
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "OK",
                accessControlService.listUsers(principal, role, active, email, limit, offset)
        ));
    }

    @GetMapping("/users/{id}")
    @PreAuthorize("hasAuthority('USER_READ')")
    public ResponseEntity<ApiResponse<AccessUserResponse>> getUser(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(ApiResponse.ok("OK", accessControlService.getUser(principal, id)));
    }

    @PostMapping("/users")
    @PreAuthorize("hasAuthority('USER_WRITE')")
    public ResponseEntity<ApiResponse<CreateStaffResponse>> createStaff(
            @Valid @RequestBody CreateStaffRequest request
    ) {
        CreateStaffResponse data = accessControlService.createStaff(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Staff account created", data));
    }

    @PatchMapping("/users/{id}/active")
    @PreAuthorize("hasAuthority('USER_UPDATE')")
    public ResponseEntity<ApiResponse<AccessUserResponse>> updateActive(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserActiveRequest request,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "User status updated",
                accessControlService.updateActive(principal, id, request, ClientIpResolver.resolve(httpRequest))
        ));
    }

    @PostMapping("/users/{id}/reset-password")
    @PreAuthorize("hasAuthority('USER_UPDATE')")
    public ResponseEntity<ApiResponse<Map<String, String>>> resetPassword(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Password reset",
                accessControlService.resetPassword(principal, id, ClientIpResolver.resolve(httpRequest))
        ));
    }

    @GetMapping("/permissions")
    @PreAuthorize("hasAuthority('ROLE_READ')")
    public ResponseEntity<ApiResponse<List<PermissionCatalogItemResponse>>> listPermissions() {
        return ResponseEntity.ok(ApiResponse.ok("OK", accessControlService.listPermissionCatalog()));
    }

    @GetMapping("/roles")
    @PreAuthorize("hasAuthority('ROLE_READ')")
    public ResponseEntity<ApiResponse<List<RoleSummaryResponse>>> listRoles() {
        return ResponseEntity.ok(ApiResponse.ok("OK", accessControlService.listRoles()));
    }

    @GetMapping("/roles/{id}/permissions")
    @PreAuthorize("hasAuthority('ROLE_READ')")
    public ResponseEntity<ApiResponse<PermissionMatrixResponse>> getRolePermissions(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("OK", accessControlService.getRolePermissions(id)));
    }

    @PutMapping("/roles/{id}/permissions")
    @PreAuthorize("hasAuthority('ROLE_UPDATE')")
    public ResponseEntity<ApiResponse<PermissionMatrixResponse>> updateRolePermissions(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody UpdateRolePermissionsRequest request,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Role permissions updated",
                accessControlService.updateRolePermissions(
                        principal, id, request, ClientIpResolver.resolve(httpRequest)
                )
        ));
    }

    @GetMapping("/users/{id}/access")
    @PreAuthorize("hasAuthority('ACCESS_READ')")
    public ResponseEntity<ApiResponse<UserAccessResponse>> getUserAccess(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(ApiResponse.ok("OK", accessControlService.getUserAccess(principal, id)));
    }

    @PutMapping("/users/{id}/access")
    @PreAuthorize("hasAuthority('ACCESS_UPDATE')")
    public ResponseEntity<ApiResponse<UserAccessResponse>> updateUserAccess(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserAccessRequest request,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "User access updated",
                accessControlService.updateUserAccess(
                        principal, id, request, ClientIpResolver.resolve(httpRequest)
                )
        ));
    }
}
