package com.juny.coremall.bff.admin.dto.response;


import java.math.BigDecimal;
import java.util.Map;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
public record AdminSkuVO(
        Long skuId,
        String skuName,
        BigDecimal price,
        BigDecimal marketPrice,
        String skuImage,
        Map<String, String> attributes,
        String status
) {}
