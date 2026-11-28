package com.medichannel.api.controllers;

import com.medichannel.api.common.http.ClientIpResolver;
import com.medichannel.api.dto.request.ChangePasswordRequest;
import com.medichannel.api.dto.request.LoginRequest;
import com.medichannel.api.dto.request.RegisterRequest;
import com.medichannel.api.dto.response.ApiResponse;
import com.medichannel.api.dto.response.AuthResponse;
import com.medichannel.api.dto.response.UserSummaryResponse;
import com.medichannel.api.dto.response.WsTokenResponse;
import com.medichannel.api.security.JwtCookieService;
import com.medichannel.api.security.JwtService;
import com.medichannel.api.security.UserPrincipal;
import com.medichannel.api.services.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final JwtCookieService jwtCookieService;
    private final JwtService jwtService;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserSummaryResponse>> register(@Valid @RequestBody RegisterRequest request) {
        UserSummaryResponse data = authService.registerCustomer(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Registration successful", data));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest
    ) {
        AuthResponse data = authService.login(request, ClientIpResolver.resolve(httpRequest));
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, jwtCookieService.createAccessTokenCookie(data.getToken()).toString())
                .body(ApiResponse.ok("Login successful", data));
    }

    @PostMapping("/change-password")
    public ResponseEntity<ApiResponse<AuthResponse>> changePassword(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ChangePasswordRequest request,
            HttpServletRequest httpRequest
    ) {
        AuthResponse data = authService.changePassword(
                principal, request, ClientIpResolver.resolve(httpRequest)
        );
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, jwtCookieService.createAccessTokenCookie(data.getToken()).toString())
                .body(ApiResponse.ok("Password changed successfully", data));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout() {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, jwtCookieService.clearAccessTokenCookie().toString())
                .body(ApiResponse.ok("Logged out", null));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserSummaryResponse>> me(@AuthenticationPrincipal UserPrincipal principal) {
        UserSummaryResponse data = authService.me(principal);
        return ResponseEntity.ok(ApiResponse.ok("OK", data));
    }

    @PostMapping("/ws-token")
    public ResponseEntity<ApiResponse<WsTokenResponse>> wsToken(@AuthenticationPrincipal UserPrincipal principal) {
        List<String> authorities = principal.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(code -> !code.startsWith("ROLE_"))
                .toList();
        String token = jwtService.generateWsToken(principal.getId(), principal.getRole(), authorities);
        WsTokenResponse data = WsTokenResponse.builder()
                .token(token)
                .expiresInSeconds(jwtService.getWsExpirySeconds())
                .build();
        return ResponseEntity.ok(ApiResponse.ok("OK", data));
    }
}
