package com.juny.coremall.product.application.facade;


import com.juny.coremall.product.api.ProductApi;
import com.juny.coremall.product.api.dto.request.*;
import com.juny.coremall.product.api.dto.response.ProductDetailResponse;
import com.juny.coremall.product.api.dto.response.ProductPageResponse;
import com.juny.coremall.product.application.assembler.ProductApiConverter;
import com.juny.coremall.product.application.service.ProductCreateAppService;
import com.juny.coremall.product.application.service.ProductDeleteAppService;
import com.juny.coremall.product.application.service.ProductQueryAppService;
import com.juny.coremall.product.application.service.ProductUpdateAppService;
import lombok.RequiredArgsConstructor;
import org.apache.dubbo.config.annotation.DubboService;
import org.apache.dubbo.config.annotation.Method;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
// 类级默认：写操作 3000ms、不重试；两个查询方法用 @Method 覆盖为 1000ms 且允许一次重试。
// @Method 不支持 cluster 属性，类级不强制 failfast：写操作 retries=0 只发起一次调用，
// 消费方仍可通过 @DubboReference 显式指定 cluster（bff-admin 即如此配置）。
@DubboService(
        version = "1.0.0",
        timeout = 3000,
        retries = 0,
        methods = {
                @Method(name = "getProduct", timeout = 1000, retries = 1),
                @Method(name = "listProducts", timeout = 1000, retries = 1)
        }
)
@RequiredArgsConstructor
public class ProductApiFacade implements ProductApi {

    private final ProductCreateAppService createAppService;
    private final ProductUpdateAppService updateAppService;
    private final ProductDeleteAppService deleteAppService;
    private final ProductQueryAppService queryAppService;
    private final ProductApiConverter apiConverter;

    @Override
    public ProductDetailResponse createProduct(CreateProductRequest request) {
        return createAppService.createProduct(apiConverter.toCreateCommand(request));
    }

    @Override
    public ProductDetailResponse updateProduct(UpdateProductRequest request) {
        return updateAppService.updateProduct(apiConverter.toUpdateCommand(request));
    }

    @Override
    public void deleteProduct(DeleteProductRequest request) {
        deleteAppService.deleteProduct(request.productId());
    }

    @Override
    public ProductDetailResponse getProduct(GetProductRequest request) {
        return queryAppService.getProduct(request.productId());
    }

    @Override
    public ProductPageResponse listProducts(ListProductRequest request) {
        return queryAppService.listProducts(apiConverter.toListCommand(request));
    }
}
