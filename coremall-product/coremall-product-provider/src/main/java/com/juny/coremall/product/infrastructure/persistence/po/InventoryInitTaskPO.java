package com.juny.coremall.product.infrastructure.persistence.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("t_inventory_init_task")
public class InventoryInitTaskPO {

    @TableId(value = "sku_id", type = IdType.INPUT)
    private Long skuId;
    private Long productId;
    private Integer initialStock;
    private Long warehouseId;
    private String status;
    private Integer retryCount;
    private LocalDateTime nextRetryAt;
    private String lastError;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
