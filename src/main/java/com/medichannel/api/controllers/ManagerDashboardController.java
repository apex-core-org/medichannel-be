package com.medichannel.api.controllers;

import com.medichannel.api.dto.response.ApiResponse;
import com.medichannel.api.dto.response.manager.AppointmentsPerDayResponse;
import com.medichannel.api.dto.response.manager.DoctorRatingReportResponse;
import com.medichannel.api.dto.response.manager.ManagerDashboardResponse;
import com.medichannel.api.dto.response.manager.NoShowRateResponse;
import com.medichannel.api.dto.response.manager.RevenuePeriodResponse;
import com.medichannel.api.dto.response.manager.SessionTypesReportResponse;
import com.medichannel.api.dto.response.manager.TopDoctorReportResponse;
import com.medichannel.api.security.Permissions;
import com.medichannel.api.services.ManagerDashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/manager")
@RequiredArgsConstructor
public class ManagerDashboardController {

    private final ManagerDashboardService managerDashboardService;

    @GetMapping("/dashboard")
    @PreAuthorize("hasAuthority('" + Permissions.REPORT_READ + "')")
    public ResponseEntity<ApiResponse<ManagerDashboardResponse>> dashboard() {
        return ResponseEntity.ok(ApiResponse.ok(
                "Manager dashboard retrieved successfully",
                managerDashboardService.getDashboard()
        ));
    }

    @GetMapping("/reports/appointments-per-day")
    @PreAuthorize("hasAuthority('" + Permissions.REPORT_READ + "')")
    public ResponseEntity<ApiResponse<List<AppointmentsPerDayResponse>>> appointmentsPerDay(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Appointments per day retrieved successfully",
                managerDashboardService.appointmentsPerDay(from, to)
        ));
    }

    @GetMapping("/reports/session-types")
    @PreAuthorize("hasAuthority('" + Permissions.REPORT_READ + "')")
    public ResponseEntity<ApiResponse<SessionTypesReportResponse>> sessionTypes(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Session types report retrieved successfully",
                managerDashboardService.sessionTypes(from, to)
        ));
    }

    @GetMapping("/reports/no-show-rate")
    @PreAuthorize("hasAuthority('" + Permissions.REPORT_READ + "')")
    public ResponseEntity<ApiResponse<NoShowRateResponse>> noShowRate(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "No-show rate retrieved successfully",
                managerDashboardService.noShowRate(from, to)
        ));
    }

    @GetMapping("/reports/revenue")
    @PreAuthorize("hasAuthority('" + Permissions.REPORT_READ + "')")
    public ResponseEntity<ApiResponse<List<RevenuePeriodResponse>>> revenue(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false, defaultValue = "day") String groupBy
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Revenue report retrieved successfully",
                managerDashboardService.revenue(from, to, groupBy)
        ));
    }

    @GetMapping("/reports/top-doctors")
    @PreAuthorize("hasAuthority('" + Permissions.REPORT_READ + "')")
    public ResponseEntity<ApiResponse<List<TopDoctorReportResponse>>> topDoctors(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Integer limit
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Top doctors retrieved successfully",
                managerDashboardService.topDoctors(from, to, limit)
        ));
    }

    @GetMapping("/reports/doctor-ratings")
    @PreAuthorize("hasAuthority('" + Permissions.REPORT_READ + "')")
    public ResponseEntity<ApiResponse<List<DoctorRatingReportResponse>>> doctorRatings(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Doctor ratings retrieved successfully",
                managerDashboardService.doctorRatings(from, to)
        ));
    }
}
