package com.juny.coremall.product.domain.repository;


import com.juny.coremall.product.domain.model.aggregate.Product;
import com.juny.coremall.product.domain.model.valueobject.ProductId;

import java.util.Optional;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
public interface ProductRepository {
    void save(Product product);

    Optional<Product> findById(ProductId id);

    boolean existsByProductNo(String productNo);
}
