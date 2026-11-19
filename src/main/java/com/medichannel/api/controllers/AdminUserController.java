package com.medichannel.api.controllers;

import com.medichannel.api.dto.request.CreateStaffRequest;
import com.medichannel.api.dto.response.ApiResponse;
import com.medichannel.api.dto.response.CreateStaffResponse;
import com.medichannel.api.services.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final AuthService authService;

    @PostMapping
    @PreAuthorize("hasAuthority('USER_CREATE_STAFF')")
    public ResponseEntity<ApiResponse<CreateStaffResponse>> createStaff(
            @Valid @RequestBody CreateStaffRequest request
    ) {
        CreateStaffResponse data = authService.createStaff(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Staff account created", data));
    }
}
