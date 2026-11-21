package com.kern.coremall.productservice.adapter.web.dto.request;


import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

/**
 *
 * Created by kern on 2026/11/16
 */
@Data
public class ProductSkuRequest {

    @NotBlank(message = "SKU编码不能为空")
    @Size(max = 32, message = "SKU编码长度不能超过32个字符")
    private String skuCode;

    @NotBlank(message = "SKU名称不能为空")
    @Size(max = 128, message = "SKU名称长度不能超过128个字符")
    private String skuName;

    private String specJson;

    @NotNull(message = "SKU价格不能为空")
    @DecimalMin(value = "0.00", message = "SKU价格不能为负数")
    @Digits(integer = 8, fraction = 2, message = "SKU价格整数位不能超过8位，小数位不能超过2位")
    private BigDecimal price;

    @NotNull(message = "SKU库存不能为空")
    @Min(value = 0, message = "SKU库存不能为负数")
    private Integer stock;
}