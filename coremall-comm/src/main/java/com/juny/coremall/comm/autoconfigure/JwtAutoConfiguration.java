package com.juny.coremall.comm.autoconfigure;

import com.juny.coremall.comm.jwt.JwtProperties;
import com.juny.coremall.comm.jwt.JwtTokenProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * JWT 自动配置。
 * 只有配置了 coremall.auth.jwt-secret 的服务才会注册 JwtTokenProvider
 * （该类同时提供签发与验签）。没有 JWT 需求的服务（如纯 Dubbo 的
 * coremall-product-provider）不配置密钥，不会加载。
 * created by jun.Y on 2026/12/15
 */
@AutoConfiguration
@EnableConfigurationProperties(JwtProperties.class)
@ConditionalOnProperty(prefix = "coremall.auth", name = "jwt-secret")
public class JwtAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public JwtTokenProvider jwtTokenProvider(JwtProperties properties) {
        return new JwtTokenProvider(properties);
    }
}
