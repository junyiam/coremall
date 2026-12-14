package com.juny.coremall.bff.admin.security;


import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

/**
 *
 * Created by jun.Y on 2026/12/14
 */
@Component
public class JwtVerifier {

    private final SecretKey key;
    private final String expectedIssuer;

    public JwtVerifier(
            @Value("${coremall.auth.jwt-secret}") String secret,
            @Value("${coremall.auth.jwt-issuer:mall-auth}") String issuer) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "JWT secret must be at least 32 bytes for HS256");
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expectedIssuer = issuer;
    }

    /**
     * 验签并解析 claims。
     * 签名无效、issuer 不匹配、token 过期时抛 JwtException。
     */
    public Claims verify(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .requireIssuer(expectedIssuer)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
