package com.juny.coremall.comm.autoconfigure;

import com.juny.coremall.comm.jwt.JwtTokenProvider;
import com.juny.coremall.comm.jwt.JwtVerifier;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * JWT 公共自动配置。
 * <p>
 * 仅当应用声明了 {@code coremall.auth.jwt-secret} 时才生效，
 * 避免给不需要 JWT 的服务（如 product-provider）强行注入。
 * <ul>
 *   <li>验签方只需要 {@link JwtVerifier}；</li>
 *   <li>签发方（coremall-auth）额外获得 {@link JwtTokenProvider}，
 *       通过 {@code coremall.auth.jwt.enabled=true} 显式开启。</li>
 * </ul>
 * Created by jun.Y on 2026/12/15
 */
@AutoConfiguration
@EnableConfigurationProperties(JwtProperties.class)
@ConditionalOnProperty(prefix = "coremall.auth", name = "jwt-secret")
public class JwtAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public JwtVerifier jwtVerifier(JwtProperties properties) {
        return new JwtVerifier(properties.getJwtSecret(), properties.getJwtIssuer());
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(prefix = "coremall.auth", name = "jwt.enabled", havingValue = "true")
    public JwtTokenProvider jwtTokenProvider(JwtProperties properties) {
        return new JwtTokenProvider(properties.getJwtSecret(),
                properties.getJwtIssuer(),
                properties.getJwtExpirationMinutes());
    }
}
