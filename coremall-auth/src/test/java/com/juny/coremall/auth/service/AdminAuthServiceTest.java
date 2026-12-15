package com.juny.coremall.auth.service;

import com.juny.coremall.auth.dto.reponse.AdminLoginResponse;
import com.juny.coremall.auth.dto.request.LoginRequest;
import com.juny.coremall.auth.exception.AuthErrorCode;
import com.juny.coremall.auth.persistence.po.AdminUserPO;
import com.juny.coremall.auth.repository.AdminUserRepository;
import com.juny.coremall.comm.exception.BizException;
import com.juny.coremall.comm.jwt.JwtTokenProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Admin login use-case unit tests.
 * Created by jun.Y on 2026/12/13
 */
@ExtendWith(MockitoExtension.class)
class AdminAuthServiceTest {

    @Mock
    private AdminUserRepository adminUserRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtTokenProvider tokenProvider;
    @Mock
    private LoginAttemptService attemptService;
    @Mock
    private AdminLoginLogRecorder logRecorder;

    @InjectMocks
    private AdminAuthService adminAuthService;

    private final LoginRequest request = new LoginRequest("admin", "admin123");

    @Test
    void unknownUserRaisesLoginFailedAndWritesFailureLog() {
        when(adminUserRepository.findByUsername("admin")).thenReturn(Optional.empty());

        BizException ex = assertThrows(BizException.class,
                () -> adminAuthService.login(request, "127.0.0.1", "junit"));
        assertEquals(AuthErrorCode.LOGIN_FAILED, ex.getErrorCode());
        verify(logRecorder).failure(eq(null), eq("admin"), eq("USER_NOT_FOUND"),
                eq("127.0.0.1"), eq("junit"));
        verify(adminUserRepository, never()).updateLastLogin(any(), any());
    }

    @Test
    void disabledAccountRaisesDisabledError() {
        when(adminUserRepository.findByUsername("admin")).thenReturn(Optional.of(disabledUser()));

        BizException ex = assertThrows(BizException.class,
                () -> adminAuthService.login(request, "127.0.0.1", "junit"));
        assertEquals(AuthErrorCode.ACCOUNT_DISABLED, ex.getErrorCode());
        verify(logRecorder).failure(any(), eq("admin"), eq("ACCOUNT_DISABLED"), any(), any());
    }

    @Test
    void lockedAccountRaisesLockedError() {
        AdminUserPO user = activeUser();
        when(adminUserRepository.findByUsername("admin")).thenReturn(Optional.of(user));
        when(attemptService.isLocked(user)).thenReturn(true);

        BizException ex = assertThrows(BizException.class,
                () -> adminAuthService.login(request, "127.0.0.1", "junit"));
        assertEquals(AuthErrorCode.ACCOUNT_LOCKED, ex.getErrorCode());
        verify(logRecorder).failure(any(), eq("admin"), eq("ACCOUNT_LOCKED"), any(), any());
    }

    @Test
    void wrongPasswordRaisesLoginFailedAndRecordsAttempt() {
        AdminUserPO user = activeUser();
        when(adminUserRepository.findByUsername("admin")).thenReturn(Optional.of(user));
        when(attemptService.isLocked(user)).thenReturn(false);
        when(passwordEncoder.matches("admin123", user.getPassword())).thenReturn(false);

        BizException ex = assertThrows(BizException.class,
                () -> adminAuthService.login(request, "127.0.0.1", "junit"));
        assertEquals(AuthErrorCode.LOGIN_FAILED, ex.getErrorCode());
        verify(attemptService).recordFailure(user);
        verify(logRecorder).failure(any(), eq("admin"), eq("WRONG_PASSWORD"), any(), any());
        verify(tokenProvider, never()).generate(any(), any(), any());
    }

    @Test
    void validCredentialsReturnTokenWithPermissions() {
        AdminUserPO user = activeUser();
        List<String> permissions = List.of("product:CREATE", "product:VIEW");
        when(adminUserRepository.findByUsername("admin")).thenReturn(Optional.of(user));
        when(attemptService.isLocked(user)).thenReturn(false);
        when(passwordEncoder.matches("admin123", user.getPassword())).thenReturn(true);
        when(adminUserRepository.findPermissions(user.getId())).thenReturn(permissions);
        when(tokenProvider.generate(user.getId(), "admin", permissions)).thenReturn("signed-jwt");
        when(tokenProvider.getExpiresInSeconds()).thenReturn(7200L);

        AdminLoginResponse response = adminAuthService.login(request, "127.0.0.1", "junit");

        assertEquals("signed-jwt", response.token());
        assertEquals("Bearer", response.tokenType());
        assertEquals(7200L, response.expiresIn());
        assertEquals(user.getId(), response.adminId());
        assertEquals("admin", response.userName());
        assertEquals(permissions, response.permissions());
        verify(attemptService).recordSuccess(user);
        verify(adminUserRepository).updateLastLogin(user.getId(), "127.0.0.1");
        verify(logRecorder).success(user.getId(), "admin", "127.0.0.1", "junit");
    }

    private AdminUserPO activeUser() {
        AdminUserPO user = new AdminUserPO();
        user.setId(1L);
        user.setUsername("admin");
        user.setPassword("$2a$12$stored-hash");
        user.setRealName("超级管理员");
        user.setStatus(1);
        user.setFailedCount(0);
        return user;
    }

    private AdminUserPO disabledUser() {
        AdminUserPO user = activeUser();
        user.setStatus(0);
        return user;
    }
}
