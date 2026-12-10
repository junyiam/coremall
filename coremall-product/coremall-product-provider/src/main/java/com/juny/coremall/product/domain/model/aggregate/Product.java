package com.juny.coremall.product.domain.model.aggregate;


import com.juny.coremall.product.domain.exception.InvalidStatusTransitionException;
import com.juny.coremall.product.domain.exception.PriceMismatchException;
import com.juny.coremall.product.domain.exception.ProductDomainException;
import com.juny.coremall.product.domain.model.enums.ProductStatus;
import com.juny.coremall.product.domain.model.valueobject.CategoryPath;
import com.juny.coremall.product.domain.model.valueobject.ProductId;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
public class Product {

    private ProductId id;
    private String productNo;
    private String productName;
    private CategoryPath categoryPath;
    private String brandName;
    private ProductStatus status;
    private List<Sku> skus;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private Product() {
    }

    public static Product create(String productName, CategoryPath categoryPath,
                                 String brandName, List<Sku> skus, String productNo) {
        if (skus == null || skus.isEmpty()) {
            throw new ProductDomainException("商品至少需要一个 SKU");
        }
        Product p = new Product();
        p.productNo = productNo;
        p.productName = productName;
        p.categoryPath = categoryPath;
        p.brandName = brandName;
        p.status = ProductStatus.DRAFT;
        p.skus = new ArrayList<>(skus);
        p.createdAt = LocalDateTime.now();
        p.updatedAt = p.createdAt;
        return p;
    }

    public static Product reconstitute(ProductId id, String productNo, String productName,
                                       CategoryPath categoryPath, String brandName,
                                       ProductStatus status, List<Sku> skus,
                                       LocalDateTime createdAt, LocalDateTime updatedAt) {
        Product p = new Product();
        p.id = id;
        p.productNo = productNo;
        p.productName = productName;
        p.categoryPath = categoryPath;
        p.brandName = brandName;
        p.status = status;
        p.skus = new ArrayList<>(skus);
        p.createdAt = createdAt;
        p.updatedAt = updatedAt;
        return p;
    }

    public void assignId(ProductId id) {
        this.id = id;
    }

    public void updateBasicInfo(String name, String brandName) {
        if (name != null) this.productName = name;
        if (brandName != null) this.brandName = brandName;
        this.updatedAt = LocalDateTime.now();
    }

    public void updateSkus(List<Sku> newSkus) {
        if (status == ProductStatus.ON_SHELF) {
            throw new InvalidStatusTransitionException("在售商品不允许直接修改 SKU，请先下架");
        }
        if (newSkus == null || newSkus.isEmpty()) {
            throw new ProductDomainException("SKU 列表不能为空");
        }
        this.skus = new ArrayList<>(newSkus);
        this.updatedAt = LocalDateTime.now();
    }

    public void publish() {
        if (status != ProductStatus.DRAFT && status != ProductStatus.OFF_SHELF) {
            throw new InvalidStatusTransitionException(
                    "商品当前状态[" + status + "]不允许， 仅 DRAFT/OFF_SHELF 可上架");
        }
        if (skus.stream().anyMatch(s -> s.getPrice().isZero())) {
            throw new PriceMismatchException("上架前所有 SKU 发自必须设置有效价格");
        }
        this.status = ProductStatus.ON_SHELF;
        this.updatedAt = LocalDateTime.now();
    }

    public void offShelf() {
        if (status != ProductStatus.ON_SHELF) {
            throw new InvalidStatusTransitionException(status, ProductStatus.OFF_SHELF);
        }
        this.status = ProductStatus.OFF_SHELF;
        this.updatedAt = LocalDateTime.now();
    }

    public void markDeleted() {
        if (status == ProductStatus.ON_SHELF) {
            throw new InvalidStatusTransitionException("在售商品不允许删除，请先下架");
        }
        this.status = ProductStatus.DELETED;
        this.updatedAt = LocalDateTime.now();
    }

    public ProductId getId() {
        return id;
    }

    public String getProductNo() {
        return productNo;
    }

    public String getProductName() {
        return productName;
    }

    public CategoryPath getCategoryPath() {
        return categoryPath;
    }

    public String getBrandName() {
        return brandName;
    }

    public ProductStatus getStatus() {
        return status;
    }

    public List<Sku> getSkus() {
        return skus;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
