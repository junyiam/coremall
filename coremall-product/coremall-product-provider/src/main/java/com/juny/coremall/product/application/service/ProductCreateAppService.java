package com.juny.coremall.product.application.service;


import com.juny.coremall.comm.exception.BizException;
import com.juny.coremall.comm.exception.SystemException;
import com.juny.coremall.product.api.dto.comm.BrandDTO;
import com.juny.coremall.product.api.dto.comm.CategoryDTO;
import com.juny.coremall.product.api.dto.comm.SkuDTO;
import com.juny.coremall.product.api.dto.response.ProductDetailResponse;
import com.juny.coremall.product.api.enums.ProductErrorCode;
import com.juny.coremall.product.application.assembler.ProductAssembler;
import com.juny.coremall.product.application.command.CreateProductCommand;
import com.juny.coremall.product.application.port.BrandPort;
import com.juny.coremall.product.application.port.CategoryPort;
import com.juny.coremall.product.application.port.InventoryInitTaskRepository;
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

import java.util.ArrayList;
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
    private final InventoryInitTaskRepository inventoryInitTaskRepository;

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

        // 3. 生成商品编码， 用于 SKU 编码前缀
        String productNo = noGen.nextProductNo();

        // 4. 构建 SKU 实体，每个 SKU 分配独立的雪花 ID，skuCode = {productNo}-{skuId 后6位}
        List<Sku> skus = buildSkus(cmd.skus(), productNo);

        // 5. 构建聚合根，初始状态 DRAFT, product_no 本地生成
        Product product = Product.create(cmd.productName(),
                cmd.categoryId(),
                CategoryPath.of(category.categoryPath()),
                brandName,
                skus,
                productNo
        );
        product.assignId(new ProductId(idGen.nextId()));

        // 6. 落库：product_no 唯一索引冲突时重新生成编码并重试一次
        product = persistWithRetry(product, cmd.skus());

        // 7. 库存初始化任务与商品在同一事务落库，由后台调度器可靠执行
        enqueueInventoryInitTasks(product, cmd.skus());

        // 8. 缓存失效与事件发布（事务提交后由监听器执行）
        cacheRepository.evict(product.getId().value());
        eventPublisher.publishProductCreated(product.getId().value());

        // 9. 返回契约响应
        return ProductAssembler.INSTANCE.toDetailResponse(product);
    }

    /**
     * 构建 SKU 列表：每个 SKU 分配雪花 ID，skuCode = {productNo}-{skuId 后6位}。
     */
    private List<Sku> buildSkus(List<SkuDTO> skuDTOs, String productNo) {
        List<Sku> skus = new ArrayList<>(skuDTOs.size());
        for (SkuDTO s : skuDTOs) {
            Long skuId = idGen.nextId();
            String skuCode = generateSkuCode(productNo, skuId);
            Money marketPrice = s.marketPrice() == null
                    ? null : Money.of(s.marketPrice());
            skus.add(Sku.create(
                    s.skuName(),
                    Money.of(s.price()),
                    marketPrice,
                    s.skuImage(),
                    s.attributes(),
                    skuId,
                    skuCode
            ));
        }
        return skus;
    }

    /**
     * 持久化商品，product_no 冲突时重试一次。
     * 重试时重新生成 productNo 和所有 SKU（skuId 和 skuCode 都换新）。
     */
    private Product persistWithRetry(Product product, List<SkuDTO> skuDTOs) {
        try {
            productRepository.save(product);
            return product;
        } catch (DuplicateKeyException e) {
            log.warn("product_no conflict, regenerate and retry once. productNod={}",
                    product.getProductNo());
            String newProductNo = noGen.nextProductNo();
            product.regenerateProductNo(newProductNo);

            // 重新生成 Sku 编码以匹配新的 productNo
            List<Sku> regenerated = buildSkus(skuDTOs, newProductNo);
            Product retryProduct = Product.reconstitute(
                    product.getId(), newProductNo, product.getProductName(),
                    product.getCategoryId(), product.getCategoryPath(),
                    product.getBrandName(), product.getStatus(),
                    regenerated, product.getCreatedAt(), product.getUpdatedAt());
            try {
                productRepository.save(retryProduct);
                return retryProduct;
            } catch (DuplicateKeyException retryEx) {
                log.error("product_no conflict persists after retry. productNo={}",
                        newProductNo, retryEx);
                throw new SystemException(ProductErrorCode.PRODUCT_ID_GENERATE_FAILED, retryEx);
            }
        }
    }

    /**
     * 按 SKU 列表顺序与请求中的 stock 配对，为每个新 SKU 创建初始化任务。
     * 任务写入失败会随商品事务一起回滚，不会产生无任务的商品。
     */
    private void enqueueInventoryInitTasks(Product product, List<SkuDTO> skusDTOs) {
        List<Sku> skus = product.getSkus();
        List<InventoryInitTaskRepository.Task> tasks = new ArrayList<>(skus.size());
        for (int i = 0; i < skus.size(); i++) {
            Integer initialStock = i < skusDTOs.size() ? skusDTOs.get(i).stock() : 0;
            tasks.add(InventoryInitTaskRepository.Task.pending(
                    product.getId().value(), skus.get(i).getId(), initialStock));
        }
        inventoryInitTaskRepository.saveAll(tasks);
    }

    /**
     * 生成 SKU 编码：{productNo}-{skuId 后 6 位}。
     * 用 skuId 后 6 位保证每次生成的编码唯一，
     * 避免全量替换时重复 skuCode 触发 uk_sku_code 冲突。
     */
    private String generateSkuCode(String productNo, Long skuId) {
        long suffix = Math.abs(skuId % 1_000_000L);
        return productNo + "-" + String.format("%06d", suffix);
    }
}
