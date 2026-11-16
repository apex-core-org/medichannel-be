package com.medichannel.api.controllers;

import com.medichannel.api.dto.request.LoginRequest;
import com.medichannel.api.dto.request.RegisterRequest;
import com.medichannel.api.dto.response.ApiResponse;
import com.medichannel.api.dto.response.AuthResponse;
import com.medichannel.api.dto.response.UserSummaryResponse;
import com.medichannel.api.security.JwtCookieService;
import com.medichannel.api.security.UserPrincipal;
import com.medichannel.api.services.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Auth", description = "Registration, login and current user")
public class AuthController {

    private final AuthService authService;
    private final JwtCookieService jwtCookieService;

    @PostMapping("/register")
    @Operation(summary = "Register a customer (patient) account")
    public ResponseEntity<ApiResponse<UserSummaryResponse>> register(@Valid @RequestBody RegisterRequest request) {
        UserSummaryResponse data = authService.registerCustomer(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Registration successful", data));
    }

    @PostMapping("/login")
    @Operation(summary = "Login and receive JWT (body + HttpOnly cookie)")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse data = authService.login(request);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, jwtCookieService.createAccessTokenCookie(data.getToken()).toString())
                .body(ApiResponse.ok("Login successful", data));
    }

    @PostMapping("/logout")
    @Operation(summary = "Clear the access_token cookie")
    public ResponseEntity<ApiResponse<Void>> logout() {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, jwtCookieService.clearAccessTokenCookie().toString())
                .body(ApiResponse.ok("Logged out", null));
    }

    @GetMapping("/me")
    @Operation(summary = "Current authenticated user")
    public ResponseEntity<ApiResponse<UserSummaryResponse>> me(@AuthenticationPrincipal UserPrincipal principal) {
        UserSummaryResponse data = authService.me(principal);
        return ResponseEntity.ok(ApiResponse.ok("OK", data));
    }
}
