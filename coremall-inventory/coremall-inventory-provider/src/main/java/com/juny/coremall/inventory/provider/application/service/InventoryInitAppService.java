package com.juny.coremall.inventory.provider.application.service;


import com.juny.coremall.inventory.api.dto.request.InitializeStockRequest;
import com.juny.coremall.inventory.provider.domain.model.aggregate.Inventory;
import com.juny.coremall.inventory.provider.domain.model.valueobject.SkuId;
import com.juny.coremall.inventory.provider.domain.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 *
 * Created by jun.Y on 2026/12/18
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryInitAppService {

    private final InventoryRepository inventoryRepository;

    @Transactional(rollbackFor = Exception.class)
    public void initialize(InitializeStockRequest request) {
        SkuId skuId = new SkuId(request.skuId());
        Optional<Inventory> existing = inventoryRepository.findBySkuId(skuId, request.warehouseId());
        if (existing.isPresent()) {
            log.info("inventory already initialized, skuId={}, warehouseId={}",
                    request.skuId(), request.warehouseId());
            return;
        }
        Inventory inventory = Inventory.initialize(
                skuId, request.warehouseId(), request.initialStock());
        inventoryRepository.add(inventory);
        log.info("inventory initialized, skuId={}, warehouseId={}, stock={}",
                request.skuId(), request.warehouseId(), request.initialStock());
    }
}
