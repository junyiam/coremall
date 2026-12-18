package com.juny.coremall.inventory.api.dto.request;


import jakarta.validation.constraints.NotNull;

/**
 *
 * Created by jun.Y on 2026/12/17
 */
public record GetSnapshotRequest(
        @NotNull Long skuId,
        Long warehouseId
) {
    public GetSnapshotRequest {
        if (warehouseId == null) warehouseId = 0L;
    }
}
