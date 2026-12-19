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
import com.juny.coremall.product.infrastructure.rpc.client.InventoryApiClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 商品更新用例。
 * <p>
 * <b>部分更新语义</b>：
 * <ul>
 *   <li>{@code productName} 为 null → 不修改名称</li>
 *   <li>{@code categoryId} 为 null → 不修改类目；非 null 时校验类目存在，在售商品禁止改类目</li>
 *   <li>{@code brandId} 为 null → 不修改品牌；非 null 时校验品牌存在并更新品牌名快照</li>
 *   <li>{@code skus} 为 null → 不修改 SKU；非 null 时全量替换，在售商品禁止改 SKU</li>
 * </ul>
 * <b>语义限制</b>：null 表示"不修改"，无法表达"清除品牌关联"。如需清除品牌，
 * 应通过独立的接口或约定 special 值，当前不支持。
 * <p>
 * <b>SKU 全量替换策略</b>：
 * 每次更新 SKU 时生成新的雪花 ID 和新的 {@code skuCode}（{productNo}-{skuId 后6位}），
 * 旧 SKU 被逻辑删除。由于 {@code skuCode} 每次不同，{@code uk_sku_code(sku_code, deleted)}
 * 唯一索引不会与已删除的旧记录冲突。
 * <p>
 * <b>stock 字段处理</b>：{@code SkuDTO.stock} 在更新时被忽略——库存的权威源在
 * {@code coermall-inventory}，由 {@code inventory-changed-topic} 单向回写到 {@code t_sku.stock}。
 * 更新商品不修改库存。
 * <p>
 * <b>事务边界</b>：事务由本方法声明，仓储的 {@code update} 加入此事务。
 * 缓存失效失败不回滚事务——记 WARN 日志，依赖 TTL 自然过期后回填正确数据。
 * 事件发布通过 {@code afterCommit} 回调，事务回滚时事件不发出。
 * <p>
 * <b>并发控制</b>：{@code Product} 领域对象携带 {@code version}（{@code findById} 时填充），
 * 仓储的 {@code update} 直接使用它做乐观锁，不再额外查库。
 * <p>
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
        // ① 加载聚合根，不存在抛 202001
        Product product = productRepository.findById(new ProductId(cmd.productId()))
                .orElseThrow(() -> new BizException(ProductErrorCode.PRODUCT_NOT_FOUND));

        // ② 类目变更：非 null 时校验类目存在，领域层拒绝在售商品改类目
        if (cmd.categoryId() != null) {
            CategoryDTO category = categoryPort.getById(cmd.categoryId());
            if (category == null) {
                throw new BizException(ProductErrorCode.CATEGORY_NOT_FOUND);
            }
            product.changeCategory(CategoryPath.of(category.categoryPath()));
        }

        // ③ 品牌变更：非 null 时校验品牌存在，取品牌名快照
        String brandName = null;
        if (cmd.brandId() != null) {
            BrandDTO brand = brandPort.getById(cmd.brandId());
            if (brand == null) {
                throw new BizException(ProductErrorCode.BRAND_NOT_FOUND);
            }
            brandName = brand.brandName();
        }

        // ④ 基础信息更新：null 字段由领域层跳过
        product.updateBasicInfo(cmd.productName(), brandName);

        // ⑤ SKU 全量替换：非 null 时构建新 SKU 列表，领域层拒绝在售商品改 SKU
        if (cmd.skus() != null) {
            List<Sku> newSkus = buildSkus(cmd.skus(), product.getProductNo());
            product.updateSkus(newSkus);
        }

        // ⑥ 落库：使用领域对象携带的 version 做乐观锁
        productRepository.update(product);

        // ⑦ 缓存失效：失败不回滚事务，依赖 TTL 自然恢复
        evictCacheSafely(product.getId().value());

        // ⑧ 事件发布：afterCommit 发送，事务回滚时事件不发出
        eventPublisher.publishProductUpdated(product.getId().value());

        log.info("product updated, productId={}, productNo={}, skuCount={}",
                product.getId().value(), product.getProductNo(),
                product.getSkus().size());

        return ProductAssembler.INSTANCE.toDetailResponse(product);
    }

    /**
     * 构建 SKU 列表。
     * <ul>
     *   <li>每个 SKU 分配新雪花 ID，生成新的 {@code skuCode}（{productNo}-{skuId 后6位}）</li>
     *   <li>{@code marketPrice} 为 null 时不设置</li>
     *   <li>{@code stock} 被忽略——库存由 mall-inventory 管理，更新商品不修改库存</li>
     * </ul>
     */
    private List<Sku> buildSkus(List<SkuDTO> skuDTOs, String productNo) {
        List<Sku> skus = new ArrayList<>(skuDTOs.size());
        for (SkuDTO s : skuDTOs) {
            Long skuId = idGen.nextId();
            Money marketPrice = s.marketPrice() == null
                    ? null : Money.of(s.marketPrice());
            skus.add(Sku.create(
                    s.skuName(),
                    Money.of(s.price()),
                    marketPrice,
                    s.skuImage(),
                    s.attributes(),
                    skuId,
                    generateSkuCode(productNo, skuId)));
        }
        return skus;
    }

    /**
     * 缓存失效容错处理。
     * Redis 不可用时记 WARN 日志，不回滚商品更新——数据库已更新成功，
     * 缓存 TTL 过期后下次查询会回填正确数据。
     */
    private void evictCacheSafely(Long productId) {
        try {
            cacheRepository.evict(productId);
        } catch (Exception e) {
            log.warn("cache evict failed after product update, productId={}, "
                            + "will be repaired by TTL, msg={}",
                    productId, e.getMessage());
        }
    }

    /**
     * 生成 SKU 编码：{productNo}-{skuId 后 6 位}。
     * 用 skuId 后 6 位保证每次生成唯一，避免全量替换时触发 uk_sku_code 冲突。
     */
    private String generateSkuCode(String productNo, Long skuId) {
        long suffix = Math.abs(skuId % 1_000_000L);
        return productNo + "-" + String.format("%06d", suffix);
    }
}
