package com.juny.coremall.product.api.dto.comm;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Map;

/**
 * Sku 请求侧对象
 * Created by jun.Y on 2026/12/10
 */
public record SkuDTO(
        @NotBlank(message = "SKU名称不能为空")
        @Size(max = 128, message = "SKU名称不能超过128字符")
        String skuName,

        @NotNull(message = "价格不能为空")
        @DecimalMin(value = "0.01", message = "价格必须大于0")
        @Digits(integer = 16, fraction = 2, message = "价格格式不合法")
        BigDecimal price,

        @DecimalMin(value = "0.01", message = "划线价必须大于0")
        @Digits(integer = 16, fraction = 2, message = "划线价格式不合法")
        BigDecimal marketPrice,

        @Size(max = 512, message = "SKU图片URL不能超过512字符")
        String skuImage,

        @Size(max = 20, message = "规格属性不能超过20项")
        Map<String, String> attributes
) implements Serializable {}