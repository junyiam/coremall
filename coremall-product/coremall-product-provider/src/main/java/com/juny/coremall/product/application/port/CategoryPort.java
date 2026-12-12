package com.juny.coremall.product.application.port;


import com.juny.coremall.product.api.dto.comm.CategoryDTO;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
public interface CategoryPort {
    CategoryDTO getById(Long categoryId);
}
