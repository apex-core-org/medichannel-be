package com.medichannel.api.controllers;

import com.medichannel.api.dto.response.ApiResponse;
import com.medichannel.api.dto.response.NotificationResponse;
import com.medichannel.api.security.UserPrincipal;
import com.medichannel.api.services.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    @PreAuthorize("hasAuthority('NOTIFICATION_VIEW_OWN')")
    public ResponseEntity<ApiResponse<List<NotificationResponse>>> list(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        List<NotificationResponse> data = notificationService.listOwn(principal);
        return ResponseEntity.ok(ApiResponse.ok("OK", data));
    }

    @PatchMapping("/{id}/read")
    @PreAuthorize("hasAuthority('NOTIFICATION_VIEW_OWN')")
    public ResponseEntity<ApiResponse<NotificationResponse>> markRead(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        NotificationResponse data = notificationService.markRead(principal, id);
        return ResponseEntity.ok(ApiResponse.ok("Marked as read", data));
    }
}
