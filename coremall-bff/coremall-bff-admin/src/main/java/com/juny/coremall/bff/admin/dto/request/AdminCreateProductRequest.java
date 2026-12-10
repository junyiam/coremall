package com.juny.coremall.bff.admin.dto.request;


import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
public record AdminCreateProductRequest(
        @NotBlank(message = "商品名称不能为空")
        @Size(max = 128, message = "商品名称不能超过128字符")
        String productName,

        @NotNull(message = "类目ID不能为空")
        @Positive(message = "类目ID必须为正数")
        Long categoryId,

        @Size(max = 64, message = "品牌名称不能超过64字符")
        String brandName,

        @NotEmpty(message = "SKU列表不能为空")
        @Size(max = 200, message = "单次最多创建200个SKU")
        @Valid
        List<AdminSkuRequest> skus
) {
    public record AdminSkuRequest(
            @NotBlank(message = "SKU名称不能为空")
            @Size(max = 128)
            String skuName,

            @NotNull(message = "价格不能为空")
            @DecimalMin(value = "0.01", message = "价格必须大于0")
            @Digits(integer = 16, fraction = 2, message = "价格格式不合法")
            BigDecimal price,

            Map<String, String> attributes
    ) {}
}