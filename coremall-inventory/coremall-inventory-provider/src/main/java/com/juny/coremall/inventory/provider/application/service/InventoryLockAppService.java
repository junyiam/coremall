package com.juny.coremall.inventory.provider.application.service;


import com.juny.coremall.comm.auth.AuthConstants;
import com.juny.coremall.comm.exception.BizException;
import com.juny.coremall.comm.exception.SystemException;
import com.juny.coremall.comm.id.SnowflakeIdGenerator;
import com.juny.coremall.inventory.api.dto.request.LockStockRequest;
import com.juny.coremall.inventory.api.dto.response.StockOperationResponse;
import com.juny.coremall.inventory.api.enums.InventoryErrorCode;
import com.juny.coremall.inventory.provider.domain.exception.InventoryDomainException;
import com.juny.coremall.inventory.provider.domain.model.aggregate.Inventory;
import com.juny.coremall.inventory.provider.domain.model.enums.StockOperationType;
import com.juny.coremall.inventory.provider.domain.model.valueobject.SkuId;
import com.juny.coremall.inventory.provider.infrastructure.mq.producer.InventoryEventPublisher;
import com.juny.coremall.inventory.provider.infrastructure.persistence.mapper.InventoryFlowMapper;
import com.juny.coremall.inventory.provider.infrastructure.persistence.po.InventoryFlowPO;
import com.juny.coremall.inventory.provider.domain.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 *
 * Created by jun.Y on 2026/12/18
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryLockAppService {

    private final InventoryRepository inventoryRepository;
    private final InventoryFlowMapper flowMapper;
    private final InventoryEventPublisher eventPublisher;
    private final SnowflakeIdGenerator idGen;

    /**
     * 锁定库存。事务边界在本方法，仓储的 SELECT FOR UPDATE 行锁在事务期间持有。
     */
    @Transactional(rollbackFor = Exception.class)
    public StockOperationResponse lock(LockStockRequest request) {
        // 1. 幂等判断
        if (flowMapper.countByOrderAndOperation(
                request.orderId(), request.skuId(),
                StockOperationType.LOCK.name()) > 0) {
            Inventory inv = inventoryRepository.findBySkuId(
                            new SkuId(request.skuId()), request.warehouseId())
                    .orElseThrow(() ->
                            new SystemException(InventoryErrorCode.INVENTORY_DB_ERROR));
            log.info("lock idempotent hit, orderId={}, skuId={}",
                    request.orderId(), request.skuId());
            return new StockOperationResponse(
                    inv.getSkuId().value(),
                    inv.getAvailableStock(),
                    inv.getLockedStock(),
                    inv.getSoldStock(), true);
        }

        // 2. 加行锁查询
        Inventory inv = inventoryRepository.findBySkuIdForUpdate(
                        new SkuId(request.skuId()), request.warehouseId())
                .orElseThrow(() ->
                        new BizException(InventoryErrorCode.INVENTORY_NOT_FOUND));

        // 3. 领域层扣减
        try {
            inv.lock(request.quantity());
        } catch (InventoryDomainException e) {
            log.warn("lock failed, skuId={}, orderId={}, msg={}",
                    request.skuId(), request.orderId(), e.getMessage());
            throw new BizException(InventoryErrorCode.INVENTORY_INSUFFICIENT);
        }

        // 4. 持久化 + 写流水
        inventoryRepository.update(inv);
        writeFlow(inv.getId(), request.skuId(), StockOperationType.LOCK,
                request.quantity(), request.orderId());

        // 5. 发事件（afterCommit）
        eventPublisher.publishInventoryChanged(
                request.skuId(), inv.getAvailableStock());

        log.info("stock locked, skuId={}, orderId={}, qty={}, remaining={}",
                request.skuId(), request.orderId(), request.quantity(),
                inv.getAvailableStock());

        return new StockOperationResponse(
                inv.getSkuId().value(), inv.getAvailableStock(),
                inv.getLockedStock(), inv.getSoldStock(), false);
    }

    private void writeFlow(Long inventoryId, Long skuId, StockOperationType type,
                           Integer quantity, Long orderId) {
        InventoryFlowPO flow = new InventoryFlowPO();
        flow.setId(idGen.nextId());
        flow.setInventoryId(inventoryId);
        flow.setSkuId(skuId);
        flow.setOperationType(type.name());
        flow.setQuantity(quantity);
        flow.setOrderId(orderId);
        flow.setTraceId(MDC.get(AuthConstants.MDC_TRACE_ID));
        flowMapper.insert(flow);
    }
}
