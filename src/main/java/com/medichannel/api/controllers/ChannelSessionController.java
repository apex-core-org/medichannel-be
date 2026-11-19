package com.medichannel.api.controllers;

import com.medichannel.api.common.http.ClientIpResolver;
import com.medichannel.api.dto.request.channelsession.CancelChannelSessionRequest;
import com.medichannel.api.dto.request.channelsession.CreateChannelSessionRequest;
import com.medichannel.api.dto.request.channelsession.DelayChannelSessionRequest;
import com.medichannel.api.dto.request.channelsession.UpdateChannelSessionRequest;
import com.medichannel.api.dto.response.ApiResponse;
import com.medichannel.api.dto.response.PageResponse;
import com.medichannel.api.dto.response.channelsession.ChannelSessionResponse;
import com.medichannel.api.security.UserPrincipal;
import com.medichannel.api.services.ChannelSessionService;
import jakarta.servlet.http.HttpServletRequest;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/sessions")
@RequiredArgsConstructor
public class ChannelSessionController {

    private final ChannelSessionService channelSessionService;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<ChannelSessionResponse>>> list(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) String sessionType,
            @RequestParam(required = false) Long doctorId,
            @RequestParam(required = false) Long specialisationId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) Integer offset
    ) {
        PageResponse<ChannelSessionResponse> data = channelSessionService.list(
                date, fromDate, toDate, sessionType, doctorId, specialisationId, status, limit, offset
        );
        return ResponseEntity.ok(ApiResponse.ok("OK", data));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ChannelSessionResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("OK", channelSessionService.getById(id)));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SESSION_MANAGE')")
    public ResponseEntity<ApiResponse<ChannelSessionResponse>> create(
            @Valid @RequestBody CreateChannelSessionRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        ChannelSessionResponse data = channelSessionService.create(request, principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Session created", data));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('SESSION_MANAGE')")
    public ResponseEntity<ApiResponse<ChannelSessionResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateChannelSessionRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Session updated", channelSessionService.update(id, request)));
    }

    @PostMapping("/{id}/delay")
    @PreAuthorize("hasAuthority('SESSION_MANAGE')")
    public ResponseEntity<ApiResponse<ChannelSessionResponse>> delay(
            @PathVariable Long id,
            @Valid @RequestBody DelayChannelSessionRequest request,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpRequest
    ) {
        ChannelSessionResponse data = channelSessionService.delay(
                id, request, principal, ClientIpResolver.resolve(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.ok("Session delayed", data));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('SESSION_MANAGE')")
    public ResponseEntity<ApiResponse<ChannelSessionResponse>> cancel(
            @PathVariable Long id,
            @Valid @RequestBody CancelChannelSessionRequest request,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpRequest
    ) {
        ChannelSessionResponse data = channelSessionService.cancel(
                id, request, principal, ClientIpResolver.resolve(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.ok("Session cancelled", data));
    }

    @PostMapping("/{id}/start")
    @PreAuthorize("hasAuthority('SESSION_RUN_QUEUE')")
    public ResponseEntity<ApiResponse<ChannelSessionResponse>> start(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Session started", channelSessionService.start(id, principal)));
    }

    @PostMapping("/{id}/end")
    @PreAuthorize("hasAuthority('SESSION_RUN_QUEUE')")
    public ResponseEntity<ApiResponse<ChannelSessionResponse>> end(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Session ended", channelSessionService.end(id, principal)));
    }
}
