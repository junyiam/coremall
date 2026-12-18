package com.juny.coremall.product.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.juny.coremall.product.application.port.InventoryInitTaskRepository;
import com.juny.coremall.product.infrastructure.persistence.mapper.InventoryInitTaskMapper;
import com.juny.coremall.product.infrastructure.persistence.po.InventoryInitTaskPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class InventoryInitTaskRepositoryImpl implements InventoryInitTaskRepository {

    private static final String STATUS_PENDING = "PENDING";
    private static final String STATUS_SUCCESS = "SUCCESS";

    private final InventoryInitTaskMapper mapper;

    @Override
    public void saveAll(List<Task> tasks) {
        LocalDateTime now = LocalDateTime.now();
        for (Task task : tasks) {
            InventoryInitTaskPO po = new InventoryInitTaskPO();
            po.setProductId(task.productId());
            po.setSkuId(task.skuId());
            po.setInitialStock(task.initialStock());
            po.setWarehouseId(task.warehouseId());
            po.setStatus(STATUS_PENDING);
            po.setRetryCount(0);
            po.setNextRetryAt(now);
            po.setCreatedAt(now);
            po.setUpdatedAt(now);
            mapper.insert(po);
        }
    }

    @Override
    public List<Task> findPending(int limit) {
        return mapper.selectList(Wrappers.<InventoryInitTaskPO>lambdaQuery()
                        .eq(InventoryInitTaskPO::getStatus, STATUS_PENDING)
                        .le(InventoryInitTaskPO::getNextRetryAt, LocalDateTime.now())
                        .orderByAsc(InventoryInitTaskPO::getCreatedAt)
                        .orderByAsc(InventoryInitTaskPO::getSkuId)
                        .last("LIMIT " + limit))
                .stream()
                .map(po -> new Task(po.getProductId(), po.getSkuId(), po.getInitialStock(),
                        po.getWarehouseId(), po.getRetryCount()))
                .toList();
    }

    @Override
    public void markSuccess(Long skuId) {
        mapper.update(null, Wrappers.<InventoryInitTaskPO>lambdaUpdate()
                .eq(InventoryInitTaskPO::getSkuId, skuId)
                .set(InventoryInitTaskPO::getStatus, STATUS_SUCCESS)
                .set(InventoryInitTaskPO::getLastError, null)
                .set(InventoryInitTaskPO::getUpdatedAt, LocalDateTime.now()));
    }

    @Override
    public void markFailure(Long skuId, String lastError, LocalDateTime nextRetryAt) {
        String error = lastError == null ? "unknown error" : lastError;
        if (error.length() > 500) {
            error = error.substring(0, 500);
        }
        mapper.update(null, Wrappers.<InventoryInitTaskPO>lambdaUpdate()
                .eq(InventoryInitTaskPO::getSkuId, skuId)
                .setSql("retry_count = retry_count + 1")
                .set(InventoryInitTaskPO::getNextRetryAt, nextRetryAt)
                .set(InventoryInitTaskPO::getLastError, error)
                .set(InventoryInitTaskPO::getUpdatedAt, LocalDateTime.now()));
    }
}
