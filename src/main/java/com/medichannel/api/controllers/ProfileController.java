package com.medichannel.api.controllers;

import com.medichannel.api.common.http.ClientIpResolver;
import com.medichannel.api.dto.request.profile.UpdateProfileRequest;
import com.medichannel.api.dto.response.ApiResponse;
import com.medichannel.api.dto.response.profile.ProfileResponse;
import com.medichannel.api.security.UserPrincipal;
import com.medichannel.api.services.ProfileService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;

    @GetMapping
    @PreAuthorize("hasAuthority('PROFILE_READ')")
    public ResponseEntity<ApiResponse<ProfileResponse>> getOwnProfile(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        ProfileResponse data = profileService.getOwnProfile(principal);
        return ResponseEntity.ok(ApiResponse.ok("OK", data));
    }

    @PutMapping
    @PreAuthorize("hasAuthority('PROFILE_UPDATE')")
    public ResponseEntity<ApiResponse<ProfileResponse>> updateOwnProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody UpdateProfileRequest request,
            HttpServletRequest httpRequest
    ) {
        ProfileResponse data = profileService.updateOwnProfile(
                principal,
                request,
                ClientIpResolver.resolve(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.ok("Profile updated", data));
    }
}
