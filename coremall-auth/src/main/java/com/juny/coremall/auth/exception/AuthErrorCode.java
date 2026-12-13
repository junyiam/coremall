package com.juny.coremall.auth.exception;


import com.juny.coremall.comm.api.ErrorCode;

/**
 * 认证服务错误码（BB=01 用户中心）。
 * 201001~201005 保留给规范种子表：
 * 201001 用户不存在、201002 密码错误、201003 账号禁用、201004 验证码错误、201005 手机号已注册。
 * 本项目新增从 201006 开始。
 * Created by jun.Y on 2026/12/13
 */
public enum AuthErrorCode implements ErrorCode {

    LOGIN_FAILED("201006", 401, "用户名或密码错误", LogLevel.WARN, false),
    ACCOUNT_LOCKED("201007", 423, "账号已锁定，请15分钟后再试", LogLevel.WARN, false),
    ACCOUNT_DISABLED("201003", 403, "账号已被禁用，请联系管理员", LogLevel.WARN, false),
    TOKEN_EXPIRED("101002", 401, "登录已过期，请重新登录", LogLevel.WARN, false),
    TOKEN_INVALID("101003", 401, "登录凭证无效", LogLevel.WARN, false);

    private final String code;
    private final int httpStatus;
    private final String message;
    private final LogLevel logLevel;
    private final boolean retryable;

    AuthErrorCode(String code, int httpStatus, String message,
                  LogLevel logLevel, boolean retryable) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.message = message;
        this.logLevel = logLevel;
        this.retryable = retryable;
    }

    @Override
    public String getCode() {
        return code;
    }

    @Override
    public String getMessage() {
        return message;
    }

    @Override
    public int getHttpStatus() {
        return httpStatus;
    }

    @Override
    public LogLevel getLogLevel() {
        return logLevel;
    }

    @Override
    public boolean isRetryable() {
        return retryable;
    }
}