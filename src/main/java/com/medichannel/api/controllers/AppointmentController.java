package com.medichannel.api.controllers;

import com.medichannel.api.dto.request.appointment.BookAppointmentRequest;
import com.medichannel.api.dto.request.appointment.CancelAppointmentRequest;
import com.medichannel.api.dto.request.appointment.RecordPaymentRequest;
import com.medichannel.api.dto.request.appointment.WalkInBookRequest;
import com.medichannel.api.dto.response.ApiResponse;
import com.medichannel.api.dto.response.PageResponse;
import com.medichannel.api.dto.response.appointment.AppointmentResponse;
import com.medichannel.api.security.UserPrincipal;
import com.medichannel.api.services.AppointmentService;
import com.medichannel.api.services.ConsultationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/appointments")
@RequiredArgsConstructor
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final ConsultationService consultationService;

    @PostMapping
    @PreAuthorize("hasAuthority('APPOINTMENT_WRITE')")
    public ResponseEntity<ApiResponse<AppointmentResponse>> book(
            @Valid @RequestBody BookAppointmentRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        AppointmentResponse data = appointmentService.book(request, principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Appointment booked", data));
    }

    @PostMapping("/walk-in")
    @PreAuthorize("hasAuthority('RECEPTION_WRITE')")
    public ResponseEntity<ApiResponse<AppointmentResponse>> walkIn(
            @Valid @RequestBody WalkInBookRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        AppointmentResponse data = appointmentService.walkIn(request, principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Walk-in appointment booked", data));
    }

    @GetMapping("/mine")
    @PreAuthorize("hasAuthority('APPOINTMENT_READ')")
    public ResponseEntity<ApiResponse<PageResponse<AppointmentResponse>>> listMine(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String paymentStatus,
            @RequestParam(required = false) Long sessionId,
            @RequestParam(required = false) String bookingReference,
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) Integer offset
    ) {
        PageResponse<AppointmentResponse> data = appointmentService.listMine(
                principal, date, fromDate, toDate, status, paymentStatus, sessionId, bookingReference, limit, offset
        );
        return ResponseEntity.ok(ApiResponse.ok("OK", data));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('RECEPTION_READ')")
    public ResponseEntity<ApiResponse<PageResponse<AppointmentResponse>>> searchAll(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String paymentStatus,
            @RequestParam(required = false) Long sessionId,
            @RequestParam(required = false) String bookingReference,
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) Integer offset
    ) {
        PageResponse<AppointmentResponse> data = appointmentService.searchAll(
                date, fromDate, toDate, status, paymentStatus, sessionId, bookingReference, limit, offset
        );
        return ResponseEntity.ok(ApiResponse.ok("OK", data));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<AppointmentResponse>> getById(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok("OK", appointmentService.getById(id, principal)));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('APPOINTMENT_UPDATE')")
    public ResponseEntity<ApiResponse<AppointmentResponse>> cancel(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) CancelAppointmentRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        CancelAppointmentRequest body = request == null ? new CancelAppointmentRequest() : request;
        return ResponseEntity.ok(ApiResponse.ok(
                "Appointment cancelled",
                appointmentService.cancel(id, body, principal)
        ));
    }

    @PostMapping("/{id}/call")
    @PreAuthorize("hasAuthority('QUEUE_WRITE')")
    public ResponseEntity<ApiResponse<AppointmentResponse>> call(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Patient called",
                consultationService.call(id, principal)
        ));
    }

    @PostMapping("/{id}/no-show")
    @PreAuthorize("hasAuthority('QUEUE_WRITE')")
    public ResponseEntity<ApiResponse<AppointmentResponse>> markNoShow(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Marked as no-show",
                consultationService.markNoShow(id, principal)
        ));
    }

    @PostMapping("/{id}/check-in")
    @PreAuthorize("hasAuthority('RECEPTION_READ')")
    public ResponseEntity<ApiResponse<AppointmentResponse>> checkIn(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Patient checked in", appointmentService.checkIn(id)));
    }

    @PostMapping("/{id}/payment")
    @PreAuthorize("hasAuthority('RECEPTION_UPDATE')")
    public ResponseEntity<ApiResponse<AppointmentResponse>> recordPayment(
            @PathVariable Long id,
            @Valid @RequestBody RecordPaymentRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Payment updated",
                appointmentService.recordPayment(id, request)
        ));
    }
}
