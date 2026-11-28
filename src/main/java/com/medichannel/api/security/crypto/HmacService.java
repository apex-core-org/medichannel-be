package com.medichannel.api.security.crypto;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.HexFormat;

@Service
public class HmacService {

    private static final String ALGORITHM = "HmacSHA256";

    private final byte[] keyBytes;

    public HmacService(@Value("${medichannel.crypto.hmac-key}") String hmacKey) {
        if (hmacKey == null || hmacKey.isBlank()) {
            throw new IllegalStateException("HMAC_KEY must not be blank");
        }
        this.keyBytes = hmacKey.getBytes(StandardCharsets.UTF_8);
    }

    public String hashEmail(String email) {
        if (email == null) {
            throw new IllegalArgumentException("email must not be null");
        }
        return hash(email.trim().toLowerCase());
    }

    public String hashNic(String nic) {
        if (nic == null) {
            throw new IllegalArgumentException("nic must not be null");
        }
        return hash(nic.trim().toUpperCase());
    }

    public String hashPhone(String phone) {
        if (phone == null) {
            throw new IllegalArgumentException("phone must not be null");
        }
        return hash(phone.trim());
    }

    public String hash(String normalisedValue) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(keyBytes, ALGORITHM));
            byte[] digest = mac.doFinal(normalisedValue.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("HMAC hashing failed", ex);
        }
    }
}
