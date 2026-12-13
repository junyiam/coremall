package com.juny.coremall.auth.service;

import com.juny.coremall.auth.persistence.po.AdminUserPO;
import com.juny.coremall.auth.repository.AdminUserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * Login attempt lockout policy unit tests.
 * Created by jun.Y on 2026/12/13
 */
@ExtendWith(MockitoExtension.class)
class LoginAttemptServiceTest {

    @Mock
    private AdminUserRepository adminUserRepository;

    @InjectMocks
    private LoginAttemptService loginAttemptService;

    @Test
    void failuresBelowThresholdDoNotLockAccount() {
        AdminUserPO user = new AdminUserPO();
        user.setFailedCount(0);

        for (int i = 1; i < LoginAttemptService.MAX_FAILED_ATTEMPTS; i++) {
            loginAttemptService.recordFailure(user);
            assertEquals(i, user.getFailedCount());
            assertNull(user.getLockedUntil());
            assertFalse(loginAttemptService.isLocked(user));
        }
        verify(adminUserRepository, times(4)).updateLoginState(user);
    }

    @Test
    void fifthFailureLocksFor15MinutesAndResetsCounter() {
        AdminUserPO user = new AdminUserPO();
        user.setFailedCount(4);
        LocalDateTime before = LocalDateTime.now();

        loginAttemptService.recordFailure(user);

        LocalDateTime after = LocalDateTime.now();
        assertEquals(0, user.getFailedCount());
        assertTrue(user.getLockedUntil() != null
                && !user.getLockedUntil().isBefore(before.plusMinutes(15).minusSeconds(1))
                && !user.getLockedUntil().isAfter(after.plusMinutes(15).plusSeconds(1)));
        assertTrue(loginAttemptService.isLocked(user));
    }

    @Test
    void expiredLockIsTreatedAsUnlocked() {
        AdminUserPO user = new AdminUserPO();
        user.setLockedUntil(LocalDateTime.now().minusMinutes(1));
        assertFalse(loginAttemptService.isLocked(user));
    }

    @Test
    void successfulLoginClearsLockState() {
        AdminUserPO user = new AdminUserPO();
        user.setFailedCount(3);
        user.setLockedUntil(LocalDateTime.now().plusMinutes(10));

        loginAttemptService.recordSuccess(user);

        assertEquals(0, user.getFailedCount());
        assertNull(user.getLockedUntil());
        verify(adminUserRepository).updateLoginState(user);
    }
}
