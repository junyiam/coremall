SET NAMES utf8mb4;

USE `mall_product`;

-- 与商品事务一致的库存初始化任务；PENDING 记录由 product-provider 持续重试
CREATE TABLE IF NOT EXISTS `t_inventory_init_task`
(
    `sku_id`        BIGINT UNSIGNED NOT NULL COMMENT 'SKU ID，同时作为任务主键',
    `product_id`    BIGINT UNSIGNED NOT NULL COMMENT '商品 ID',
    `initial_stock` INT UNSIGNED    NOT NULL DEFAULT 0 COMMENT '初始可售库存',
    `warehouse_id`  BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '仓库 ID，0 表示默认仓',
    `status`        VARCHAR(16)     NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/SUCCESS',
    `retry_count`   INT UNSIGNED    NOT NULL DEFAULT 0 COMMENT '已重试次数',
    `next_retry_at` DATETIME(3)     NOT NULL COMMENT '下次可执行时间',
    `last_error`    VARCHAR(512) NULL DEFAULT NULL COMMENT '最近一次失败摘要',
    `created_at`    DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at`    DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                                     ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`sku_id`),
    KEY `idx_status_next_retry` (`status`, `next_retry_at`),
    KEY `idx_product_id` (`product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  ROW_FORMAT=DYNAMIC COMMENT='SKU 库存初始化任务（本地消息表）';
