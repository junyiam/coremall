package com.juny.coremall.product.application.service;

import com.juny.coremall.product.application.port.InventoryInitTaskRepository;
import com.juny.coremall.product.application.port.InventoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 扫描待初始化任务。重复执行是安全的：库存服务按 skuId + warehouseId 幂等。
 * 多实例同时扫描时，重复 RPC 最终会被库存侧唯一键与已初始化错误码收敛。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class InventoryInitRetryScheduler {

    private static final int BATCH_SIZE = 100;
    private static final long MAX_BACKOFF_SECONDS = 300;

    private final InventoryInitTaskRepository taskRepository;
    private final InventoryPort inventoryPort;

    @Scheduled(
            initialDelayString = "${mall.inventory-init.initial-delay-ms:5000}",
            fixedDelayString = "${mall.inventory-init.scan-interval-ms:5000}")
    public void retryPendingTasks() {
        List<InventoryInitTaskRepository.Task> tasks;
        try {
            tasks = taskRepository.findPending(BATCH_SIZE);
        } catch (Exception e) {
            log.error("scan pending inventory init tasks failed", e);
            return;
        }

        for (InventoryInitTaskRepository.Task task : tasks) {
            try {
                inventoryPort.initializeStock(task.skuId(), task.initialStock(), task.warehouseId());
                taskRepository.markSuccess(task.skuId());
                log.info("inventory init task completed, productId={}, skuId={}",
                        task.productId(), task.skuId());
            } catch (Exception e) {
                long backoffSeconds = backoffSeconds(task.retryCount());
                LocalDateTime nextRetryAt = LocalDateTime.now().plusSeconds(backoffSeconds);
                try {
                    taskRepository.markFailure(task.skuId(),
                            e.getClass().getSimpleName() + ": " + e.getMessage(), nextRetryAt);
                } catch (Exception markFailureEx) {
                    log.error("mark inventory init task failure failed, skuId={}",
                            task.skuId(), markFailureEx);
                }
                log.warn("inventory init task failed, productId={}, skuId={}, nextRetryAt={}",
                        task.productId(), task.skuId(), nextRetryAt, e);
            }
        }
    }

    private long backoffSeconds(int retryCount) {
        int exponent = Math.min(Math.max(retryCount, 0), 6);
        return Math.min(MAX_BACKOFF_SECONDS, 5L * (1L << exponent));
    }
}
