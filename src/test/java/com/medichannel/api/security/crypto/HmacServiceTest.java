package com.medichannel.api.security.crypto;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class HmacServiceTest {

    private HmacService hmacService;

    @BeforeEach
    void setUp() {
        hmacService = new HmacService("test-hmac-key");
    }

    @Test
    void emailHashIsNormalisedAndStable() {
        String a = hmacService.hashEmail("  Patient@Example.COM ");
        String b = hmacService.hashEmail("patient@example.com");
        assertEquals(a, b);
        assertEquals(64, a.length());
    }

    @Test
    void nicHashIsNormalisedAndStable() {
        String a = hmacService.hashNic("123456789v");
        String b = hmacService.hashNic("123456789V");
        assertEquals(a, b);
    }

    @Test
    void differentInputsProduceDifferentHashes() {
        assertNotEquals(hmacService.hashEmail("a@example.com"), hmacService.hashEmail("b@example.com"));
    }
}
