package com.medichannel.api.controllers;

import com.medichannel.api.dto.response.ApiResponse;
import com.medichannel.api.dto.response.admin.AdminDashboardResponse;
import com.medichannel.api.services.AdminDashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminDashboardController {

    private final AdminDashboardService adminDashboardService;

    @GetMapping("/dashboard")
    @PreAuthorize("hasAuthority('AUDIT_READ') or hasAuthority('USER_READ')")
    public ResponseEntity<ApiResponse<AdminDashboardResponse>> dashboard() {
        return ResponseEntity.ok(ApiResponse.ok(
                "Admin dashboard retrieved successfully",
                adminDashboardService.getOverview()
        ));
    }
}
