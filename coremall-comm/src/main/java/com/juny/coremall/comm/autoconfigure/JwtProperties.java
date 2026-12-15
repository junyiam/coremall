package com.juny.coremall.comm.autoconfigure;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * JWT 公共配置，属性前缀 {@code coremall.auth}。
 * 签发方（coremall-auth）与验签方（各 BFF）必须使用完全相同的 secret 与 issuer。
 * Created by jun.Y on 2026/12/15
 */
@ConfigurationProperties(prefix = "coremall.auth")
public class JwtProperties {

    /**
     * HS256 签名密钥，至少 32 字节；生产环境经环境变量 JWT_SECRET 注入。
     */
    private String jwtSecret;

    /**
     * 签发者，签发与验签必须一致，统一为 mall-auth。
     */
    private String jwtIssuer = "mall-auth";

    /**
     * token 有效期（分钟），仅签发侧使用。
     */
    private long jwtExpirationMinutes = 120;

    public String getJwtSecret() {
        return jwtSecret;
    }

    public void setJwtSecret(String jwtSecret) {
        this.jwtSecret = jwtSecret;
    }

    public String getJwtIssuer() {
        return jwtIssuer;
    }

    public void setJwtIssuer(String jwtIssuer) {
        this.jwtIssuer = jwtIssuer;
    }

    public long getJwtExpirationMinutes() {
        return jwtExpirationMinutes;
    }

    public void setJwtExpirationMinutes(long jwtExpirationMinutes) {
        this.jwtExpirationMinutes = jwtExpirationMinutes;
    }
}
