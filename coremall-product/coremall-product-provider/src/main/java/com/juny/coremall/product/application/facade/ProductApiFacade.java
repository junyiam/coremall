package com.juny.coremall.product.application.facade;


import com.juny.coremall.product.api.ProductApi;
import com.juny.coremall.product.api.dto.request.*;
import com.juny.coremall.product.api.dto.response.ProductDetailResponse;
import com.juny.coremall.product.api.dto.response.ProductPageResponse;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
public class ProductApiFacade  implements ProductApi {
    @Override
    public ProductDetailResponse createProduct(CreateProductRequest request) {
        return null;
    }

    @Override
    public ProductDetailResponse updateProduct(UpdateProductRequest request) {
        return null;
    }

    @Override
    public void deleteProduct(DeleteProductRequest request) {

    }

    @Override
    public ProductDetailResponse getProduct(GetProductRequest request) {
        return null;
    }

    @Override
    public ProductPageResponse listProducts(ListProductRequest request) {
        return null;
    }
}
