package com.juny.coremall.product.domain.model.aggregate;


import com.juny.coremall.product.domain.model.enums.SkuStatus;
import com.juny.coremall.product.domain.model.valueobject.Money;

import java.util.Map;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
public class Sku {

    private Long id;
    private String skuCode;
    private String skuName;
    private Money price;
    private SkuStatus status;
    private Map<String, String> attributes;

    private Sku() {
    }

    public static Sku create(String skuName, Money price,
                             Map<String, String> attributes, Long id) {
        Sku sku = new Sku();
        sku.id = id;
        sku.skuName = skuName;
        sku.price = price;
        sku.status = SkuStatus.DRAFT;
        sku.attributes = attributes == null ? Map.of() : Map.copyOf(attributes);
        return sku;
    }

    public static Sku reconstitute(Long id, String skuCode, String skuName,
                                   Money price, SkuStatus status,
                                   Map<String, String> attributes) {
        Sku sku = new Sku();
        sku.id = id;
        sku.skuCode = skuCode;
        sku.skuName = skuName;
        sku.price = price;
        sku.status = status;
        sku.attributes = attributes == null ? Map.of() : Map.copyOf(attributes);
        return sku;
    }

    public void assignSkuCode(String skuCode) {
        this.skuCode = skuCode;
    }

    public Long getId() {
        return id;
    }

    public String getSkuCode() {
        return skuCode;
    }

    public String getSkuName() {
        return skuName;
    }

    public Money getPrice() {
        return price;
    }

    public SkuStatus getStatus() {
        return status;
    }

    public Map<String, String> getAttributes() {
        return attributes;
    }
}
