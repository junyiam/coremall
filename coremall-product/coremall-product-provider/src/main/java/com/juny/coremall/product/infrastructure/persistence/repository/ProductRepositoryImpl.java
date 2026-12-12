package com.juny.coremall.product.infrastructure.persistence.repository;


import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.juny.coremall.product.domain.model.aggregate.Product;
import com.juny.coremall.product.domain.model.valueobject.ProductId;
import com.juny.coremall.product.domain.repository.ProductRepository;
import com.juny.coremall.product.infrastructure.persistence.converter.ProductPoConverter;
import com.juny.coremall.product.infrastructure.persistence.mapper.ProductMapper;
import com.juny.coremall.product.infrastructure.persistence.mapper.SkuMapper;
import com.juny.coremall.product.infrastructure.persistence.po.ProductPO;
import com.juny.coremall.product.infrastructure.persistence.po.SkuPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
@Repository
@RequiredArgsConstructor
public class ProductRepositoryImpl implements ProductRepository {

    private final ProductMapper productMapper;
    private final SkuMapper skuMapper;
    private final ProductPoConverter converter;

    @Override
    public void save(Product product) {
        ProductPO po = converter.toPO(product);
        if (productMapper.selectById(po.getId()) == null) {
            productMapper.insert(po);
        } else {
            productMapper.updateById(po);
        }

        skuMapper.delete(Wrappers.<SkuPO>lambdaQuery()
                .eq(SkuPO::getProductId, po.getId()));
        product.getSkus().forEach(sku -> {
            SkuPO skuPO = converter.toSkuPO(sku);
            skuPO.setProductId(po.getId());
            skuMapper.insert(skuPO);
        });
    }

    @Override
    public Optional<Product> findById(ProductId id) {
        ProductPO po = productMapper.selectById(id.value());
        if (po == null || po.getDeleted() == 1) return Optional.empty();
        List<SkuPO> skuPOs = skuMapper.selectList(
                Wrappers.<SkuPO>lambdaQuery().eq(SkuPO::getProductId, id.value()));
        return Optional.of(converter.toDomain(po, skuPOs));
    }

    @Override
    public boolean existsByProductNo(String productNo) {
        return productMapper.selectCount(Wrappers.<ProductPO>lambdaQuery()
                .eq(ProductPO::getProductNo, productNo)) > 0;
    }
}
