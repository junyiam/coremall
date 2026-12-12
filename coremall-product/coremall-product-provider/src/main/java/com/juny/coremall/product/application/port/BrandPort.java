package com.juny.coremall.product.application.port;


import com.juny.coremall.product.api.dto.comm.BrandDTO;

/**
 *
 * Created by jun.Y on 2026/12/11
 */
public interface BrandPort {
    BrandDTO getById(Long brandId);
}
