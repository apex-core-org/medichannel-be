package com.medichannel.api.security.crypto;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AesGcmServiceTest {

    private AesGcmService aesGcmService;

    @BeforeEach
    void setUp() {
        String key = Base64.getEncoder().encodeToString("test-aes-256-gcm-key-32bytes!!!!".getBytes());
        aesGcmService = new AesGcmService(key);
    }

    @Test
    void encryptDecryptRoundTrip() {
        String plaintext = "patient@example.com";
        String cipher = aesGcmService.encrypt(plaintext);
        assertEquals(plaintext, aesGcmService.decrypt(cipher));
    }

    @Test
    void encryptProducesDifferentCiphertextEachTime() {
        String plaintext = "same-value";
        assertNotEquals(aesGcmService.encrypt(plaintext), aesGcmService.encrypt(plaintext));
    }

    @Test
    void tamperedCiphertextFails() {
        String cipher = aesGcmService.encrypt("secret");
        byte[] bytes = Base64.getDecoder().decode(cipher);
        bytes[bytes.length - 1] ^= 0x01;
        String tampered = Base64.getEncoder().encodeToString(bytes);
        assertThrows(IllegalStateException.class, () -> aesGcmService.decrypt(tampered));
    }
}
