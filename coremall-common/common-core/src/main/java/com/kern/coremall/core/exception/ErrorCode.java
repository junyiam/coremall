package com.kern.coremall.core.exception;


import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 *
 * Created by kern on 2026/11/16
 */
@Getter
@RequiredArgsConstructor
public enum ErrorCode {
    SUCCESS("0", "成功"),
    PARAM_INVALID("A0400", "参数检验失败"),
    UNAUTHORIZED("A0301", "未授权"),
    NOT_FOUND("A0404", "请求资源不存在");

    private final String code;
    private final String message;
}
