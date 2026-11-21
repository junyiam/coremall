package com.kern.coremall.productservice.dto.cmd;


import lombok.Data;

import java.util.List;

/**
 *
 * Created by kern on 2026/11/16
 */
@Data
public class ProductCreateCmd {

    private String spuCode;

    private String spuName;

    private Long categoryId;

    private Long brandId;

    private String mainImage;

    private List<String> subImages;

    private String detailHtml;

    private List<ProductSkuCmd> skuList;
}
