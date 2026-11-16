package com.medichannel.api.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class JwtCookieService {

    private final String cookieName;
    private final boolean secure;
    private final String sameSite;
    private final long expiryMinutes;

    public JwtCookieService(
            @Value("${medichannel.jwt.cookie-name}") String cookieName,
            @Value("${medichannel.jwt.cookie-secure}") boolean secure,
            @Value("${medichannel.jwt.cookie-same-site}") String sameSite,
            @Value("${medichannel.jwt.expiry-minutes}") long expiryMinutes
    ) {
        this.cookieName = cookieName;
        this.secure = secure;
        this.sameSite = sameSite;
        this.expiryMinutes = expiryMinutes;
    }

    public ResponseCookie createAccessTokenCookie(String token) {
        return ResponseCookie.from(cookieName, token)
                .httpOnly(true)
                .secure(secure)
                .path("/")
                .maxAge(Duration.ofMinutes(expiryMinutes))
                .sameSite(sameSite)
                .build();
    }

    public ResponseCookie clearAccessTokenCookie() {
        return ResponseCookie.from(cookieName, "")
                .httpOnly(true)
                .secure(secure)
                .path("/")
                .maxAge(Duration.ZERO)
                .sameSite(sameSite)
                .build();
    }

    public String getCookieName() {
        return cookieName;
    }
}
