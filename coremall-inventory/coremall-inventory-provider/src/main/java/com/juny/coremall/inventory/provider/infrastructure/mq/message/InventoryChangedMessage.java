package com.juny.coremall.inventory.provider.infrastructure.mq.message;


import java.time.LocalDateTime;

/**
 *
 * Created by jun.Y on 2026/12/18
 */
public record InventoryChangedMessage(
        Long skuId,
        int availableStock,
        LocalDateTime changedAt,
        String traceId
) {}
