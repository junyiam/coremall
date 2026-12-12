package com.juny.coremall.product.application.service;


import com.juny.coremall.comm.exception.BizException;
import com.juny.coremall.product.api.dto.response.ProductDetailResponse;
import com.juny.coremall.product.api.dto.response.ProductPageResponse;
import com.juny.coremall.product.api.enums.ProductErrorCode;
import com.juny.coremall.product.application.assembler.ProductAssembler;
import com.juny.coremall.product.application.command.ListProductCommand;
import com.juny.coremall.product.domain.model.aggregate.Product;
import com.juny.coremall.product.domain.model.valueobject.ProductId;
import com.juny.coremall.product.domain.repository.ProductRepository;
import com.juny.coremall.product.infrastructure.cache.ProductCacheRepository;
import com.juny.coremall.product.infrastructure.persistence.mapper.ProductQueryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 *
 * Created by jun.Y on 2026/12/11
 */
@Service
@RequiredArgsConstructor
public class ProductQueryAppService {

    private final ProductRepository productRepository;
    private final ProductCacheRepository cacheRepository;
    private final ProductQueryMapper queryMapper;

    public ProductDetailResponse getProduct(Long productId) {
        // 1. 先查缓存（Caffeine + Redis 两级缓存， 由 ProductCacheRepository 内部决定）
        return cacheRepository.get(productId).orElseGet(() -> {
            // 2. 缓存未命中，查 DB
            Product product = productRepository.findById(new ProductId(productId))
                    .orElseThrow(() -> new BizException(ProductErrorCode.PRODUCT_NOT_FOUND));
            ProductDetailResponse resp = ProductAssembler.INSTANCE.toDetailResponse(product);
            // 3. 回填缓存（已删除商品不缓存）
            cacheRepository.put(productId, resp);
            return resp;
        });
    }

    public ProductPageResponse listProducts(ListProductCommand cmd) {
        // 分页查询走读模型，不经过领域层，不查缓存
        return queryMapper.selectPage(cmd);
    }
}
