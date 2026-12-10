package com.juny.coremall.comm.api;


/**
 * 错误码契约。所有业务服务的错误码枚举必须此接口。
 * 实现类应为 enum，码值一旦发布永久固定，只能追加不能修改。
 * Created by jun.Y on 2026/12/10
 */
public interface ErrorCode {
    String getCode();

    String getMessage();

    int getHttpStatus();
}
