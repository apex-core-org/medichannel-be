package com.medichannel.api.security;

import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        String secret = Base64.getEncoder().encodeToString("test-jwt-secret-key-at-least-32bytes!".getBytes());
        jwtService = new JwtService(secret, 60, 60);
    }

    @Test
    void generateAndParseToken() {
        String token = jwtService.generateToken(42L, "CUSTOMER", List.of("APPOINTMENT_BOOK", "PROFILE_MANAGE_OWN"), false);
        UserPrincipal principal = jwtService.parseToken(token);

        assertEquals(42L, principal.getId());
        assertEquals("CUSTOMER", principal.getRole());
        assertTrue(principal.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_CUSTOMER")));
        assertTrue(principal.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("APPOINTMENT_BOOK")));
    }

    @Test
    void generateAndParseWsToken() {
        String token = jwtService.generateWsToken(7L, "DOCTOR", List.of("SESSION_RUN_QUEUE"));
        UserPrincipal principal = jwtService.parseWsToken(token);

        assertEquals(7L, principal.getId());
        assertEquals("DOCTOR", principal.getRole());
        assertTrue(principal.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("SESSION_RUN_QUEUE")));
    }

    @Test
    void parseWsTokenRejectsSessionJwt() {
        String sessionToken = jwtService.generateToken(1L, "CUSTOMER", List.of(), false);
        assertThrows(JwtException.class, () -> jwtService.parseWsToken(sessionToken));
    }
}
