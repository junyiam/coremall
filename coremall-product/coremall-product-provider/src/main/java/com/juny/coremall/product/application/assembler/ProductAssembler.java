package com.juny.coremall.product.application.assembler;


import com.juny.coremall.product.api.dto.response.ProductDetailResponse;
import com.juny.coremall.product.api.dto.response.SkuDetailResponse;
import com.juny.coremall.product.domain.model.aggregate.Product;
import com.juny.coremall.product.domain.model.aggregate.Sku;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
@Mapper
public interface ProductAssembler {

    ProductAssembler INSTANCE = Mappers.getMapper(ProductAssembler.class);

    @Mapping(target = "productId", source = "id.value")
    @Mapping(target = "categoryPath", source = "categoryPath.value")
    @Mapping(target = "status", source = "status")
    ProductDetailResponse toDetailResponse(Product product);

    @Mapping(target = "skuId", source = "id")
    @Mapping(target = "price", source = "price.amount")
    @Mapping(target = "marketPrice", source = "marketPrice.amount")
    SkuDetailResponse toSkuResponse(Sku sku);

    List<SkuDetailResponse> toSkuResponses(List<Sku> skus);
}

