package com.juny.coremall.inventory.api.dto.request;


import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 *
 * Created by jun.Y on 2026/12/17
 */
public record ReleaseStockRequest(
        @NotNull Long skuId,
        @NotNull @Min(1)
        Integer quantity,
        @NotNull Long orderId,
        Long warehouseId
) {
    public ReleaseStockRequest {
        if (warehouseId == null) warehouseId = 0L;
    }
}
