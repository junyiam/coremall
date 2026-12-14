package com.juny.coremall.auth.service;


import com.juny.coremall.auth.dto.reponse.AdminLoginResponse;
import com.juny.coremall.auth.dto.request.LoginRequest;
import com.juny.coremall.auth.exception.AuthErrorCode;
import com.juny.coremall.auth.jwt.JwtTokenProvider;
import com.juny.coremall.auth.persistence.po.AdminUserPO;
import com.juny.coremall.auth.repository.AdminUserRepository;
import com.juny.coremall.comm.auth.AuthConstants;
import com.juny.coremall.comm.exception.BizException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/13
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminAuthService {

    private final AdminUserRepository adminUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final LoginAttemptService attemptService;
    private final AdminLoginLogRecorder logRecorder;

    public AdminLoginResponse login(LoginRequest request, String clientIp, String userAgent) {
        AdminUserPO user = adminUserRepository.findByUsername(request.username()).orElse(null);

        if (user == null) {
            logRecorder.failure(null, request.username(),
                    "USER_NOT_FOUND", clientIp, userAgent);
            log.warn("admin login failed, username not found: {}", request.username());
            throw new BizException(AuthErrorCode.LOGIN_FAILED);
        }

        if (user.getStatus() == 0) {
            logRecorder.failure(user.getId(), user.getUsername(),
                    "ACCOUNT_DISABLED", clientIp, userAgent);
            throw new BizException(AuthErrorCode.ACCOUNT_DISABLED);
        }

        if (attemptService.isLocked(user)) {
            logRecorder.failure(user.getId(), user.getUsername(),
                    "ACCOUNT_LOCKED", clientIp, userAgent);
            throw new BizException(AuthErrorCode.ACCOUNT_LOCKED);
        }

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            attemptService.recordFailure(user);
            logRecorder.failure(user.getId(), user.getUsername(),
                    "WRONG_PASSWORD", clientIp, userAgent);
            log.warn("admin login failed, wrong password: {}", request.username());
            throw new BizException(AuthErrorCode.LOGIN_FAILED);
        }

        attemptService.recordSuccess(user);
        adminUserRepository.updateLastLogin(user.getId(), clientIp);

        List<String> permissions = adminUserRepository.findPermissions(user.getId());
        String token = tokenProvider.generate(user.getId(), user.getUsername(), permissions);

        logRecorder.success(user.getId(), user.getUsername(), clientIp, userAgent);
        log.info("admin login success, userId={}, username={}", user.getId(), user.getUsername());

        return new AdminLoginResponse(token, AuthConstants.TOKEN_TYPE_BEARER,
                tokenProvider.getExpiresInSeconds(),
                user.getId(), user.getUsername(), user.getRealName(), permissions);
    }
}
