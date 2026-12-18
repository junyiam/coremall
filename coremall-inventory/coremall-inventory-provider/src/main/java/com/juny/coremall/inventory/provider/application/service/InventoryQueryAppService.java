package com.juny.coremall.inventory.provider.application.service;


import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.juny.coremall.inventory.api.dto.request.GetFlowPageRequest;
import com.juny.coremall.inventory.api.dto.request.GetSnapshotRequest;
import com.juny.coremall.inventory.api.dto.response.InventoryFlowPageResponse;
import com.juny.coremall.inventory.api.dto.response.InventorySnapshotResponse;
import com.juny.coremall.inventory.provider.domain.model.aggregate.Inventory;
import com.juny.coremall.inventory.provider.domain.model.valueobject.SkuId;
import com.juny.coremall.inventory.provider.infrastructure.persistence.mapper.InventoryFlowMapper;
import com.juny.coremall.inventory.provider.infrastructure.persistence.po.InventoryFlowPO;
import com.juny.coremall.inventory.provider.domain.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;

/**
 *
 * Created by jun.Y on 2026/12/18
 */
@Service
@RequiredArgsConstructor
public class InventoryQueryAppService {

    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final InventoryRepository inventoryRepository;
    private final InventoryFlowMapper flowMapper;

    public InventorySnapshotResponse getSnapshot(GetSnapshotRequest request) {
        Inventory inv = inventoryRepository.findBySkuId(
                new SkuId(request.skuId()), request.warehouseId()).orElse(null);
        if (inv == null) {
            return new InventorySnapshotResponse(
                    request.skuId(), request.warehouseId(), 0, 0, 0);
        }
        return new InventorySnapshotResponse(
                inv.getSkuId().value(), inv.getWarehouseId(),
                inv.getAvailableStock(), inv.getLockedStock(), inv.getSoldStock());
    }

    public InventoryFlowPageResponse getFlowPage(GetFlowPageRequest request) {
        Page<InventoryFlowPO> page = new Page<>(request.pageNum(), request.pageSize());
        IPage<InventoryFlowPO> result = flowMapper.selectPage(page,
                Wrappers.<InventoryFlowPO>lambdaQuery()
                        .eq(InventoryFlowPO::getSkuId, request.skuId())
                        .orderByDesc(InventoryFlowPO::getCreatedAt));

        var items = result.getRecords().stream()
                .map(po -> new InventoryFlowPageResponse.InventoryFlowItem(
                        po.getId(), po.getSkuId(), po.getOperationType(),
                        po.getQuantity(), po.getOrderId(), po.getTraceId(),
                        po.getCreatedAt() == null ? null : po.getCreatedAt().format(FMT)))
                .toList();
        return new InventoryFlowPageResponse(
                items, result.getTotal(), request.pageNum(), request.pageSize());
    }
}
