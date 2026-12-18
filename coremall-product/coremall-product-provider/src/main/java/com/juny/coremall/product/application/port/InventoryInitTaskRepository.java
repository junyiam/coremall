package com.juny.coremall.product.application.port;

import java.time.LocalDateTime;
import java.util.List;

/**
 * SKU 库存初始化任务仓储。任务与商品数据在同一本地事务中写入，
 * 后台调度器负责可靠调用库存服务并持续重试。
 */
public interface InventoryInitTaskRepository {

    void saveAll(List<Task> tasks);

    List<Task> findPending(int limit);

    void markSuccess(Long skuId);

    void markFailure(Long skuId, String lastError, LocalDateTime nextRetryAt);

    record Task(Long productId, Long skuId, int initialStock, Long warehouseId, int retryCount) {

        public static Task pending(Long productId, Long skuId, Integer initialStock) {
            return new Task(productId, skuId, initialStock == null ? 0 : initialStock, 0L, 0);
        }
    }
}
