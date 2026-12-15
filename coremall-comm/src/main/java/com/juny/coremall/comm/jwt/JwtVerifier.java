package com.juny.coremall.comm.jwt;


import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

/**
 * JWT 验签与解析（HS256）。
 * <p>
 * 纯组件；签名无效、issuer 不匹配、token 过期时抛 {@code JwtException}。
 * Created by jun.Y on 2026/12/14
 */
public class JwtVerifier {

    private final SecretKey key;
    private final String expectedIssuer;

    public JwtVerifier(String secret, String expectedIssuer) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "JWT secret must be at least 32 bytes for HS256");
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expectedIssuer = expectedIssuer;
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
