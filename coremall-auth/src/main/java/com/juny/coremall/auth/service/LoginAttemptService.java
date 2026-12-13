package com.juny.coremall.auth.service;


import com.juny.coremall.auth.persistence.po.AdminUserPO;
import com.juny.coremall.auth.repository.AdminUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 登录失败锁定
 * Created by jun.Y on 2026/12/13
 */
@Service
@RequiredArgsConstructor
public class LoginAttemptService {

    static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int LOCK_MINUTES = 15;

    private final AdminUserRepository adminUserRepository;

    public boolean isLocked(AdminUserPO user) {
        return user.getLockedUntil() != null
                && user.getLockedUntil().isAfter(LocalDateTime.now());
    }

    public void recordFailure(AdminUserPO user) {
        int failed = user.getFailedCount() + 1;
        user.setFailedCount(failed);
        if (failed >= MAX_FAILED_ATTEMPTS) {
            user.setLockedUntil(LocalDateTime.now().plusMinutes(LOCK_MINUTES));
            user.setFailedCount(0);
        }
        adminUserRepository.updateLoginState(user);
    }

    public void recordSuccess(AdminUserPO user) {
        user.setFailedCount(0);
        user.setLockedUntil(null);
        adminUserRepository.updateLoginState(user);
    }
}
