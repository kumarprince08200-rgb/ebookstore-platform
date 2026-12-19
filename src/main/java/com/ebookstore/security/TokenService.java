package com.ebookstore.security;

import com.ebookstore.exception.ApiException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Minimal HMAC-SHA256 signed bearer token: base64url("userId.expiryEpochSec") + "." + base64url(signature). */
@Component
public class TokenService {
    private final byte[] secret;
    private final long ttlSeconds;

    public TokenService(@Value("${app.security.token-secret}") String secret,
                        @Value("${app.security.token-ttl-seconds:86400}") long ttlSeconds) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.ttlSeconds = ttlSeconds;
    }

    public String issue(Long userId) {
        String payload = userId + "." + (Instant.now().getEpochSecond() + ttlSeconds);
        Base64.Encoder enc = Base64.getUrlEncoder().withoutPadding();
        return enc.encodeToString(payload.getBytes(StandardCharsets.UTF_8)) + "." + enc.encodeToString(sign(payload));
    }

    /** @return the user id, or throws 401 if the token is malformed, tampered with or expired. */
    public Long verify(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 2) throw new IllegalArgumentException();
            String payload = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
            byte[] sig = Base64.getUrlDecoder().decode(parts[1]);
            if (!MessageDigest.isEqual(sig, sign(payload))) throw new IllegalArgumentException();
            String[] p = payload.split("\\.");
            if (Long.parseLong(p[1]) < Instant.now().getEpochSecond()) throw new IllegalArgumentException();
            return Long.parseLong(p[0]);
        } catch (RuntimeException e) {
            throw ApiException.unauthorized("Invalid or expired token");
        }
    }

    private byte[] sign(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
