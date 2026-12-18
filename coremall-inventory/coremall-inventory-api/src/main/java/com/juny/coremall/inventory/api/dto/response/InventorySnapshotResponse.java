package com.juny.coremall.inventory.api.dto.request.response;


/**
 *
 * Created by jun.Y on 2026/12/17
 */
public record InventorySnapshotResponse(
        Long skuId,
        Long warehouseId,
        int availableStock,
        int lockedStock,
        int soldStock
) {}