package com.kern.coremall.common.core.exception;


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
    NOT_FOUND("A0404", "请求资源不存在"),
    METHOD_NOT_ALLOWED("A0405", "请求方法不允许"),
    CONFLICT("A0409", "请求冲突"),

    PRODUCT_NOT_FOUND("P0404", "商品不存在"),
    PRODUCT_SPU_CODE_DUPLICATE("P0409", "商品SPU编码已存在"),
    PRODUCT_STATUS_ILLEGAL("P0410", "商品状态流转非法"),
    PRODUCT_SKU_EMPTY("P0412", "商品至少需要一个SKU"),

    SYSTEM_ERROR("B0001", "系统内部错误"),
    DB_ERROR("B0301", "数据库操作失败");

    private final String code;
    private final String message;
}
