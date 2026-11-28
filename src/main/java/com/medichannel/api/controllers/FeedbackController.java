package com.medichannel.api.controllers;

import com.medichannel.api.dto.request.feedback.CreateFeedbackRequest;
import com.medichannel.api.dto.request.feedback.UpdateFeedbackStatusRequest;
import com.medichannel.api.dto.response.ApiResponse;
import com.medichannel.api.dto.response.PageResponse;
import com.medichannel.api.dto.response.feedback.FeedbackResponse;
import com.medichannel.api.dto.response.feedback.PublicFeedbackResponse;
import com.medichannel.api.security.UserPrincipal;
import com.medichannel.api.services.FeedbackService;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/feedback")
@RequiredArgsConstructor
public class FeedbackController {

    private final FeedbackService feedbackService;

    @GetMapping("/public")
    public ResponseEntity<ApiResponse<List<PublicFeedbackResponse>>> listPublic() {
        List<PublicFeedbackResponse> data = feedbackService.listPublic();
        return ResponseEntity.ok(ApiResponse.ok("Approved feedback retrieved successfully", data));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('CONTENT_WRITE')")
    public ResponseEntity<ApiResponse<FeedbackResponse>> create(
            @Valid @RequestBody CreateFeedbackRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Feedback submitted", feedbackService.create(request, principal)));
    }

    @GetMapping("/mine")
    @PreAuthorize("hasAuthority('CONTENT_WRITE') or hasAuthority('CONTENT_READ') or hasAuthority('PROFILE_READ')")
    public ResponseEntity<ApiResponse<List<FeedbackResponse>>> listMine(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok("OK", feedbackService.listMine(principal)));
    }

    @GetMapping("/received")
    @PreAuthorize("hasAuthority('CONSULTATION_READ') or hasAuthority('CONTENT_READ')")
    public ResponseEntity<ApiResponse<List<FeedbackResponse>>> listReceived(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok("OK", feedbackService.listReceived(principal)));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('CONTENT_READ')")
    public ResponseEntity<ApiResponse<PageResponse<FeedbackResponse>>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long doctorId,
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) Integer offset
    ) {
        PageResponse<FeedbackResponse> data = feedbackService.list(status, doctorId, limit, offset);
        return ResponseEntity.ok(ApiResponse.ok("Feedback retrieved successfully", data));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('CONTENT_UPDATE')")
    public ResponseEntity<ApiResponse<FeedbackResponse>> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateFeedbackStatusRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        FeedbackResponse data = feedbackService.updateStatus(id, request, principal);
        return ResponseEntity.ok(ApiResponse.ok("Feedback status updated successfully", data));
    }
}
