package com.juny.coremall.bff.admin.dto.response;


import java.time.LocalDateTime;
import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
public record AdminProductDetailVO(
        Long productId,
        String productName,
        Long categoryId,
        String categoryPath,
        String brandName,
        String status,
        List<AdminSkuVO> skus,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
