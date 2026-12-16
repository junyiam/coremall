package com.juny.coremall.product.infrastructure.persistence.converter;


import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.juny.coremall.product.domain.model.aggregate.Product;
import com.juny.coremall.product.domain.model.aggregate.Sku;
import com.juny.coremall.product.domain.model.enums.ProductStatus;
import com.juny.coremall.product.domain.model.enums.SkuStatus;
import com.juny.coremall.product.domain.model.valueobject.CategoryPath;
import com.juny.coremall.product.domain.model.valueobject.Money;
import com.juny.coremall.product.domain.model.valueobject.ProductId;
import com.juny.coremall.product.infrastructure.persistence.po.ProductPO;
import com.juny.coremall.product.infrastructure.persistence.po.SkuPO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
@Mapper(componentModel = "spring")
public interface ProductPoConverter {

    @Mapping(target = "id", source = "id.value")
    @Mapping(target = "categoryPath", source = "categoryPath.value")
    @Mapping(target = "status", source = "status")
    //@Mapping(target = "skus", ignore = true)
    ProductPO toPO(Product product);

    @Mapping(target = "id", source = "id")
    @Mapping(target = "price", source = "price.amount")
    @Mapping(target = "status", source = "status")
    @Mapping(target = "attributes", ignore = true)
    SkuPO toSkuPO(Sku sku);

    default Product toDomain(ProductPO po, List<SkuPO> skuPOS) {
        List<Sku> skus = skuPOS.stream().map(this::toSKuDomain).toList();
        return Product.reconstitute(
                new ProductId(po.getId()),
                po.getProductNo(),
                po.getProductName(),
                po.getCategoryId(),
                CategoryPath.of(po.getCategoryPath()),
                po.getBrandName(),
                ProductStatus.valueOf(po.getStatus()),
                skus,
                po.getCreatedAt(),
                po.getUpdatedAt());
    }

    default Sku toSKuDomain(SkuPO po) {
        return Sku.reconstitute(po.getId(), po.getSkuCode(), po.getSkuName(),
                Money.of(po.getPrice()),
                SkuStatus.valueOf(po.getStatus()),
                parseAttributes(po.getAttributes())
        );
    }

    default java.util.Map<String, String> parseAttributes(String json) {
        if (json == null || json.isBlank()) return java.util.Map.of();
        try {
            return new ObjectMapper().readValue(json, new TypeReference<>() {
            });
        } catch (Exception e) {
            return java.util.Map.of();
        }
    }
}
