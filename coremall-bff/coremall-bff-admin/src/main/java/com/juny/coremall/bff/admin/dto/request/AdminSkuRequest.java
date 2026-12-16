package com.juny.coremall.bff.admin.dto.request;


import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.Map;

/**
 *
 * Created by jun.Y on 2026/12/12
 */
public record AdminSkuRequest(
        @NotBlank(message = "SKU名称不能为空")
        @Size(max = 128)
        String skuName,

        @NotNull(message = "价格不能为空")
        @DecimalMin(value = "0.01", message = "价格必须大于0")
        @Digits(integer = 16, fraction = 2)
        BigDecimal price,

        @DecimalMin(value = "0.01", message = "划线价必须大于0")
        @Digits(integer = 16, fraction = 2, message = "划线价格式不合法")
        BigDecimal marketPrice,

        @Size(max = 512, message = "SKU图片URL不能超过512字符")
        String skuImage,

        @Size(max = 20)
        Map<String, String> attributes
) {
}
