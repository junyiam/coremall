package com.juny.coremall.comm.api;


/**
 * 通用错误码
 * Created by jun.Y on 2026/12/10
 */
public enum CommErrorCode implements ErrorCode {
    SUCCESS("000000", "操作成功"),

    // 1 (客户端) + 00 (通用模块） + xxx
    PARAM_INVALID("100400", "请求参数校验失败"),
    UNAUTHORIZED("100401", "登录已过期，请重新登录"),
    FORBIDDEN("100403", "无操作权限"),
    TOO_MANY_REQUESTS("100429", "请求过于频繁，请稍后重试"),

    // 3 (系统) + 00 （通用模块） + xxx
    SYSTEM_ERROR("300500", "系统内部异常"),
    SERVICE_DEGRADED("300503", "服务暂时不可用");

    private final String code;
    private final String message;

    CommErrorCode(String code, String message) {
        this.code = code;
        this.message = message;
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
        return 0;
    }
}
