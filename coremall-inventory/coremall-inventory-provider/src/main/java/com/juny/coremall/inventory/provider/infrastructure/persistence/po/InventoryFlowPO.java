package com.juny.coremall.inventory.provider.infrastructure.persistence.po;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 *
 * Created by jun.Y on 2026/12/18
 */
@Data
@TableName("t_inventory_flow")
public class InventoryFlowPO {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long inventoryId;
    private Long skuId;
    private String operationType;
    private Integer quantity;
    private Long orderId;
    private String traceId;
    private LocalDateTime createdAt;
}