package com.juny.coremall.bff.admin.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * 安全配置。
 *
 * <p>当前 JWT/RBAC 体系尚未落地：{@code JwtUser}、{@code CurrentUserResolver} 骨架已就位，
 * 但还缺少 JwtAuthenticationFilter 与完整认证链。在过滤器实现前，本配置负责：
 * <ol>
 *   <li>关闭默认的随机密码登录与表单/CSRF，采用无状态（STATELESS）会话，为 JWT 架构打底；</li>
 *   <li>永久放行健康检查端点，保证容器/K8s 探针可用；</li>
 *   <li>TODO: 业务接口暂为 permitAll 以便联调；待 JwtAuthenticationFilter 落地后，
 *       将 {@code anyRequest()} 收紧为 {@code authenticated()} 并把过滤器加入过滤链。</li>
 * </ol>
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                // 纯后端无状态 API，不使用表单登录与 HTTP Basic
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // 探针与自定义健康检查永久放行
                        .requestMatchers("/actuator/health", "/actuator/info", "/health").permitAll()
                        // TODO JWT 过滤器落地前临时全放行；落地后改为 .anyRequest().authenticated()
                        .anyRequest().permitAll());
        return http.build();
    }
}
