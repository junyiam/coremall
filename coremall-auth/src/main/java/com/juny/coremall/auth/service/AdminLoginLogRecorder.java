package com.juny.coremall.auth.service;


import com.juny.coremall.auth.persistence.po.AdminLoginLogPO;
import com.juny.coremall.auth.repository.AdminUserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 登录日志 (独立事务)
 * Created by jun.Y on 2026/12/13
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminLoginLogRecorder {

    private final AdminUserRepository adminUserRepository;

    public void success(Long adminId, String username, String clientIp, String userAgent) {
        write(adminId, username, true, null, clientIp, userAgent);
    }

    public void failure(Long adminId, String username, String reason,
                        String clientIp, String userAgent) {
        write(adminId, username, false, reason, clientIp, userAgent);
    }

    /**
     * 独立事务：登录失败时主事务回滚，但审计日志必须落库。
     * 日志写入失败只记录应用日志，不影响登录结果。
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void write(Long adminId, String username, boolean success, String reason,
                      String clientIp, String userAgent) {
        try {
            AdminLoginLogPO log = new AdminLoginLogPO();
            log.setAdminId(adminId);
            log.setUsername(username);
            log.setSuccess(success ? 1 : 0);
            log.setFailReason(reason);
            log.setClientIp(clientIp);
            log.setUserAgent(truncate(userAgent, 512));
            log.setTraceId(MDC.get("traceId"));
            log.setCreatedAt(LocalDateTime.now());
            adminUserRepository.saveLoginLog(log);
        } catch (Exception e) {
            log.error("failed to save admin login log, username={}, success={}",
                    username, success, e);
        }
    }

    private String truncate(String value, int max) {
        if (value == null) return null;
        return value.length() <= max ? value : value.substring(0, max);
    }
}
