package com.juny.coremall.product.infrastructure.persistence.repository;


import com.juny.coremall.product.domain.model.aggregate.Product;
import com.juny.coremall.product.domain.model.valueobject.ProductId;
import com.juny.coremall.product.domain.repository.ProductRepository;
import com.juny.coremall.product.infrastructure.persistence.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
@Repository
@RequiredArgsConstructor
public class ProductRepositoryImpl implements ProductRepository {

    private final ProductMapper productMapper;

    @Override
    public void save(Product product) {

    }

    @Override
    public Optional<Product> findById(ProductId id) {
        return Optional.empty();
    }

    @Override
    public boolean existsByProductNo(String productNo) {
        return false;
    }
}
