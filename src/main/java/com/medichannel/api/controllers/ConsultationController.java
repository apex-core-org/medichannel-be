package com.medichannel.api.controllers;

import com.medichannel.api.common.http.ClientIpResolver;
import com.medichannel.api.dto.request.consultation.SendChatMessageRequest;
import com.medichannel.api.dto.request.consultation.UpdateConsultationRequest;
import com.medichannel.api.dto.response.ApiResponse;
import com.medichannel.api.dto.response.consultation.ChatMessageResponse;
import com.medichannel.api.dto.response.consultation.ConsultationResponse;
import com.medichannel.api.security.UserPrincipal;
import com.medichannel.api.services.ConsultationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/consultations")
@RequiredArgsConstructor
public class ConsultationController {

    private final ConsultationService consultationService;

    @GetMapping("/mine")
    @PreAuthorize("hasAuthority('CONSULTATION_READ')")
    public ResponseEntity<ApiResponse<List<ConsultationResponse>>> listMine(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok("OK", consultationService.listMineEnded(principal)));
    }

    @GetMapping("/mine/active")
    @PreAuthorize("hasAuthority('CONSULTATION_READ')")
    public ResponseEntity<ApiResponse<List<ConsultationResponse>>> listMineActive(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok("OK", consultationService.listMineActive(principal)));
    }

    @GetMapping("/by-appointment/{appointmentId}")
    @PreAuthorize("hasAuthority('CONSULTATION_READ')")
    public ResponseEntity<ApiResponse<ConsultationResponse>> getByAppointment(
            @PathVariable Long appointmentId,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "OK",
                consultationService.getByAppointmentId(
                        appointmentId, principal, ClientIpResolver.resolve(httpRequest)
                )
        ));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('CONSULTATION_READ')")
    public ResponseEntity<ApiResponse<ConsultationResponse>> getById(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "OK",
                consultationService.getById(id, principal, ClientIpResolver.resolve(httpRequest))
        ));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAuthority('CONSULTATION_WRITE')")
    public ResponseEntity<ApiResponse<ConsultationResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateConsultationRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Consultation updated",
                consultationService.updateNotes(id, request, principal)
        ));
    }

    @PostMapping("/{id}/end")
    @PreAuthorize("hasAuthority('CONSULTATION_WRITE')")
    public ResponseEntity<ApiResponse<ConsultationResponse>> end(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Consultation ended",
                consultationService.end(id, principal)
        ));
    }

    @GetMapping("/{id}/messages")
    @PreAuthorize("hasAuthority('CONSULTATION_READ')")
    public ResponseEntity<ApiResponse<List<ChatMessageResponse>>> listMessages(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok("OK", consultationService.listMessages(id, principal)));
    }

    @PostMapping("/{id}/messages")
    @PreAuthorize("hasAuthority('CONSULTATION_WRITE')")
    public ResponseEntity<ApiResponse<ChatMessageResponse>> sendMessage(
            @PathVariable Long id,
            @Valid @RequestBody SendChatMessageRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(
                        "Message sent",
                        consultationService.sendMessage(id, request, principal)
                ));
    }
}
