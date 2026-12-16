package com.juny.coremall.product.application.service;


import com.juny.coremall.comm.exception.BizException;
import com.juny.coremall.comm.exception.SystemException;
import com.juny.coremall.product.api.dto.comm.BrandDTO;
import com.juny.coremall.product.api.dto.comm.CategoryDTO;
import com.juny.coremall.product.api.dto.response.ProductDetailResponse;
import com.juny.coremall.product.api.enums.ProductErrorCode;
import com.juny.coremall.product.application.assembler.ProductAssembler;
import com.juny.coremall.product.application.command.CreateProductCommand;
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
import com.juny.coremall.product.infrastructure.id.ProductNoGenerator;
import com.juny.coremall.product.infrastructure.id.SnowflakeIdGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/11
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductCreateAppService {

    private final ProductRepository productRepository;
    private final CategoryPort categoryPort;
    private final BrandPort brandPort;
    private final ProductCacheRepository cacheRepository;
    private final ProductEventPublisher eventPublisher;
    private final SnowflakeIdGenerator idGen;
    private final ProductNoGenerator noGen;

    @Transactional(rollbackFor = Exception.class)
    public ProductDetailResponse createProduct(CreateProductCommand cmd) {
        // 1. 检验校验类目是否存在（本地 Caffeine 缓存 + DB 查询，非 Dubbo 调用）
        CategoryDTO category = categoryPort.getById(cmd.categoryId());
        if (category == null) {
            throw new BizException(ProductErrorCode.CATEGORY_NOT_FOUND);
        }

        // 2. 检验品牌是否存在（品牌是可选属性，brandId 为 null 时跳过）
        String brandName = null;
        if (cmd.brandId() != null) {
            BrandDTO brand = brandPort.getById(cmd.brandId());
            if (brand == null) {
                throw new BizException(ProductErrorCode.BRAND_NOT_FOUND);
            }
            brandName = brand.brandName();
        }

        // 3. 构建 SKU 实体，每个 SKU 分配独立的雪花 ID
        List<Sku> skus = cmd.skus().stream()
                .map(s -> Sku.create(s.skuName(), Money.of(s.price()),
                        s.attributes(), idGen.nextId()))
                .toList();

        // 4. 构建聚合根，初始状态 DRAFT, product_no 本地生成
        Product product = Product.create(cmd.productName(),
                cmd.categoryId(),
                CategoryPath.of(category.categoryPath()),
                brandName,
                skus,
                noGen.nextProductNo()
        );
        product.assignId(new ProductId(idGen.nextId()));

        // 5. 落库：product_no 唯一索引冲突时重新生成编码并重试一次
        try {
            productRepository.save(product);
        } catch (DuplicateKeyException e) {
            log.warn("product_no conflict, regenerate and retry once. productNod={}",
                    product.getProductNo());
            try {
                productRepository.save(product);
            } catch (DuplicateKeyException retryEx) {
                log.error("product_no conflict persists after retry. productNo={}",
                        product.getProductNo(), retryEx);
                throw new SystemException(ProductErrorCode.PRODUCT_ID_GENERATE_FAILED);
            }
        }

        // 6. 缓存失效与事件发布（事务提交后由监听器执行）
        cacheRepository.evict(product.getId().value());
        eventPublisher.publishProductCreated(product.getId().value());

        // 7. 返回契约响应
        return ProductAssembler.INSTANCE.toDetailResponse(product);
    }
}
