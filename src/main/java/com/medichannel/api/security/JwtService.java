package com.medichannel.api.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Collection;
import java.util.Date;
import java.util.List;

@Service
public class JwtService {

    private final SecretKey secretKey;
    private final long expiryMinutes;

    public JwtService(
            @Value("${medichannel.jwt.secret}") String secret,
            @Value("${medichannel.jwt.expiry-minutes}") long expiryMinutes
    ) {
        byte[] keyBytes;
        try {
            keyBytes = Base64.getDecoder().decode(secret);
        } catch (IllegalArgumentException ex) {
            keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        }
        if (keyBytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET must be at least 256 bits");
        }
        this.secretKey = Keys.hmacShaKeyFor(keyBytes);
        this.expiryMinutes = expiryMinutes;
    }

    public String generateToken(Long userId, String role, Collection<String> authorities, boolean mustChangePassword) {
        Instant now = Instant.now();
        Instant expiry = now.plusSeconds(expiryMinutes * 60);
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("role", role)
                .claim("authorities", List.copyOf(authorities))
                .claim("mustChangePassword", mustChangePassword)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(secretKey)
                .compact();
    }

    public UserPrincipal parseToken(String token) {
        Claims claims = parseClaims(token);
        Long userId = Long.valueOf(claims.getSubject());
        String role = claims.get("role", String.class);
        Boolean mustChangePassword = claims.get("mustChangePassword", Boolean.class);
        @SuppressWarnings("unchecked")
        List<String> authorities = claims.get("authorities", List.class);
        if (role == null) {
            throw new JwtException("JWT missing role claim");
        }
        return UserPrincipal.fromClaims(
                userId,
                role,
                Boolean.TRUE.equals(mustChangePassword),
                authorities == null ? List.of() : authorities
        );
    }

    public Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public long getExpiryMinutes() {
        return expiryMinutes;
    }
}
