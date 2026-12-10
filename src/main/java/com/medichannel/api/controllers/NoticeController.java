package com.medichannel.api.controllers;

import com.medichannel.api.dto.request.notice.CreateNoticeRequest;
import com.medichannel.api.dto.request.notice.UpdateNoticeRequest;
import com.medichannel.api.dto.request.notice.UpdateNoticeStatusRequest;
import com.medichannel.api.dto.response.ApiResponse;
import com.medichannel.api.dto.response.PageResponse;
import com.medichannel.api.dto.response.notice.NoticeResponse;
import com.medichannel.api.security.UserPrincipal;
import com.medichannel.api.services.NoticeService;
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

@RestController
@RequestMapping("/api/notices")
@RequiredArgsConstructor
public class NoticeController {

    private final NoticeService noticeService;

    @GetMapping("/public")
    public ResponseEntity<ApiResponse<List<NoticeResponse>>> listPublic() {
        List<NoticeResponse> data = noticeService.listPublic();
        return ResponseEntity.ok(ApiResponse.ok("Published notices retrieved successfully", data));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('CONTENT_READ')")
    public ResponseEntity<ApiResponse<PageResponse<NoticeResponse>>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) Integer offset
    ) {
        PageResponse<NoticeResponse> data = noticeService.list(status, limit, offset);
        return ResponseEntity.ok(ApiResponse.ok("Notices retrieved successfully", data));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('CONTENT_READ')")
    public ResponseEntity<ApiResponse<NoticeResponse>> getById(@PathVariable Long id) {
        NoticeResponse data = noticeService.getById(id);
        return ResponseEntity.ok(ApiResponse.ok("Notice retrieved successfully", data));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('CONTENT_WRITE') and hasRole('MANAGER')")
    public ResponseEntity<ApiResponse<NoticeResponse>> create(
            @Valid @RequestBody CreateNoticeRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        NoticeResponse data = noticeService.create(request, principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Notice created successfully", data));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('CONTENT_UPDATE')")
    public ResponseEntity<ApiResponse<NoticeResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateNoticeRequest request
    ) {
        NoticeResponse data = noticeService.update(id, request);
        return ResponseEntity.ok(ApiResponse.ok("Notice updated successfully", data));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('CONTENT_UPDATE')")
    public ResponseEntity<ApiResponse<NoticeResponse>> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateNoticeStatusRequest request
    ) {
        NoticeResponse data = noticeService.updateStatus(id, request);
        return ResponseEntity.ok(ApiResponse.ok("Notice status updated successfully", data));
    }
}
