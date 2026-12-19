package com.juny.coremall.inventory.provider.application.service;

import com.juny.coremall.comm.exception.BizException;
import com.juny.coremall.comm.id.SnowflakeIdGenerator;
import com.juny.coremall.inventory.api.dto.request.LockStockRequest;
import com.juny.coremall.inventory.api.dto.response.StockOperationResponse;
import com.juny.coremall.inventory.api.enums.InventoryErrorCode;
import com.juny.coremall.inventory.provider.domain.model.aggregate.Inventory;
import com.juny.coremall.inventory.provider.domain.model.valueobject.SkuId;
import com.juny.coremall.inventory.provider.domain.repository.InventoryRepository;
import com.juny.coremall.inventory.provider.infrastructure.mq.producer.InventoryEventPublisher;
import com.juny.coremall.inventory.provider.infrastructure.mq.producer.LowStockAlertPublisher;
import com.juny.coremall.inventory.provider.infrastructure.persistence.mapper.InventoryFlowMapper;
import com.juny.coremall.inventory.provider.infrastructure.persistence.po.InventoryFlowPO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryLockAppServiceTest {

    @Mock
    InventoryRepository inventoryRepository;
    @Mock
    InventoryFlowMapper flowMapper;
    @Mock
    InventoryEventPublisher eventPublisher;
    @Mock
    LowStockAlertPublisher lowStockAlertPublisher;
    @Mock
    SnowflakeIdGenerator idGen;

    @InjectMocks
    InventoryLockAppService service;

    @Test
    void lock_should_deduct_available_and_increase_locked() {
        Inventory inv = Inventory.reconstitute(
                1L, new SkuId(10001L), 0L, 100, 0, 0, 5);
        when(inventoryRepository.findBySkuIdForUpdate(new SkuId(10001L), 0L))
                .thenReturn(Optional.of(inv));
        when(flowMapper.selectOrderOperationIdForUpdate(1000L, 1L, "LOCK"))
                .thenReturn(null);
        when(idGen.nextId()).thenReturn(99999L);

        StockOperationResponse resp = service.lock(
                new LockStockRequest(10001L, 10, 1000L, 0L));

        assertThat(resp.availableStock()).isEqualTo(90);
        assertThat(resp.lockedStock()).isEqualTo(10);
        assertThat(resp.idempotentHit()).isFalse();
        verify(inventoryRepository).update(inv);
        verify(flowMapper).insert((InventoryFlowPO) any());
        verify(eventPublisher).publishInventoryChanged(10001L, 90);
        verify(lowStockAlertPublisher).checkAndPublish(10001L, 0L, 90);
    }

    @Test
    void lock_should_return_idempotent_when_already_locked() {
        Inventory inv = Inventory.reconstitute(
                1L, new SkuId(10001L), 0L, 90, 10, 0, 5);
        when(inventoryRepository.findBySkuIdForUpdate(new SkuId(10001L), 0L))
                .thenReturn(Optional.of(inv));
        when(flowMapper.selectOrderOperationIdForUpdate(1000L, 1L, "LOCK"))
                .thenReturn(999L);

        StockOperationResponse resp = service.lock(
                new LockStockRequest(10001L, 10, 1000L, 0L));

        assertThat(resp.idempotentHit()).isTrue();
        assertThat(resp.availableStock()).isEqualTo(90);
        verify(inventoryRepository, never()).update(any());
        verify(flowMapper, never()).insert((InventoryFlowPO) any());
        verify(eventPublisher, never()).publishInventoryChanged(any(), anyInt());
    }

    @Test
    void lock_should_throw_when_insufficient() {
        Inventory inv = Inventory.reconstitute(
                1L, new SkuId(10001L), 0L, 5, 0, 0, 0);
        when(inventoryRepository.findBySkuIdForUpdate(new SkuId(10001L), 0L))
                .thenReturn(Optional.of(inv));
        when(flowMapper.selectOrderOperationIdForUpdate(1000L, 1L, "LOCK"))
                .thenReturn(null);

        assertThatThrownBy(() -> service.lock(
                new LockStockRequest(10001L, 10, 1000L, 0L)))
                .isInstanceOf(BizException.class)
                .satisfies(e -> assertThat(((BizException) e).getErrorCode())
                        .isEqualTo(InventoryErrorCode.INVENTORY_INSUFFICIENT));

        verify(inventoryRepository, never()).update(any());
    }

    @Test
    void lock_should_throw_when_inventory_not_found() {
        when(inventoryRepository.findBySkuIdForUpdate(new SkuId(99999L), 0L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.lock(
                new LockStockRequest(99999L, 1, 1000L, 0L)))
                .isInstanceOf(BizException.class)
                .satisfies(e -> assertThat(((BizException) e).getErrorCode())
                        .isEqualTo(InventoryErrorCode.INVENTORY_NOT_FOUND));
    }
}