package com.aiworldengine.shared.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class JwtTokenService {
    private final SecretKey key;
    private final long expireSeconds;

    public JwtTokenService(@Value(value="${app.jwt.secret}") String secret, @Value(value="${app.jwt.expire-seconds}") long expireSeconds) {
        this.key = Keys.hmacShaKeyFor((byte[])secret.getBytes(StandardCharsets.UTF_8));
        this.expireSeconds = expireSeconds;
    }

    /** @param version of the account; a new password raises it, which makes older tokens useless */
    public String createToken(Long userId, String username, String role, int version) {
        Instant now = Instant.now();
        return Jwts.builder().claims(Map.of("uid", userId, "username", username, "role", role, "ver", version)).subject(String.valueOf(userId)).issuedAt(Date.from(now)).expiration(Date.from(now.plusSeconds(this.expireSeconds))).signWith((Key)this.key).compact();
    }

    public Claims parse(String token) {
        return (Claims)Jwts.parser().verifyWith(this.key).build().parseSignedClaims((CharSequence)token).getPayload();
    }

    public long getExpireSeconds() {
        return this.expireSeconds;
    }
}

