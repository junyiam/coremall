package com.juny.coremall.product.application.service;


import com.juny.coremall.comm.exception.BizException;
import com.juny.coremall.product.api.dto.comm.BrandDTO;
import com.juny.coremall.product.api.dto.comm.CategoryDTO;
import com.juny.coremall.product.api.dto.comm.SkuDTO;
import com.juny.coremall.product.api.dto.response.ProductDetailResponse;
import com.juny.coremall.product.api.enums.ProductErrorCode;
import com.juny.coremall.product.application.assembler.ProductAssembler;
import com.juny.coremall.product.application.command.UpdateProductCommand;
import com.juny.coremall.product.application.port.BrandPort;
import com.juny.coremall.product.application.port.CategoryPort;
import com.juny.coremall.product.application.port.ProductEventPublisher;
import com.juny.coremall.product.domain.model.aggregate.Product;
import com.juny.coremall.product.domain.model.aggregate.Sku;
import com.juny.coremall.product.domain.model.valueobject.CategoryPath;
import com.juny.coremall.product.domain.model.valueobject.Money;
import com.juny.coremall.product.domain.model.valueobject.ProductId;
import com.juny.coremall.product.domain.repository.ProductRepository;
import com.juny.coremall.product.infrastructure.cache.ProductCacheRepository;
import com.juny.coremall.product.infrastructure.id.SnowflakeIdGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/11
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductUpdateAppService {

    private final ProductRepository productRepository;
    private final CategoryPort categoryPort;
    private final BrandPort brandPort;
    private final ProductCacheRepository cacheRepository;
    private final ProductEventPublisher eventPublisher;
    private final SnowflakeIdGenerator idGen;

    @Transactional(rollbackFor = Exception.class)
    public ProductDetailResponse updateProduct(UpdateProductCommand cmd) {
        // 1. 加载商品，不存在则抛 202001
        Product product = productRepository.findById(new ProductId(cmd.productId()))
                .orElseThrow(() -> new BizException(ProductErrorCode.PRODUCT_NOT_FOUND));

        // 2. 类目变更校验（仅当 categoryId 非 null 且与当前不同）
        if (cmd.categoryId() != null) {
            CategoryDTO category = categoryPort.getById(cmd.categoryId());
            if (category == null) {
                throw new BizException(ProductErrorCode.CATEGORY_NOT_FOUND);
            }
            product.changeCategory(CategoryPath.of(category.categoryPath()));
        }

        // 3. 品牌变更校验
        String brandName = null;
        if (cmd.brandId() != null) {
            BrandDTO brand = brandPort.getById(cmd.brandId());
            if (brand == null) {
                throw new BizException(ProductErrorCode.BRAND_NOT_FOUND);
            }
            brandName = brand.brandName();
        }

        // 4. 基础信息更新（null 字段表示不修改）
        product.updateBasicInfo(cmd.productName(), brandName);

        // 5. SKU 全量替换（在售状态由聚合根拒绝），生成新 skuCode，避免 sku_code 唯一索引冲突
        if (cmd.skus() != null) {
            String productNo = product.getProductNo();
            List<Sku> newSkus = new ArrayList<>(cmd.skus().size());
            for (SkuDTO s : cmd.skus()) {
                Long skuId = idGen.nextId();
                String skuCode = generateSkuCode(productNo, skuId);
                Money marketPrice = s.marketPrice() == null
                        ? null : Money.of(s.marketPrice());
                newSkus.add(Sku.create(
                        s.skuName(),
                        Money.of(s.price()),
                        marketPrice,
                        s.skuImage(),
                        s.attributes(),
                        skuId,
                        skuCode));
            }
            product.updateSkus(newSkus);
        }

        // 6. 落库
        productRepository.update(product);

        // 7. 缓存失效 + 事件发布
        cacheRepository.evict(product.getId().value());
        eventPublisher.publishProductUpdated(product.getId().value());

        return ProductAssembler.INSTANCE.toDetailResponse(product);
    }

    private String generateSkuCode(String productNo, Long skuId) {
        long suffix = Math.abs(skuId % 1_000_000L);
        return productNo + "-" + String.format("%06d", suffix);
    }
}
