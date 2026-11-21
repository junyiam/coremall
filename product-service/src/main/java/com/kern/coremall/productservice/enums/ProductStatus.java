package com.kern.coremall.productservice.enums;


import com.kern.coremall.common.core.exception.BizException;
import com.kern.coremall.common.core.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Objects;

/**
 *
 * Created by kern on 2026/11/16
 */
@Getter
@RequiredArgsConstructor
public enum ProductStatus {
    DRAFT(0, "草稿"),
    ON_SALE(1, "上架"),
    OFF_SALE(2, "");

    private final Integer code;
    private final String desc;

    public static ProductStatus of(Integer code) {
        for (ProductStatus status : values()) {
            if (Objects.equals(status.code, code)) {
                return status;
            }
        }
        throw new BizException(ErrorCode.PRODUCT_STATUS_ILLEGAL, "未知商品状态：" + code);
    }

    /**
     * 校验状态流转：草稿->上架、上架->下架、下架->上架。
     * 相同状态视为幂等，直接放行。
     *
     * @param from
     * @param to
     */
    public static void validateTransition(Integer from, Integer to) {
        ProductStatus fromStatus = of(from);
        ProductStatus toStatus = of(to);
        if (fromStatus == toStatus) {
            return;
        }
        boolean legal = switch (fromStatus) {
            case DRAFT -> toStatus == ON_SALE;
            case ON_SALE -> toStatus == OFF_SALE;
            case OFF_SALE -> toStatus == ON_SALE;
        };
        if (!legal) {
            throw new BizException(ErrorCode.PRODUCT_STATUS_ILLEGAL,
                    String.format("不允许从[%s]流转到[%s]", fromStatus.desc, toStatus.desc));
        }
    }
}
