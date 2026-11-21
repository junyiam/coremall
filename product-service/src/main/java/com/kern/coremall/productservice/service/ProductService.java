package com.kern.coremall.productservice.service;


import com.kern.coremall.productservice.dto.cmd.ProductCreateCmd;

/**
 *
 * Created by kern on 2026/11/16
 */
public interface ProductService {
    Long createProduct(ProductCreateCmd cmd);
}
