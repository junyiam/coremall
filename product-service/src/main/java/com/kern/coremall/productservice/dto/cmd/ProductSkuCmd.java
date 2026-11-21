package com.kern.coremall.productservice.dto.cmd;


import lombok.Data;

import java.math.BigDecimal;

/**
 *
 * Created by kern on 2026/11/16
 */
@Data
public class ProductSkuCmd {

    private String skuCode;

    private String skuName;

    private String specJson;

    private BigDecimal price;

    private Integer stock;
}
