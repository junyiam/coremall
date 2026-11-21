package com.kern.coremall.productservice.adapter.web.dto.request;


import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 *
 * Created by kern on 2026/11/16
 */
@Data
public class ProductCreateRequest {
    @NotBlank(message = "SPU编码不能为空")
    @Size(max = 32)
    private String spuCode;

    @NotBlank(message = "商品名称不能为空")
    @Size(max = 128)
    private String spuName;

    @NotNull(message = "类目不能为空")
    private Long categoryId;

    private Long brandId;

    @Size(max = 512)
    private String mainImage;

    private List<String> subImages;

    private String detailHtml;

    @NotEmpty(message = "至少需要一个SKU")
    @Valid
    private List<ProductSkuRequest> skuList;
}
