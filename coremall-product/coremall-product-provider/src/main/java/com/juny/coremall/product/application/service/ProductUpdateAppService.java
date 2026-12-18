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
import com.juny.coremall.product.application.port.InventoryInitTaskRepository;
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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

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
    private final InventoryInitTaskRepository inventoryInitTaskRepository;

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

        // 5. SKU 全量替换：已有 ID 必须保留，避免库存与 SKU 的关联被切断；
        //    未传 ID 的条目视为新增 SKU，并为其创建库存初始化任务。
        List<InventoryInitTaskRepository.Task> initTasks = new ArrayList<>();
        if (cmd.skus() != null) {
            boolean anySkuIdProvided = cmd.skus().stream()
                    .anyMatch(s -> s.skuId() != null);
            if (!product.getSkus().isEmpty() && !anySkuIdProvided) {
                // 旧版调用方的全量更新不含 skuId。无法区分“编辑旧 SKU”和“全部替换”，
                // 拒绝请求比静默重建 ID、切断库存关联更安全。
                throw new BizException(ProductErrorCode.SKU_ID_REQUIRED,
                        "全量更新已有商品时至少需要回传一个 skuId");
            }
            String productNo = product.getProductNo();
            Map<Long, Sku> existingById = product.getSkus().stream()
                    .collect(Collectors.toMap(Sku::getId, Function.identity()));
            Set<Long> processedIds = new HashSet<>();
            List<Sku> newSkus = new ArrayList<>(cmd.skus().size());
            for (SkuDTO s : cmd.skus()) {
                Sku existing = null;
                Long skuId = s.skuId();
                if (skuId != null) {
                    existing = existingById.get(skuId);
                    if (existing == null) {
                        throw new BizException(ProductErrorCode.SKU_NOT_FOUND,
                                "SKU不存在或不属于当前商品, skuId=" + skuId);
                    }
                    if (!processedIds.add(skuId)) {
                        throw new BizException(ProductErrorCode.PRODUCT_PARAM_INVALID,
                                "SKU ID重复, skuId=" + skuId);
                    }
                } else {
                    skuId = idGen.nextId();
                }

                String skuCode = existing != null
                        ? existing.getSkuCode()
                        : generateSkuCode(productNo, skuId);
                Money marketPrice = s.marketPrice() == null
                        ? null : Money.of(s.marketPrice());
                if (existing != null) {
                    newSkus.add(Sku.reconstitute(
                            skuId, skuCode, s.skuName(), Money.of(s.price()), marketPrice,
                            s.skuImage(), existing.getStatus(), s.attributes()));
                } else {
                    newSkus.add(Sku.create(
                            s.skuName(), Money.of(s.price()), marketPrice,
                            s.skuImage(), s.attributes(), skuId, skuCode));
                    initTasks.add(InventoryInitTaskRepository.Task.pending(
                            product.getId().value(), skuId, s.stock()));
                }
            }
            product.updateSkus(newSkus);
        }

        // 6. 商品与新增 SKU 的库存初始化任务在同一事务落库
        productRepository.update(product);
        if (!initTasks.isEmpty()) {
            inventoryInitTaskRepository.saveAll(initTasks);
        }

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
