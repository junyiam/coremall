package com.juny.coremall.bff.admin.audit;


import com.juny.coremall.bff.admin.security.CurrentUserResolver;
import com.juny.coremall.comm.auth.AuthConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

/**
 *
 * Created by jun.Y on 2026/12/14
 */
@Aspect
@Component
@RequiredArgsConstructor
@Slf4j
public class AuditLogAspect {

    private final CurrentUserResolver currentUserResolver;

    @Around("@annotation(auditLog)")
    public Object around(ProceedingJoinPoint pjp, AuditLog auditLog) throws Throwable {
        long start = System.currentTimeMillis();
        boolean success = false;
        String errorMsg = null;
        try {
            Object result = pjp.proceed();
            success = true;
            return result;
        } catch (Throwable t) {
            errorMsg = t.getMessage();
            throw t;
        } finally {
            long cost = System.currentTimeMillis() - start;
            writeAudit(auditLog, currentUserResolver.getUserId(),
                    success, errorMsg, cost, MDC.get(AuthConstants.MDC_TRACE_ID));
        }
    }

    protected void writeAudit(AuditLog auditLog, Long operatorId,
                              boolean success, String errorMsg,
                              long costMs, String traceId) {

        // 生产环境写入独立 audit-service 或 audit 表， 此处只落日志供采集
        log.info("audit module={}, action={}, bizId={}, operator={}, success={}, cost={}ms, traceId={}, error={}",
                auditLog.module(), auditLog.action(), auditLog.bizId(),
                operatorId, success, costMs, traceId, errorMsg);
    }
}
