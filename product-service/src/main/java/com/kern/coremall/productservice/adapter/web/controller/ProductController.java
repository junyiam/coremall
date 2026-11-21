package com.kern.coremall.productservice.adapter.web.controller;


import com.kern.coremall.common.core.response.Result;
import com.kern.coremall.productservice.adapter.web.dto.request.ProductCreateRequest;
import com.kern.coremall.productservice.convert.ProductConverter;
import com.kern.coremall.productservice.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 *
 * Created by kern on 2026/11/16
 */
@Validated
@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;
    private final ProductConverter converter;

    @PostMapping
    public Result<Long> create(@Valid @RequestBody ProductCreateRequest request) {
        Long spuId = productService.createProduct(converter.toCreateCmd(request));
        return Result.success(spuId);
    }
}
