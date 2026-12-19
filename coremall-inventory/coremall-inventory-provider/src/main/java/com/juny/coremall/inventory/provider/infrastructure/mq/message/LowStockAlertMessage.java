package com.juny.coremall.inventory.provider.infrastructure.mq.message;


import java.time.LocalDateTime;

/**
 *
 * Created by jun.Y on 2026/12/19
 */
public record LowStockAlertMessage(
        Long skuId,
        Long warehouseId,
        int availableStock,
        int threshold,
        LocalDateTime detectedAt
) {}
