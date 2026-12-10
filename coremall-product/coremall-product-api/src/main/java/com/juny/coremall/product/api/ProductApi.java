package com.juny.coremall.product.api;


import com.juny.coremall.product.api.dto.request.*;
import com.juny.coremall.product.api.dto.response.ProductDetailResponse;
import com.juny.coremall.product.api.dto.response.ProductPageResponse;
import org.apache.dubbo.config.annotation.DubboService;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
public interface ProductApi {

    @DubboService(version = "1.0.0", timeout = 3000, retries = 0, cluster = "failfast")
    ProductDetailResponse createProduct(CreateProductRequest request);

    @DubboService(version = "1.0.0", timeout = 3000, retries = 0, cluster = "failfast")
    ProductDetailResponse updateProduct(UpdateProductRequest request);

    @DubboService(version = "1.0.0", timeout = 3000, retries = 0, cluster = "failfast")
    void deleteProduct(DeleteProductRequest request);

    @DubboService(version = "1.0.0", timeout = 1000, retries = 1)
    ProductDetailResponse getProduct(GetProductRequest request);

    @DubboService(version = "1.0.0", timeout = 1000, retries = 1)
    ProductPageResponse listProducts(ListProductRequest request);
}
