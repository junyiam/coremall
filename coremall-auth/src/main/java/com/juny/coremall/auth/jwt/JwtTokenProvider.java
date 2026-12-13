package com.juny.coremall.auth.jwt;


import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * JWT 签发
 * Created by jun.Y on 2026/12/13
 */
@Component
public class JwtTokenProvider {

    public static final String USER_TYPE_ADMIN = "ADMIN";

    private final SecretKey key;
    private final String issuer;
    private final Duration ttl;

    public JwtTokenProvider(
            @Value("${coremall.auth.jwt-secret}") String secret,
            @Value("${coremall.auth.jwt-issuer:auth-service}") String issuer,
            @Value("${coremall.auth.jwt-expiration-minutes:120}") long expirationMinutes
    ) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "JWT secret must be at least 32 bytes for HS256"
            );
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.issuer = issuer;
        this.ttl = Duration.ofMinutes(expirationMinutes);
    }

    public String generate(Long adminId, String userName, List<String> permissions) {
        Instant now = Instant.now();
        return Jwts.builder()
                .issuer(issuer)
                .subject(String.valueOf(adminId))
                .claims(Map.of(
                        "userId", adminId,
                        "userName", userName,
                        "permissions", permissions))
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(ttl)))
                .signWith(key)
                .compact();
    }

    public long getExpiresInSeconds() {
        return ttl.toSeconds();
    }
}
